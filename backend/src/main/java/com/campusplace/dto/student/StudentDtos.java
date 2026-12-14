package com.campusplace.dto.student;

import com.campusplace.domain.enums.PlacementStatus;
import com.campusplace.domain.enums.ProficiencyLevel;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class StudentDtos {

    @Data
    public static class UpdateAcademicsRequest {
        @DecimalMin("0.00") @DecimalMax("100.00")
        private BigDecimal tenthPercentage;
        @DecimalMin("0.00") @DecimalMax("100.00")
        private BigDecimal twelfthOrDiplomaPercentage;
        @DecimalMin("0.00") @DecimalMax("10.00")
        private BigDecimal cgpa;
        @Min(0)
        private Integer activeBacklogs;
        @Min(0)
        private Integer totalBacklogs;
    }

    @Data
    public static class UpdateStudentBasicRequest {
        @NotBlank
        private String fullName;
        private String phone;
        private Long branchId;
        private Long batchId;
    }

    @Data
    public static class AddSkillRequest {
        @NotBlank
        private String skillName;
        @NotNull
        private ProficiencyLevel proficiencyLevel;
        private BigDecimal yearsExperience;
    }

    @Data
    public static class AddCertificationRequest {
        @NotBlank
        private String title;
        @NotBlank
        private String issuingOrganization;
        private LocalDate issueDate;
        private LocalDate expiryDate;
        private String credentialUrl;
    }

    @Data
    public static class AddProjectRequest {
        @NotBlank
        private String title;
        private String description;
        private String techStack;
        private String projectUrl;
        private LocalDate startDate;
        private LocalDate endDate;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ResumeDto {
        private Long id;
        private String title;
        private String originalFilename;
        private Long fileSizeBytes;
        private Boolean isPrimary;
        private LocalDateTime uploadedAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SkillDto {
        private Long id;
        private String skillName;
        private ProficiencyLevel proficiencyLevel;
        private BigDecimal yearsExperience;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CertificationDto {
        private Long id;
        private String title;
        private String issuingOrganization;
        private LocalDate issueDate;
        private LocalDate expiryDate;
        private String credentialUrl;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProjectDto {
        private Long id;
        private String title;
        private String description;
        private String techStack;
        private String projectUrl;
        private LocalDate startDate;
        private LocalDate endDate;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AcademicsDto {
        private BigDecimal tenthPercentage;
        private BigDecimal twelfthOrDiplomaPercentage;
        private BigDecimal cgpa;
        private Integer activeBacklogs;
        private Integer totalBacklogs;
        private Boolean isVerified;
        private LocalDateTime verifiedAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StudentProfileResponse {
        private Long id;
        private Long userId;
        private String email;
        private String fullName;
        private String phone;
        private String rollNumber;
        private Long branchId;
        private String branchCode;
        private String branchName;
        private Long batchId;
        private Integer graduationYear;
        private String batchLabel;
        private PlacementStatus placementStatus;
        private String placedCompanyName;
        private String placedOpportunityTitle;
        private int profileCompletionPercent;
        private AcademicsDto academics;
        private List<SkillDto> skills;
        private List<CertificationDto> certifications;
        private List<ProjectDto> projects;
        private List<ResumeDto> resumes;
    }
}
