package com.campusplace.controller;

import com.campusplace.domain.entity.AcademicBatch;
import com.campusplace.domain.entity.Branch;
import com.campusplace.domain.entity.Company;
import com.campusplace.domain.entity.Department;
import com.campusplace.domain.enums.CompanyVerificationStatus;
import com.campusplace.repository.CompanyRepository;
import com.campusplace.service.CompanyAndAdminService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/master")
@RequiredArgsConstructor
public class MasterDataController {

    private final CompanyAndAdminService adminService;
    private final CompanyRepository companyRepository;

    @GetMapping("/public/metadata")
    public ResponseEntity<Map<String, Object>> getPublicMetadata() {
        List<Department> departments = adminService.listDepartments();
        List<Branch> branches = adminService.listBranches();
        List<AcademicBatch> batches = adminService.listBatches();
        List<Company> companies = companyRepository.findByVerificationStatus(CompanyVerificationStatus.VERIFIED);
        return ResponseEntity.ok(Map.of(
                "departments", departments,
                "branches", branches,
                "batches", batches,
                "verifiedCompanies", companies
        ));
    }

    @GetMapping("/departments")
    public ResponseEntity<List<Department>> listDepartments() {
        return ResponseEntity.ok(adminService.listDepartments());
    }

    @PostMapping("/departments")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Department> createDepartment(@RequestBody CreateDepartmentRequest req) {
        return ResponseEntity.ok(adminService.createDepartment(req.getCode(), req.getName()));
    }

    @GetMapping("/branches")
    public ResponseEntity<List<Branch>> listBranches() {
        return ResponseEntity.ok(adminService.listBranches());
    }

    @PostMapping("/branches")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Branch> createBranch(@RequestBody CreateBranchRequest req) {
        return ResponseEntity.ok(adminService.createBranch(req.getDepartmentId(), req.getCode(), req.getName(), req.getDegreeType()));
    }

    @GetMapping("/batches")
    public ResponseEntity<List<AcademicBatch>> listBatches() {
        return ResponseEntity.ok(adminService.listBatches());
    }

    @PostMapping("/batches")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AcademicBatch> createBatch(@RequestBody CreateBatchRequest req) {
        return ResponseEntity.ok(adminService.createBatch(req.getGraduationYear(), req.getLabel(), req.isActive()));
    }

    @Data
    public static class CreateDepartmentRequest {
        @NotBlank private String code;
        @NotBlank private String name;
    }

    @Data
    public static class CreateBranchRequest {
        @NotNull private Long departmentId;
        @NotBlank private String code;
        @NotBlank private String name;
        @NotBlank private String degreeType;
    }

    @Data
    public static class CreateBatchRequest {
        @NotNull private Integer graduationYear;
        @NotBlank private String label;
        private boolean active = true;
    }
}
