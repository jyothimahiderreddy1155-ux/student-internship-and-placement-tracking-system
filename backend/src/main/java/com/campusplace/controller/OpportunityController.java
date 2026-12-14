package com.campusplace.controller;

import com.campusplace.dto.eligibility.EligibilityDtos.*;
import com.campusplace.dto.opportunity.OpportunityDtos.*;
import com.campusplace.security.UserPrincipal;
import com.campusplace.service.EligibilityEngineService;
import com.campusplace.service.OpportunityService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/opportunities")
@RequiredArgsConstructor
public class OpportunityController {

    private final OpportunityService opportunityService;
    private final EligibilityEngineService eligibilityEngineService;

    @GetMapping
    public ResponseEntity<List<OpportunityResponse>> list(@AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(opportunityService.listForUser(actor));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OpportunityResponse> getById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(opportunityService.getById(id, actor));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN','RECRUITER')")
    public ResponseEntity<OpportunityResponse> create(
            @Valid @RequestBody CreateOrUpdateOpportunityRequest req,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(opportunityService.create(req, actor));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN','RECRUITER')")
    public ResponseEntity<OpportunityResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody CreateOrUpdateOpportunityRequest req,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(opportunityService.update(id, req, actor));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN','RECRUITER')")
    public ResponseEntity<OpportunityResponse> transitionStatus(
            @PathVariable Long id,
            @Valid @RequestBody OpportunityTransitionRequest req,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(opportunityService.transitionStatus(id, req, actor));
    }

    @GetMapping("/{id}/eligibility-rule")
    public ResponseEntity<EligibilityRuleDto> getRule(@PathVariable Long id) {
        return ResponseEntity.ok(eligibilityEngineService.getRule(id));
    }

    @PutMapping("/{id}/eligibility-rule")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN','RECRUITER')")
    public ResponseEntity<EligibilityRuleDto> updateRule(
            @PathVariable Long id,
            @RequestBody EligibilityRuleDto dto) {
        return ResponseEntity.ok(eligibilityEngineService.updateRule(id, dto));
    }

    @GetMapping("/{id}/eligibility")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN','RECRUITER')")
    public ResponseEntity<List<EligibilityEvaluationDto>> getEvaluations(@PathVariable Long id) {
        return ResponseEntity.ok(eligibilityEngineService.getOpportunityEvaluations(id));
    }

    @PostMapping("/{id}/eligibility/{studentId}/override")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public ResponseEntity<EligibilityEvaluationDto> overrideEligibility(
            @PathVariable Long id,
            @PathVariable Long studentId,
            @Valid @RequestBody OverrideEligibilityRequest req,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(eligibilityEngineService.overrideEligibility(id, studentId, req.getReason(), actor.getId()));
    }
}
