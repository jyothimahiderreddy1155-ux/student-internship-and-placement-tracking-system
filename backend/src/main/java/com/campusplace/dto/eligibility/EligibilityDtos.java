package com.campusplace.dto.eligibility;

import com.campusplace.domain.enums.EligibilityStatus;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class EligibilityDtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CustomCondition {
        private String field;
        private String operator;
        private Object value;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class EligibilityRuleDto {
        private BigDecimal minCgpa;
        private Integer maxActiveBacklogs;
        private Integer maxTotalBacklogs;
        private BigDecimal minTenthPercentage;
        private BigDecimal minTwelfthOrDiplomaPercentage;
        private List<String> allowedBranches;
        private List<Integer> allowedGraduationYears;
        private List<String> requiredSkills;
        private List<String> requiredCertifications;
        private List<CustomCondition> customConditions;
        @Builder.Default
        private Boolean allowOfficerOverride = true;
        private Integer ruleVersion;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class EvaluationDetailsPayload {
        private List<String> satisfiedCriteria;
        private List<String> failedCriteria;
        private List<String> missingFields;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class EligibilityEvaluationDto {
        private Long id;
        private Long opportunityId;
        private String opportunityTitle;
        private Long studentId;
        private String studentName;
        private String rollNumber;
        private String branchCode;
        private Integer graduationYear;
        private BigDecimal cgpa;
        private EligibilityStatus status;
        private Boolean isOverridden;
        private String overrideReason;
        private String overriddenByName;
        private Integer ruleVersion;
        private LocalDateTime evaluatedAt;
        private List<String> satisfiedCriteria;
        private List<String> failedCriteria;
        private List<String> missingFields;
    }

    @Data
    public static class OverrideEligibilityRequest {
        @NotBlank(message = "Override reason is mandatory")
        private String reason;
    }
}
