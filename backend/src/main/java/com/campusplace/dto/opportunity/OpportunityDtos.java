package com.campusplace.dto.opportunity;

import com.campusplace.domain.enums.*;
import com.campusplace.dto.eligibility.EligibilityDtos.EligibilityEvaluationDto;
import com.campusplace.dto.eligibility.EligibilityDtos.EligibilityRuleDto;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class OpportunityDtos {

    @Data
    public static class RoundDto {
        private Long id;
        @NotNull
        private Integer roundNumber;
        @NotBlank
        private String name;
        @NotNull
        private RoundType roundType;
        private LocalDateTime scheduledDate;
        private String notes;
    }

    @Data
    public static class CreateOrUpdateOpportunityRequest {
        private Long companyId;
        @NotBlank
        private String title;
        @NotNull
        private OpportunityType opportunityType;
        private String description;
        private BigDecimal compensationAmount;
        @NotNull
        private CompensationUnit compensationUnit;
        private String location;
        @NotNull
        private WorkMode workMode;
        @NotNull @Min(1)
        private Integer vacancies;
        private LocalDateTime applicationOpenAt;
        private LocalDateTime applicationCloseAt;
        private EligibilityRuleDto eligibilityRule;
        private List<RoundDto> rounds;
        private boolean submitForApproval;
    }

    @Data
    public static class OpportunityTransitionRequest {
        @NotNull
        private OpportunityStatus targetStatus;
        private String reason;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OpportunityResponse {
        private Long id;
        private Long companyId;
        private String companyName;
        private CompanyVerificationStatus companyVerificationStatus;
        private String title;
        private OpportunityType opportunityType;
        private String description;
        private BigDecimal compensationAmount;
        private CompensationUnit compensationUnit;
        private String location;
        private WorkMode workMode;
        private Integer vacancies;
        private LocalDateTime applicationOpenAt;
        private LocalDateTime applicationCloseAt;
        private OpportunityStatus status;
        private String cancellationReason;
        private LocalDateTime createdAt;
        private EligibilityRuleDto eligibilityRule;
        private List<RoundDto> rounds;
        private EligibilityEvaluationDto myEligibility;
        private Long applicationCount;
        private Boolean alreadyApplied;
        private SkillGapSummary skillGap;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SkillGapSummary {
        private int totalRequiredSkills;
        private int matchedSkillsCount;
        private List<String> matchedSkills;
        private List<String> missingSkills;
        private int readinessPercent;
        private String note;
    }
}
