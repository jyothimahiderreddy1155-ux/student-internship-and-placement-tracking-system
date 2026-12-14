package com.campusplace.service;

import com.campusplace.domain.entity.*;
import com.campusplace.domain.enums.*;
import com.campusplace.dto.interview.InterviewDtos.*;
import com.campusplace.exception.BusinessRuleException;
import com.campusplace.exception.ConflictException;
import com.campusplace.exception.ForbiddenException;
import com.campusplace.exception.ResourceNotFoundException;
import com.campusplace.repository.*;
import com.campusplace.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class InterviewSchedulingService {

    private static final List<InterviewStatus> ACTIVE_STATUSES = List.of(
            InterviewStatus.SCHEDULED,
            InterviewStatus.RESCHEDULED,
            InterviewStatus.IN_PROGRESS
    );

    private final InterviewScheduleRepository scheduleRepository;
    private final InterviewParticipantRepository participantRepository;
    private final InterviewFeedbackRepository feedbackRepository;
    private final InterviewerAvailabilityRepository availabilityRepository;
    private final OpportunityRepository opportunityRepository;
    private final RecruitmentRoundRepository roundRepository;
    private final ApplicationRepository applicationRepository;
    private final UserRepository userRepository;
    private final RecruiterRepository recruiterRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    @Transactional
    public InterviewResponse scheduleInterview(ScheduleInterviewRequest req, UserPrincipal actor) {
        validateTimeWindow(req.getStartTime(), req.getEndTime(), true);
        validateModeFields(req.getMode(), req.getMeetingUrl(), req.getVenue(), req.getBuilding(), req.getRoomNumber());

        Opportunity opp = opportunityRepository.findById(req.getOpportunityId())
                .orElseThrow(() -> new ResourceNotFoundException("Opportunity not found"));
        enforceManageAccess(opp, actor);

        RecruitmentRound round = resolveRound(req.getRoundId(), opp);
        User creator = userRepository.findById(actor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Creator user not found"));

        List<Application> applications = resolveApplications(req.getApplicationIds(), opp.getId());
        List<User> interviewers = resolveInterviewers(req.getInterviewerUserIds());

        // Strict conflict checks for all candidates and interviewers
        for (Application app : applications) {
            User studentUser = app.getStudent().getUser();
            List<InterviewSchedule> conflicts = scheduleRepository.findOverlappingActiveInterviewsForUser(
                    studentUser.getId(), ACTIVE_STATUSES, req.getStartTime(), req.getEndTime(), null);
            if (!conflicts.isEmpty()) {
                throw new ConflictException("Student " + studentUser.getFullName() + " (" + app.getStudent().getRollNumber()
                        + ") already has an overlapping interview: " + conflicts.get(0).getTitle());
            }
        }
        for (User interviewer : interviewers) {
            checkInterviewerFreeOrThrow(interviewer, req.getStartTime(), req.getEndTime(), null);
        }

        InterviewSchedule schedule = scheduleRepository.save(InterviewSchedule.builder()
                .opportunity(opp)
                .round(round)
                .title(req.getTitle().trim())
                .mode(req.getMode())
                .startTime(req.getStartTime())
                .endTime(req.getEndTime())
                .meetingUrl(req.getMeetingUrl())
                .platformName(req.getPlatformName())
                .venue(req.getVenue())
                .building(req.getBuilding())
                .roomNumber(req.getRoomNumber())
                .status(InterviewStatus.SCHEDULED)
                .rescheduleCount(0)
                .createdBy(creator)
                .build());

        for (Application app : applications) {
            participantRepository.save(InterviewParticipant.builder()
                    .interview(schedule)
                    .user(app.getStudent().getUser())
                    .participantRole(ParticipantRole.CANDIDATE)
                    .application(app)
                    .attendanceStatus(AttendanceStatus.INVITED)
                    .build());
            notificationService.notifyUser(app.getStudent().getUser(),
                    "Interview Scheduled: " + opp.getTitle(),
                    String.format("Your %s interview (%s) is scheduled from %s to %s.",
                            schedule.getMode(), schedule.getTitle(), schedule.getStartTime(), schedule.getEndTime()),
                    "INTERVIEW_SCHEDULED", "INTERVIEW", schedule.getId());
        }

        for (User interviewer : interviewers) {
            participantRepository.save(InterviewParticipant.builder()
                    .interview(schedule)
                    .user(interviewer)
                    .participantRole(ParticipantRole.INTERVIEWER)
                    .attendanceStatus(AttendanceStatus.CONFIRMED)
                    .build());
            notificationService.notifyUser(interviewer,
                    "Assigned Interview: " + schedule.getTitle(),
                    String.format("You are assigned as interviewer for %s from %s to %s.",
                            schedule.getTitle(), schedule.getStartTime(), schedule.getEndTime()),
                    "INTERVIEW_ASSIGNED", "INTERVIEW", schedule.getId());
        }

        auditLogService.log("INTERVIEW_SCHEDULED", "INTERVIEW", String.valueOf(schedule.getId()), null,
                "title=" + schedule.getTitle() + ",start=" + schedule.getStartTime() + ",mode=" + schedule.getMode());
        return toResponse(schedule);
    }

    @Transactional
    public AutoScheduleResponse autoSchedule(AutoScheduleRequest req, UserPrincipal actor) {
        if (!req.getWindowEnd().isAfter(req.getWindowStart())) {
            throw new BusinessRuleException("Window end time must be after window start time");
        }
        if (req.getWindowStart().isBefore(LocalDateTime.now())) {
            throw new BusinessRuleException("Auto-schedule window cannot start in the past");
        }
        validateModeFields(req.getMode(), req.getMeetingUrl(), req.getVenue(), req.getBuilding(), req.getRoomNumber());

        Opportunity opp = opportunityRepository.findById(req.getOpportunityId())
                .orElseThrow(() -> new ResourceNotFoundException("Opportunity not found"));
        enforceManageAccess(opp, actor);
        RecruitmentRound round = resolveRound(req.getRoundId(), opp);
        User creator = userRepository.findById(actor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Creator user not found"));

        List<Application> applications = new ArrayList<>(resolveApplications(req.getApplicationIds(), opp.getId()));
        applications.sort(Comparator.comparing(Application::getId));

        List<User> interviewers = new ArrayList<>(resolveInterviewers(req.getInterviewerUserIds()));
        interviewers.sort(Comparator.comparing(User::getId));

        int duration = req.getDurationMinutes();
        int buffer = req.getBufferMinutes() != null ? req.getBufferMinutes() : 10;
        int step = duration + buffer;

        List<LocalDateTime[]> candidateSlots = new ArrayList<>();
        LocalDateTime cursor = req.getWindowStart();
        while (!cursor.plusMinutes(duration).isAfter(req.getWindowEnd())) {
            candidateSlots.add(new LocalDateTime[]{cursor, cursor.plusMinutes(duration)});
            cursor = cursor.plusMinutes(step);
        }

        if (candidateSlots.isEmpty()) {
            throw new BusinessRuleException("Time window is too short to fit a single " + duration + "-minute interview");
        }

        List<InterviewResponse> scheduledList = new ArrayList<>();
        List<UnscheduledCandidateReport> unscheduledList = new ArrayList<>();
        String prefix = StringUtils.hasText(req.getTitlePrefix()) ? req.getTitlePrefix().trim() : opp.getTitle();

        for (Application app : applications) {
            User studentUser = app.getStudent().getUser();
            boolean booked = false;
            boolean anyStudentFreeSlot = false;

            for (LocalDateTime[] slot : candidateSlots) {
                LocalDateTime slotStart = slot[0];
                LocalDateTime slotEnd = slot[1];

                List<InterviewSchedule> studentConflicts = scheduleRepository.findOverlappingActiveInterviewsForUser(
                        studentUser.getId(), ACTIVE_STATUSES, slotStart, slotEnd, null);
                if (!studentConflicts.isEmpty()) {
                    continue;
                }
                anyStudentFreeSlot = true;

                // Pick interviewer with fewest scheduled interviews that day, tie-breaking by ID
                LocalDate slotDate = slotStart.toLocalDate();
                LocalDateTime dayStart = slotDate.atStartOfDay();
                LocalDateTime dayEnd = slotDate.plusDays(1).atStartOfDay();

                Optional<User> chosenInterviewer = interviewers.stream()
                        .filter(iv -> isInterviewerFree(iv.getId(), slotStart, slotEnd))
                        .min(Comparator
                                .comparingLong((User iv) -> scheduleRepository.countDailyInterviewsForInterviewer(
                                        iv.getId(), ACTIVE_STATUSES, dayStart, dayEnd))
                                .thenComparing(User::getId));

                if (chosenInterviewer.isPresent()) {
                    User iv = chosenInterviewer.get();
                    String title = prefix + " - " + studentUser.getFullName();
                    InterviewSchedule schedule = scheduleRepository.save(InterviewSchedule.builder()
                            .opportunity(opp)
                            .round(round)
                            .title(title)
                            .mode(req.getMode())
                            .startTime(slotStart)
                            .endTime(slotEnd)
                            .meetingUrl(req.getMeetingUrl())
                            .platformName(req.getPlatformName())
                            .venue(req.getVenue())
                            .building(req.getBuilding())
                            .roomNumber(req.getRoomNumber())
                            .status(InterviewStatus.SCHEDULED)
                            .rescheduleCount(0)
                            .createdBy(creator)
                            .build());

                    participantRepository.save(InterviewParticipant.builder()
                            .interview(schedule)
                            .user(studentUser)
                            .participantRole(ParticipantRole.CANDIDATE)
                            .application(app)
                            .attendanceStatus(AttendanceStatus.INVITED)
                            .build());
                    participantRepository.save(InterviewParticipant.builder()
                            .interview(schedule)
                            .user(iv)
                            .participantRole(ParticipantRole.INTERVIEWER)
                            .attendanceStatus(AttendanceStatus.CONFIRMED)
                            .build());

                    notificationService.notifyUser(studentUser,
                            "Interview Auto-Scheduled: " + opp.getTitle(),
                            String.format("Your interview '%s' is scheduled on %s to %s with %s.",
                                    title, slotStart, slotEnd, iv.getFullName()),
                            "INTERVIEW_SCHEDULED", "INTERVIEW", schedule.getId());
                    notificationService.notifyUser(iv,
                            "Interview Assigned: " + title,
                            String.format("You have been assigned '%s' from %s to %s.", title, slotStart, slotEnd),
                            "INTERVIEW_ASSIGNED", "INTERVIEW", schedule.getId());

                    scheduledList.add(toResponse(schedule));
                    booked = true;
                    break;
                }
            }

            if (!booked) {
                String reason = anyStudentFreeSlot
                        ? "All interviewers are busy or marked unavailable during the candidate's free slots in this window"
                        : "Candidate has overlapping active interviews across all slots in this window";
                unscheduledList.add(UnscheduledCandidateReport.builder()
                        .applicationId(app.getId())
                        .studentName(studentUser.getFullName())
                        .rollNumber(app.getStudent().getRollNumber())
                        .reason(reason)
                        .build());
            }
        }

        auditLogService.log("INTERVIEWS_AUTO_SCHEDULED", "OPPORTUNITY", String.valueOf(opp.getId()), null,
                "booked=" + scheduledList.size() + ",unscheduled=" + unscheduledList.size());
        return AutoScheduleResponse.builder()
                .scheduled(scheduledList)
                .unscheduled(unscheduledList)
                .build();
    }

    @Transactional
    public InterviewResponse reschedule(Long interviewId, RescheduleRequest req, UserPrincipal actor) {
        InterviewSchedule schedule = scheduleRepository.findById(interviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Interview schedule not found"));
        enforceManageAccess(schedule.getOpportunity(), actor);

        if (schedule.getStatus() == InterviewStatus.CANCELLED || schedule.getStatus() == InterviewStatus.COMPLETED) {
            throw new BusinessRuleException("Cannot reschedule a " + schedule.getStatus() + " interview");
        }

        validateTimeWindow(req.getStartTime(), req.getEndTime(), true);

        InterviewMode targetMode = req.getMode() != null ? req.getMode() : schedule.getMode();
        String meetingUrl = req.getMeetingUrl() != null ? req.getMeetingUrl() : schedule.getMeetingUrl();
        String venue = req.getVenue() != null ? req.getVenue() : schedule.getVenue();
        String building = req.getBuilding() != null ? req.getBuilding() : schedule.getBuilding();
        String roomNumber = req.getRoomNumber() != null ? req.getRoomNumber() : schedule.getRoomNumber();
        validateModeFields(targetMode, meetingUrl, venue, building, roomNumber);

        List<InterviewParticipant> participants = participantRepository.findByInterview_Id(interviewId);
        for (InterviewParticipant p : participants) {
            if (p.getParticipantRole() == ParticipantRole.CANDIDATE) {
                List<InterviewSchedule> conflicts = scheduleRepository.findOverlappingActiveInterviewsForUser(
                        p.getUser().getId(), ACTIVE_STATUSES, req.getStartTime(), req.getEndTime(), interviewId);
                if (!conflicts.isEmpty()) {
                    throw new ConflictException("Candidate " + p.getUser().getFullName() + " has an overlapping interview: " + conflicts.get(0).getTitle());
                }
            } else if (p.getParticipantRole() == ParticipantRole.INTERVIEWER) {
                checkInterviewerFreeOrThrow(p.getUser(), req.getStartTime(), req.getEndTime(), interviewId);
            }
        }

        String before = schedule.getStartTime() + " -> " + schedule.getEndTime();
        schedule.setStartTime(req.getStartTime());
        schedule.setEndTime(req.getEndTime());
        schedule.setMode(targetMode);
        schedule.setMeetingUrl(meetingUrl);
        if (req.getPlatformName() != null) schedule.setPlatformName(req.getPlatformName());
        schedule.setVenue(venue);
        schedule.setBuilding(building);
        schedule.setRoomNumber(roomNumber);
        schedule.setStatus(InterviewStatus.RESCHEDULED);
        schedule.setRescheduleCount((schedule.getRescheduleCount() == null ? 0 : schedule.getRescheduleCount()) + 1);
        schedule = scheduleRepository.save(schedule);

        for (InterviewParticipant p : participants) {
            notificationService.notifyUser(p.getUser(),
                    "Interview Rescheduled: " + schedule.getTitle(),
                    String.format("Your interview '%s' has been rescheduled to %s - %s.%s",
                            schedule.getTitle(), schedule.getStartTime(), schedule.getEndTime(),
                            StringUtils.hasText(req.getReason()) ? " Reason: " + req.getReason() : ""),
                    "INTERVIEW_RESCHEDULED", "INTERVIEW", schedule.getId());
        }

        auditLogService.log("INTERVIEW_RESCHEDULED", "INTERVIEW", String.valueOf(interviewId),
                before, schedule.getStartTime() + " -> " + schedule.getEndTime());
        return toResponse(schedule);
    }

    @Transactional
    public InterviewResponse cancel(Long interviewId, CancelInterviewRequest req, UserPrincipal actor) {
        InterviewSchedule schedule = scheduleRepository.findById(interviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Interview schedule not found"));
        enforceManageAccess(schedule.getOpportunity(), actor);

        if (schedule.getStatus() == InterviewStatus.CANCELLED) {
            throw new BusinessRuleException("Interview is already cancelled");
        }
        if (schedule.getStatus() == InterviewStatus.COMPLETED) {
            throw new BusinessRuleException("Cannot cancel a completed interview");
        }

        String prev = schedule.getStatus().name();
        schedule.setStatus(InterviewStatus.CANCELLED);
        schedule.setCancellationReason(req.getReason().trim());
        schedule = scheduleRepository.save(schedule);

        List<InterviewParticipant> participants = participantRepository.findByInterview_Id(interviewId);
        for (InterviewParticipant p : participants) {
            notificationService.notifyUser(p.getUser(),
                    "Interview Cancelled: " + schedule.getTitle(),
                    "Interview '" + schedule.getTitle() + "' has been cancelled. Reason: " + req.getReason().trim(),
                    "INTERVIEW_CANCELLED", "INTERVIEW", schedule.getId());
        }

        auditLogService.log("INTERVIEW_CANCELLED", "INTERVIEW", String.valueOf(interviewId),
                "status=" + prev, "status=CANCELLED,reason=" + req.getReason().trim());
        return toResponse(schedule);
    }

    @Transactional
    public InterviewResponse markCompleted(Long interviewId, UserPrincipal actor) {
        InterviewSchedule schedule = scheduleRepository.findById(interviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Interview schedule not found"));
        enforceManageAccess(schedule.getOpportunity(), actor);
        schedule.setStatus(InterviewStatus.COMPLETED);
        schedule = scheduleRepository.save(schedule);
        auditLogService.log("INTERVIEW_COMPLETED", "INTERVIEW", String.valueOf(interviewId), null, "status=COMPLETED");
        return toResponse(schedule);
    }

    @Transactional
    public FeedbackDto submitFeedback(Long interviewId, SubmitFeedbackRequest req, UserPrincipal actor) {
        InterviewSchedule schedule = scheduleRepository.findById(interviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Interview schedule not found"));
        Application app = applicationRepository.findById(req.getApplicationId())
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        User interviewer = userRepository.findById(actor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (actor.getRole() == RoleName.RECRUITER) {
            enforceManageAccess(schedule.getOpportunity(), actor);
        }

        InterviewFeedback fb = feedbackRepository
                .findByInterview_IdAndApplication_IdAndInterviewer_Id(interviewId, app.getId(), actor.getId())
                .orElse(InterviewFeedback.builder()
                        .interview(schedule)
                        .application(app)
                        .interviewer(interviewer)
                        .build());

        fb.setTechnicalScore(req.getTechnicalScore());
        fb.setCommunicationScore(req.getCommunicationScore());
        fb.setProblemSolvingScore(req.getProblemSolvingScore());
        fb.setOverallRating(req.getOverallRating());
        fb.setRecommendation(req.getRecommendation().trim());
        fb.setComments(req.getComments());
        fb = feedbackRepository.save(fb);

        auditLogService.log("INTERVIEW_FEEDBACK_SUBMITTED", "INTERVIEW_FEEDBACK", String.valueOf(fb.getId()),
                null, "interview=" + interviewId + ",rating=" + req.getOverallRating());
        return toFeedbackDto(fb);
    }

    @Transactional
    public InterviewerAvailability addAvailabilityBlock(AvailabilityBlockRequest req, UserPrincipal actor) {
        if (!req.getEndTime().isAfter(req.getStartTime())) {
            throw new BusinessRuleException("Availability block end time must be after start time");
        }
        User user = userRepository.findById(actor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return availabilityRepository.save(InterviewerAvailability.builder()
                .user(user)
                .startTime(req.getStartTime())
                .endTime(req.getEndTime())
                .availabilityType(req.getAvailabilityType() != null ? req.getAvailabilityType() : AvailabilityType.UNAVAILABLE)
                .reason(req.getReason())
                .build());
    }

    @Transactional(readOnly = true)
    public List<InterviewerAvailability> getMyAvailabilityBlocks(UserPrincipal actor) {
        return availabilityRepository.findByUser_IdOrderByStartTimeAsc(actor.getId());
    }

    @Transactional
    public void deleteAvailabilityBlock(Long id, UserPrincipal actor) {
        InterviewerAvailability block = availabilityRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Availability block not found"));
        if (!block.getUser().getId().equals(actor.getId())
                && actor.getRole() != RoleName.ADMIN && actor.getRole() != RoleName.PLACEMENT_OFFICER) {
            throw new ForbiddenException("Cannot delete another user's availability block");
        }
        availabilityRepository.delete(block);
    }

    @Transactional(readOnly = true)
    public List<InterviewResponse> listForActor(UserPrincipal actor) {
        List<InterviewSchedule> list;
        if (actor.getRole() == RoleName.STUDENT) {
            list = scheduleRepository.findAllForParticipantUser(actor.getId());
        } else if (actor.getRole() == RoleName.RECRUITER) {
            Recruiter r = recruiterRepository.findByUser_Id(actor.getId())
                    .orElseThrow(() -> new ForbiddenException("Recruiter profile not found"));
            list = scheduleRepository.findByOpportunity_Company_IdOrderByStartTimeAsc(r.getCompany().getId());
        } else {
            list = scheduleRepository.findAllByOrderByStartTimeAsc();
        }
        return list.stream().map(this::toResponse).toList();
    }

    private void checkInterviewerFreeOrThrow(User interviewer, LocalDateTime start, LocalDateTime end, Long excludeId) {
        List<InterviewSchedule> overlaps = scheduleRepository.findOverlappingActiveInterviewsForUser(
                interviewer.getId(), ACTIVE_STATUSES, start, end, excludeId);
        if (!overlaps.isEmpty()) {
            throw new ConflictException("Interviewer " + interviewer.getFullName()
                    + " already has an overlapping interview: " + overlaps.get(0).getTitle());
        }
        List<InterviewerAvailability> blocks = availabilityRepository.findOverlappingBlocks(
                interviewer.getId(), AvailabilityType.UNAVAILABLE, start, end);
        if (!blocks.isEmpty()) {
            throw new ConflictException("Interviewer " + interviewer.getFullName()
                    + " is marked unavailable during this slot"
                    + (blocks.get(0).getReason() != null ? " (" + blocks.get(0).getReason() + ")" : ""));
        }
    }

    private boolean isInterviewerFree(Long interviewerUserId, LocalDateTime start, LocalDateTime end) {
        List<InterviewSchedule> overlaps = scheduleRepository.findOverlappingActiveInterviewsForUser(
                interviewerUserId, ACTIVE_STATUSES, start, end, null);
        if (!overlaps.isEmpty()) return false;
        List<InterviewerAvailability> blocks = availabilityRepository.findOverlappingBlocks(
                interviewerUserId, AvailabilityType.UNAVAILABLE, start, end);
        return blocks.isEmpty();
    }

    private void validateTimeWindow(LocalDateTime start, LocalDateTime end, boolean checkFuture) {
        if (!end.isAfter(start)) {
            throw new BusinessRuleException("Interview end time must be after start time");
        }
        long minutes = Duration.between(start, end).toMinutes();
        if (minutes < 15 || minutes > 240) {
            throw new BusinessRuleException("Interview duration must be between 15 and 240 minutes");
        }
        if (checkFuture && start.isBefore(LocalDateTime.now())) {
            throw new BusinessRuleException("Interview start time cannot be in the past");
        }
    }

    private void validateModeFields(InterviewMode mode, String meetingUrl, String venue, String building, String roomNumber) {
        boolean needsOnline = mode == InterviewMode.ONLINE || mode == InterviewMode.HYBRID;
        boolean needsOffline = mode == InterviewMode.OFFLINE || mode == InterviewMode.HYBRID;

        if (needsOnline) {
            if (!StringUtils.hasText(meetingUrl) || !isValidHttpUrl(meetingUrl)) {
                throw new BusinessRuleException(mode + " interviews require a valid HTTP/HTTPS meeting URL");
            }
        }
        if (needsOffline) {
            if (!StringUtils.hasText(venue) || !StringUtils.hasText(building) || !StringUtils.hasText(roomNumber)) {
                throw new BusinessRuleException(mode + " interviews require venue, building, and room number");
            }
        }
    }

    private boolean isValidHttpUrl(String raw) {
        try {
            URI uri = URI.create(raw.trim());
            String scheme = uri.getScheme();
            return ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme)) && StringUtils.hasText(uri.getHost());
        } catch (Exception e) {
            return false;
        }
    }

    private RecruitmentRound resolveRound(Long roundId, Opportunity opp) {
        if (roundId == null) return null;
        RecruitmentRound round = roundRepository.findById(roundId)
                .orElseThrow(() -> new ResourceNotFoundException("Recruitment round not found"));
        if (!round.getOpportunity().getId().equals(opp.getId())) {
            throw new BusinessRuleException("Recruitment round does not belong to the specified opportunity");
        }
        return round;
    }

    private List<Application> resolveApplications(List<Long> ids, Long opportunityId) {
        List<Application> apps = new ArrayList<>();
        for (Long id : ids) {
            Application app = applicationRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Application not found: " + id));
            if (!app.getOpportunity().getId().equals(opportunityId)) {
                throw new BusinessRuleException("Application " + id + " does not belong to opportunity " + opportunityId);
            }
            if (app.getStatus() == ApplicationStatus.WITHDRAWN || app.getStatus() == ApplicationStatus.REJECTED) {
                throw new BusinessRuleException("Cannot schedule interview for a " + app.getStatus() + " application");
            }
            apps.add(app);
        }
        return apps;
    }

    private List<User> resolveInterviewers(List<Long> userIds) {
        List<User> list = new ArrayList<>();
        for (Long id : userIds) {
            User u = userRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Interviewer user not found: " + id));
            if (!Boolean.TRUE.equals(u.getIsActive())) {
                throw new BusinessRuleException("Interviewer account is inactive: " + u.getEmail());
            }
            list.add(u);
        }
        return list;
    }

    private void enforceManageAccess(Opportunity opp, UserPrincipal actor) {
        if (actor.getRole() == RoleName.RECRUITER) {
            Recruiter r = recruiterRepository.findByUser_Id(actor.getId())
                    .orElseThrow(() -> new ForbiddenException("Recruiter profile not found"));
            if (!r.getCompany().getId().equals(opp.getCompany().getId())) {
                throw new ForbiddenException("Cannot manage interviews for another company");
            }
        }
    }

    public InterviewResponse toResponse(InterviewSchedule s) {
        List<ParticipantDto> participants = participantRepository.findByInterview_Id(s.getId())
                .stream()
                .map(p -> ParticipantDto.builder()
                        .userId(p.getUser().getId())
                        .fullName(p.getUser().getFullName())
                        .email(p.getUser().getEmail())
                        .participantRole(p.getParticipantRole())
                        .applicationId(p.getApplication() != null ? p.getApplication().getId() : null)
                        .attendanceStatus(p.getAttendanceStatus())
                        .build())
                .toList();

        List<FeedbackDto> feedback = feedbackRepository.findByInterview_Id(s.getId())
                .stream().map(this::toFeedbackDto).toList();

        return InterviewResponse.builder()
                .id(s.getId())
                .opportunityId(s.getOpportunity().getId())
                .opportunityTitle(s.getOpportunity().getTitle())
                .companyName(s.getOpportunity().getCompany().getName())
                .roundId(s.getRound() != null ? s.getRound().getId() : null)
                .roundName(s.getRound() != null ? s.getRound().getName() : null)
                .title(s.getTitle())
                .mode(s.getMode())
                .startTime(s.getStartTime())
                .endTime(s.getEndTime())
                .meetingUrl(s.getMeetingUrl())
                .platformName(s.getPlatformName())
                .venue(s.getVenue())
                .building(s.getBuilding())
                .roomNumber(s.getRoomNumber())
                .status(s.getStatus())
                .rescheduleCount(s.getRescheduleCount())
                .cancellationReason(s.getCancellationReason())
                .participants(participants)
                .feedback(feedback)
                .build();
    }

    private FeedbackDto toFeedbackDto(InterviewFeedback fb) {
        return FeedbackDto.builder()
                .id(fb.getId())
                .interviewId(fb.getInterview().getId())
                .applicationId(fb.getApplication().getId())
                .candidateName(fb.getApplication().getStudent().getUser().getFullName())
                .interviewerName(fb.getInterviewer().getFullName())
                .technicalScore(fb.getTechnicalScore())
                .communicationScore(fb.getCommunicationScore())
                .problemSolvingScore(fb.getProblemSolvingScore())
                .overallRating(fb.getOverallRating())
                .recommendation(fb.getRecommendation())
                .comments(fb.getComments())
                .submittedAt(fb.getSubmittedAt())
                .build();
    }
}
