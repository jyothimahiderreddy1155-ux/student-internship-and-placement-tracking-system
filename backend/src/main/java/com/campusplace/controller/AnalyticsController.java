package com.campusplace.controller;

import com.campusplace.security.UserPrincipal;
import com.campusplace.service.AnalyticsService;
import com.campusplace.service.AnalyticsService.DashboardSummary;
import com.campusplace.service.AnalyticsService.DataQualityIssue;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardSummary> getDashboard(@AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(analyticsService.getDashboardSummary(actor));
    }

    @GetMapping("/data-quality")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public ResponseEntity<List<DataQualityIssue>> getDataQuality() {
        return ResponseEntity.ok(analyticsService.runDataQualityChecks());
    }
}
