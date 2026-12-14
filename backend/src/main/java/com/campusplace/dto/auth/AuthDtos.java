package com.campusplace.dto.auth;

import com.campusplace.domain.enums.RoleName;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

public class AuthDtos {

    @Data
    public static class LoginRequest {
        @NotBlank @Email
        private String email;
        @NotBlank
        private String password;
    }

    @Data
    public static class RegisterRequest {
        @NotBlank @Email
        private String email;
        @NotBlank @Size(min = 8, max = 100)
        private String password;
        @NotBlank @Size(max = 150)
        private String fullName;
        private String phone;
        private RoleName role = RoleName.STUDENT;
        // Student registration fields
        private String rollNumber;
        private Long branchId;
        private Long batchId;
        // Recruiter registration fields
        private Long companyId;
        private String companyName;
        private String designation;
    }

    @Data
    public static class RefreshTokenRequest {
        @NotBlank
        private String refreshToken;
    }

    @Data
    @lombok.Builder
    public static class AuthResponse {
        private String accessToken;
        private String refreshToken;
        private UserSummary user;
    }

    @Data
    @lombok.Builder
    public static class UserSummary {
        private Long id;
        private String email;
        private String fullName;
        private String phone;
        private RoleName role;
        private Boolean isActive;
        private Long studentId;
        private Long recruiterId;
        private Long companyId;
    }
}
