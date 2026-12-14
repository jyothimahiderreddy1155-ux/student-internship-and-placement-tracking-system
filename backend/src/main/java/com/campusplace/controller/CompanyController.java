package com.campusplace.controller;

import com.campusplace.domain.entity.Company;
import com.campusplace.domain.enums.CompanyVerificationStatus;
import com.campusplace.security.UserPrincipal;
import com.campusplace.service.CompanyAndAdminService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/companies")
@RequiredArgsConstructor
public class CompanyController {

    private final CompanyAndAdminService companyService;

    @GetMapping
    public ResponseEntity<List<Company>> listCompanies() {
        return ResponseEntity.ok(companyService.listCompanies());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN','RECRUITER')")
    public ResponseEntity<Company> createCompany(
            @RequestBody CompanyRequest req,
            @AuthenticationPrincipal UserPrincipal actor) {
        Company c = Company.builder()
                .name(req.getName())
                .industry(req.getIndustry())
                .website(req.getWebsite())
                .headquarters(req.getHeadquarters())
                .description(req.getDescription())
                .build();
        return ResponseEntity.ok(companyService.createCompany(c, actor));
    }

    @PutMapping("/{companyId}")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN','RECRUITER')")
    public ResponseEntity<Company> updateCompany(
            @PathVariable Long companyId,
            @RequestBody CompanyRequest req,
            @AuthenticationPrincipal UserPrincipal actor) {
        Company c = Company.builder()
                .name(req.getName())
                .industry(req.getIndustry())
                .website(req.getWebsite())
                .headquarters(req.getHeadquarters())
                .description(req.getDescription())
                .build();
        return ResponseEntity.ok(companyService.updateCompany(companyId, c, actor));
    }

    @PatchMapping("/{companyId}/verify")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public ResponseEntity<Company> verifyCompany(
            @PathVariable Long companyId,
            @RequestBody VerifyCompanyRequest req,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(companyService.verifyCompany(companyId, req.getStatus(), actor));
    }

    @Data
    public static class CompanyRequest {
        @NotBlank private String name;
        private String industry;
        private String website;
        private String headquarters;
        private String description;
    }

    @Data
    public static class VerifyCompanyRequest {
        @NotNull private CompanyVerificationStatus status;
    }
}
