package com.campusplace.service;

import com.campusplace.domain.entity.*;
import com.campusplace.domain.enums.*;
import com.campusplace.dto.application.ApplicationDtos.*;
import com.campusplace.exception.BusinessRuleException;
import com.campusplace.exception.ConflictException;
import com.campusplace.exception.ForbiddenException;
import com.campusplace.exception.ResourceNotFoundException;
import com.campusplace.repository.*;
import com.campusplace.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final ApplicationStatusHistoryRepository historyRepository;
    private final OpportunityRepository opportunityRepository;
    private final StudentRepository studentRepository;
    private final StudentAcademicsRepository academicsRepository;
    private final ResumeRepository resumeRepository;
    private final RecruiterRepository recruiterRepository;
    private final UserRepository userRepository;
    private final EligibilityEngineService eligibilityEngineService;
    private final PlatformSettingService settingService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    private static final Map<ApplicationStatus, Set<ApplicationStatus>> ALLOWED_TRANSITIONS = Map.of(
            ApplicationStatus.APPLIED, Set.of(ApplicationStatus.UNDER_REVIEW, ApplicationStatus.SHORTLISTED, ApplicationStatus.ASSESSMENT, ApplicationStatus.INTERVIEW, ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN),
            ApplicationStatus.UNDER_REVIEW, Set.of(ApplicationStatus.SHORTLISTED, ApplicationStatus.ASSESSMENT, ApplicationStatus.INTERVIEW, ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN),
            ApplicationStatus.SHORTLISTED, Set.of(ApplicationStatus.ASSESSMENT, ApplicationStatus.INTERVIEW, ApplicationStatus.SELECTED, ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN),
            ApplicationStatus.ASSESSMENT, Set.of(ApplicationStatus.SHORTLISTED, ApplicationStatus.INTERVIEW, ApplicationStatus.SELECTED, ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN),
            ApplicationStatus.INTERVIEW, Set.of(ApplicationStatus.SELECTED, ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN),
            ApplicationStatus.SELECTED, Set.of(ApplicationStatus.OFFER_ACCEPTED, ApplicationStatus.OFFER_DECLINED),
            ApplicationStatus.OFFER_ACCEPTED, Set.of(),
            ApplicationStatus.OFFER_DECLINED, Set.of(),
            ApplicationStatus.REJECTED, Set.of(),
            ApplicationStatus.WITHDRAWN, Set.of()
    );

    @Transactional
    public ApplicationResponse apply(ApplyRequest req, UserPrincipal actor) {
        Student student = studentRepository.findByUser_Id(actor.getId())
                .orElseThrow(() -> new ForbiddenException("Only registered students can apply"));
        Opportunity opp = opportunityRepository.findById(req.getOpportunityId())
                .orElseThrow(() -> new ResourceNotFoundException("Opportunity not found"));

        if (opp.getStatus() != OpportunityStatus.APPLICATIONS_OPEN && opp.getStatus() != OpportunityStatus.PUBLISHED) {
            throw new BusinessRuleException("Applications are not open for this opportunity (current status: " + opp.getStatus() + ")");
        }

        LocalDateTime now = LocalDateTime.now();
        if (opp.getApplicationOpenAt() != null && now.isBefore(opp.getApplicationOpenAt())) {
            throw new BusinessRuleException("Application window has not opened yet");
        }
        if (opp.getApplicationCloseAt() != null && now.isAfter(opp.getApplicationCloseAt())) {
            throw new BusinessRuleException("Application deadline has passed");
        }

        if (applicationRepository.existsByOpportunity_IdAndStudent_Id(opp.getId(), student.getId())) {
            throw new ConflictException("You have already applied to this opportunity");
        }

        // Single-offer / Dream-offer placement policy check
        if (student.getPlacementStatus() == PlacementStatus.OPTED_OUT) {
            throw new ForbiddenException("Students who opted out of placement cannot apply");
        }
        if (student.getPlacementStatus() == PlacementStatus.PLACED
                && opp.getOpportunityType() == OpportunityType.FULL_TIME
                && settingService.getBoolean("single_offer_policy_enabled", true)) {
            Opportunity placedOpp = student.getPlacedOpportunity();
            BigDecimal multiplier = settingService.getDecimal("dream_offer_ctc_multiplier", new BigDecimal("1.5"));
            boolean dreamEligible = placedOpp != null
                    && placedOpp.getCompensationAmount() != null
                    && opp.getCompensationAmount() != null
                    && placedOpp.getCompensationUnit() == opp.getCompensationUnit()
                    && opp.getCompensationAmount().compareTo(placedOpp.getCompensationAmount().multiply(multiplier)) >= 0;
            if (!dreamEligible) {
                throw new ForbiddenException("Single-offer policy restricts already-placed students unless the role qualifies as a Dream Offer (" + multiplier + "x current CTC)");
            }
        }

        // Server-side Eligibility Guard
        EligibilityEvaluation eval = eligibilityEngineService.evaluateAndPersist(student, opp);
        if (eval.getStatus() != EligibilityStatus.ELIGIBLE) {
            throw new ForbiddenException("You are not eligible to apply for this opportunity (status: " + eval.getStatus() + ")");
        }

        Resume resume;
        if (req.getResumeId() != null) {
            resume = resumeRepository.findById(req.getResumeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));
            if (!resume.getStudent().getId().equals(student.getId())) {
                throw new ForbiddenException("Selected resume does not belong to you");
            }
        } else {
            resume = resumeRepository.findByStudent_IdAndIsPrimaryTrue(student.getId())
                    .or(() -> resumeRepository.findByStudent_IdOrderByIsPrimaryDescUploadedAtDesc(student.getId()).stream().findFirst())
                    .orElseThrow(() -> new BusinessRuleException("Please upload a PDF resume before applying"));
        }

        Application app = applicationRepository.save(Application.builder()
                .opportunity(opp)
                .student(student)
                .resume(resume)
                .status(ApplicationStatus.APPLIED)
                .build());

        recordHistory(app, null, ApplicationStatus.APPLIED, student.getUser(), "Application submitted by student");
        if (student.getPlacementStatus() == PlacementStatus.UNPLACED) {
            student.setPlacementStatus(PlacementStatus.IN_PROCESS);
            studentRepository.save(student);
        }

        notificationService.notifyUser(student.getUser(),
                "Application Submitted: " + opp.getTitle(),
                "Your application for " + opp.getTitle() + " at " + opp.getCompany().getName() + " has been received.",
                "APPLICATION_SUBMITTED", "APPLICATION", app.getId());

        auditLogService.log("APPLICATION_SUBMITTED", "APPLICATION", String.valueOf(app.getId()), null,
                "student=" + student.getRollNumber() + ",opportunity=" + opp.getId());
        return toResponse(app);
    }

    @Transactional
    public ApplicationResponse transition(Long applicationId, TransitionApplicationRequest req, UserPrincipal actor) {
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));

        ApplicationStatus current = app.getStatus();
        ApplicationStatus target = req.getTargetStatus();

        if (!ALLOWED_TRANSITIONS.getOrDefault(current, Set.of()).contains(target)) {
            throw new BusinessRuleException("Invalid application status transition from " + current + " to " + target);
        }

        if (actor.getRole() == RoleName.STUDENT) {
            if (!app.getStudent().getUser().getId().equals(actor.getId())) {
                throw new ForbiddenException("Cannot modify another student's application");
            }
            if (target != ApplicationStatus.WITHDRAWN
                    && !(current == ApplicationStatus.SELECTED && (target == ApplicationStatus.OFFER_ACCEPTED || target == ApplicationStatus.OFFER_DECLINED))) {
                throw new ForbiddenException("Students can only withdraw pending applications or accept/decline an offer");
            }
        } else if (actor.getRole() == RoleName.RECRUITER) {
            Recruiter r = recruiterRepository.findByUser_Id(actor.getId())
                    .orElseThrow(() -> new ForbiddenException("Recruiter profile not found"));
            if (!r.getCompany().getId().equals(app.getOpportunity().getCompany().getId())) {
                throw new ForbiddenException("Cannot modify applications for another company");
            }
            if (target == ApplicationStatus.WITHDRAWN) {
                throw new ForbiddenException("Only students can withdraw an application");
            }
        }

        User changer = userRepository.findById(actor.getId()).orElse(null);
        app.setStatus(target);
        if (actor.getRole() == RoleName.RECRUITER && req.getRemarks() != null) {
            app.setRecruiterNotes(req.getRemarks());
        } else if ((actor.getRole() == RoleName.PLACEMENT_OFFICER || actor.getRole() == RoleName.ADMIN) && req.getRemarks() != null) {
            app.setOfficerRemarks(req.getRemarks());
        }
        app = applicationRepository.save(app);
        recordHistory(app, current, target, changer, req.getRemarks());

        if (target == ApplicationStatus.SELECTED || target == ApplicationStatus.OFFER_ACCEPTED) {
            Student s = app.getStudent();
            s.setPlacementStatus(PlacementStatus.PLACED);
            s.setPlacedOpportunity(app.getOpportunity());
            studentRepository.save(s);
        }

        notificationService.notifyUser(app.getStudent().getUser(),
                "Application Status Updated: " + target,
                "Your application for " + app.getOpportunity().getTitle() + " (" + app.getOpportunity().getCompany().getName() + ") moved from " + current + " to " + target + ".",
                "APPLICATION_STATUS", "APPLICATION", app.getId());

        auditLogService.log("APPLICATION_STATUS_CHANGED", "APPLICATION", String.valueOf(app.getId()),
                "status=" + current, "status=" + target);
        return toResponse(app);
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getMyApplications(UserPrincipal actor) {
        Student student = studentRepository.findByUser_Id(actor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
        return applicationRepository.findByStudent_IdOrderByAppliedAtDesc(student.getId())
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getByOpportunity(Long opportunityId, UserPrincipal actor) {
        Opportunity opp = opportunityRepository.findById(opportunityId)
                .orElseThrow(() -> new ResourceNotFoundException("Opportunity not found"));
        if (actor.getRole() == RoleName.RECRUITER) {
            Recruiter r = recruiterRepository.findByUser_Id(actor.getId())
                    .orElseThrow(() -> new ForbiddenException("Recruiter profile not found"));
            if (!r.getCompany().getId().equals(opp.getCompany().getId())) {
                throw new ForbiddenException("Cannot view applications for another company");
            }
        }
        return applicationRepository.findByOpportunity_IdOrderByAppliedAtDesc(opportunityId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getAllForActor(UserPrincipal actor) {
        if (actor.getRole() == RoleName.STUDENT) {
            return getMyApplications(actor);
        }
        if (actor.getRole() == RoleName.RECRUITER) {
            Recruiter r = recruiterRepository.findByUser_Id(actor.getId())
                    .orElseThrow(() -> new ForbiddenException("Recruiter profile not found"));
            return applicationRepository.findByOpportunity_Company_IdOrderByAppliedAtDesc(r.getCompany().getId())
                    .stream().map(this::toResponse).toList();
        }
        return applicationRepository.findAll().stream()
                .sorted(Comparator.comparing(Application::getAppliedAt).reversed())
                .map(this::toResponse)
                .toList();
    }

    private void recordHistory(Application app, ApplicationStatus from, ApplicationStatus to, User by, String remarks) {
        historyRepository.save(ApplicationStatusHistory.builder()
                .application(app)
                .fromStatus(from)
                .toStatus(to)
                .changedBy(by)
                .remarks(remarks)
                .build());
    }

    public ApplicationResponse toResponse(Application app) {
        Student s = app.getStudent();
        BigDecimal cgpa = academicsRepository.findByStudent_Id(s.getId()).map(StudentAcademics::getCgpa).orElse(null);
        List<StatusHistoryDto> hist = historyRepository.findByApplication_IdOrderByChangedAtAsc(app.getId())
                .stream()
                .map(h -> StatusHistoryDto.builder()
                        .id(h.getId())
                        .fromStatus(h.getFromStatus())
                        .toStatus(h.getToStatus())
                        .changedByName(h.getChangedBy() != null ? h.getChangedBy().getFullName() : "System")
                        .remarks(h.getRemarks())
                        .changedAt(h.getChangedAt())
                        .build())
                .toList();

        return ApplicationResponse.builder()
                .id(app.getId())
                .opportunityId(app.getOpportunity().getId())
                .opportunityTitle(app.getOpportunity().getTitle())
                .companyName(app.getOpportunity().getCompany().getName())
                .studentId(s.getId())
                .studentUserId(s.getUser().getId())
                .studentName(s.getUser().getFullName())
                .studentEmail(s.getUser().getEmail())
                .rollNumber(s.getRollNumber())
                .branchCode(s.getBranch().getCode())
                .graduationYear(s.getBatch().getGraduationYear())
                .cgpa(cgpa)
                .resumeId(app.getResume().getId())
                .resumeTitle(app.getResume().getTitle())
                .resumeFilename(app.getResume().getOriginalFilename())
                .status(app.getStatus())
                .recruiterNotes(app.getRecruiterNotes())
                .officerRemarks(app.getOfficerRemarks())
                .appliedAt(app.getAppliedAt())
                .updatedAt(app.getUpdatedAt())
                .history(hist)
                .build();
    }
}
