package com.campusplace.controller;

import com.campusplace.service.ExportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/exports")
@RequiredArgsConstructor
public class ExportController {

    private final ExportService exportService;

    @GetMapping(value = "/placements.csv", produces = "text/csv")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public ResponseEntity<String> exportPlacements() {
        return csvResponse("placement_outcomes.csv", exportService.exportPlacementOutcomesCsv());
    }

    @GetMapping(value = "/applications.csv", produces = "text/csv")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN','RECRUITER')")
    public ResponseEntity<String> exportApplications(@RequestParam(required = false) Long opportunityId) {
        return csvResponse("applications.csv", exportService.exportApplicationsCsv(opportunityId));
    }

    @GetMapping(value = "/opportunities/{opportunityId}/eligibility.csv", produces = "text/csv")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN','RECRUITER')")
    public ResponseEntity<String> exportEligibility(@PathVariable Long opportunityId) {
        return csvResponse("eligibility_opp_" + opportunityId + ".csv",
                exportService.exportOpportunityEligibilityCsv(opportunityId));
    }

    private ResponseEntity<String> csvResponse(String filename, String content) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(content);
    }
}
