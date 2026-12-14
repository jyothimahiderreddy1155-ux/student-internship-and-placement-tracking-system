package com.campusplace.controller;

import com.campusplace.domain.entity.AuditLog;
import com.campusplace.domain.entity.PlatformSetting;
import com.campusplace.domain.enums.RoleName;
import com.campusplace.dto.auth.AuthDtos.UserSummary;
import com.campusplace.security.UserPrincipal;
import com.campusplace.service.AuditLogService;
import com.campusplace.service.CompanyAndAdminService;
import com.campusplace.service.PlatformSettingService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final CompanyAndAdminService adminService;
    private final PlatformSettingService settingService;
    private final AuditLogService auditLogService;

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserSummary>> listUsers() {
        return ResponseEntity.ok(adminService.listAllUsers());
    }

    @PostMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserSummary> createUser(@Valid @RequestBody CreateUserRequest req) {
        return ResponseEntity.ok(adminService.createUser(
                req.getEmail(), req.getPassword(), req.getFullName(), req.getPhone(),
                req.getRole(), req.getRollNumber(), req.getBranchId(), req.getBatchId(),
                req.getCompanyId(), req.getDesignation()));
    }

    @PatchMapping("/users/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserSummary> updateUserStatus(
            @PathVariable Long id,
            @RequestBody Map<String, Boolean> body,
            @AuthenticationPrincipal UserPrincipal actor) {
        boolean active = Boolean.TRUE.equals(body.get("isActive"));
        return ResponseEntity.ok(adminService.updateUserStatus(id, active, actor));
    }

    @PutMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserSummary> updateUser(@PathVariable Long id, @RequestBody UpdateUserRequest req) {
        return ResponseEntity.ok(adminService.updateUserRoleAndDetails(id, req.getFullName(), req.getPhone(), req.getRole()));
    }

    @GetMapping("/settings")
    @PreAuthorize("hasAnyRole('ADMIN','PLACEMENT_OFFICER')")
    public ResponseEntity<List<PlatformSetting>> listSettings() {
        return ResponseEntity.ok(settingService.findAll());
    }

    @PutMapping("/settings")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<PlatformSetting>> updateSettings(@RequestBody Map<String, String> updates) {
        return ResponseEntity.ok(settingService.updateSettings(updates));
    }

    @GetMapping("/audit-logs")
    @PreAuthorize("hasAnyRole('ADMIN','PLACEMENT_OFFICER')")
    public ResponseEntity<Page<AuditLog>> listAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size) {
        return ResponseEntity.ok(auditLogService.findAll(PageRequest.of(page, size)));
    }

    @Data
    public static class CreateUserRequest {
        @NotBlank @Email private String email;
        @NotBlank private String password;
        @NotBlank private String fullName;
        private String phone;
        @NotNull private RoleName role;
        private String rollNumber;
        private Long branchId;
        private Long batchId;
        private Long companyId;
        private String designation;
    }

    @Data
    public static class UpdateUserRequest {
        private String fullName;
        private String phone;
        private RoleName role;
    }
}
