package com.campusplace.controller;

import com.campusplace.domain.entity.InterviewerAvailability;
import com.campusplace.domain.enums.RoleName;
import com.campusplace.dto.auth.AuthDtos.UserSummary;
import com.campusplace.dto.interview.InterviewDtos.*;
import com.campusplace.repository.UserRepository;
import com.campusplace.security.UserPrincipal;
import com.campusplace.service.AuthService;
import com.campusplace.service.InterviewSchedulingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Stream;

@RestController
@RequestMapping("/api/interviews")
@RequiredArgsConstructor
public class InterviewController {

    private final InterviewSchedulingService schedulingService;
    private final UserRepository userRepository;
    private final AuthService authService;

    @GetMapping
    public ResponseEntity<List<InterviewResponse>> list(@AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(schedulingService.listForActor(actor));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN','RECRUITER')")
    public ResponseEntity<InterviewResponse> schedule(
            @Valid @RequestBody ScheduleInterviewRequest req,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(schedulingService.scheduleInterview(req, actor));
    }

    @PostMapping("/auto-schedule")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN','RECRUITER')")
    public ResponseEntity<AutoScheduleResponse> autoSchedule(
            @Valid @RequestBody AutoScheduleRequest req,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(schedulingService.autoSchedule(req, actor));
    }

    @PatchMapping("/{interviewId}/reschedule")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN','RECRUITER')")
    public ResponseEntity<InterviewResponse> reschedule(
            @PathVariable Long interviewId,
            @Valid @RequestBody RescheduleRequest req,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(schedulingService.reschedule(interviewId, req, actor));
    }

    @PatchMapping("/{interviewId}/cancel")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN','RECRUITER')")
    public ResponseEntity<InterviewResponse> cancel(
            @PathVariable Long interviewId,
            @Valid @RequestBody CancelInterviewRequest req,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(schedulingService.cancel(interviewId, req, actor));
    }

    @PatchMapping("/{interviewId}/complete")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN','RECRUITER')")
    public ResponseEntity<InterviewResponse> markCompleted(
            @PathVariable Long interviewId,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(schedulingService.markCompleted(interviewId, actor));
    }

    @PostMapping("/{interviewId}/feedback")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN','RECRUITER')")
    public ResponseEntity<FeedbackDto> submitFeedback(
            @PathVariable Long interviewId,
            @Valid @RequestBody SubmitFeedbackRequest req,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(schedulingService.submitFeedback(interviewId, req, actor));
    }

    @GetMapping("/interviewers")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN','RECRUITER')")
    public ResponseEntity<List<UserSummary>> listEligibleInterviewers() {
        List<UserSummary> list = Stream.concat(
                userRepository.findByRole_Name(RoleName.RECRUITER).stream(),
                userRepository.findByRole_Name(RoleName.PLACEMENT_OFFICER).stream()
        ).filter(u -> Boolean.TRUE.equals(u.getIsActive())).map(authService::toUserSummary).toList();
        return ResponseEntity.ok(list);
    }

    @GetMapping("/availability/me")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN','RECRUITER')")
    public ResponseEntity<List<InterviewerAvailability>> myAvailability(@AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(schedulingService.getMyAvailabilityBlocks(actor));
    }

    @PostMapping("/availability")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN','RECRUITER')")
    public ResponseEntity<InterviewerAvailability> addAvailability(
            @Valid @RequestBody AvailabilityBlockRequest req,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(schedulingService.addAvailabilityBlock(req, actor));
    }

    @DeleteMapping("/availability/{id}")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN','RECRUITER')")
    public ResponseEntity<Void> deleteAvailability(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal actor) {
        schedulingService.deleteAvailabilityBlock(id, actor);
        return ResponseEntity.noContent().build();
    }
}
