package com.campusplace.controller;

import com.campusplace.dto.application.ApplicationDtos.*;
import com.campusplace.security.UserPrincipal;
import com.campusplace.service.ApplicationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
public class ApplicationController {

    private final ApplicationService applicationService;

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApplicationResponse> apply(
            @Valid @RequestBody ApplyRequest req,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(applicationService.apply(req, actor));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<List<ApplicationResponse>> getMyApplications(@AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(applicationService.getMyApplications(actor));
    }

    @GetMapping
    public ResponseEntity<List<ApplicationResponse>> listAll(@AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(applicationService.getAllForActor(actor));
    }

    @GetMapping("/opportunity/{opportunityId}")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN','RECRUITER')")
    public ResponseEntity<List<ApplicationResponse>> getByOpportunity(
            @PathVariable Long opportunityId,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(applicationService.getByOpportunity(opportunityId, actor));
    }

    @PatchMapping("/{applicationId}/status")
    public ResponseEntity<ApplicationResponse> transition(
            @PathVariable Long applicationId,
            @Valid @RequestBody TransitionApplicationRequest req,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(applicationService.transition(applicationId, req, actor));
    }
}
