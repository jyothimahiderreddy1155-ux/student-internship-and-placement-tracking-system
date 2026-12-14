package com.campusplace.dto.application;

import com.campusplace.domain.enums.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class ApplicationDtos {

    @Data
    public static class ApplyRequest {
        @NotNull
        private Long opportunityId;
        private Long resumeId;
    }

    @Data
    public static class TransitionApplicationRequest {
        @NotNull
        private ApplicationStatus targetStatus;
        private String remarks;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StatusHistoryDto {
        private Long id;
        private ApplicationStatus fromStatus;
        private ApplicationStatus toStatus;
        private String changedByName;
        private String remarks;
        private LocalDateTime changedAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ApplicationResponse {
        private Long id;
        private Long opportunityId;
        private String opportunityTitle;
        private String companyName;
        private Long studentId;
        private Long studentUserId;
        private String studentName;
        private String studentEmail;
        private String rollNumber;
        private String branchCode;
        private Integer graduationYear;
        private BigDecimal cgpa;
        private Long resumeId;
        private String resumeTitle;
        private String resumeFilename;
        private ApplicationStatus status;
        private String recruiterNotes;
        private String officerRemarks;
        private LocalDateTime appliedAt;
        private LocalDateTime updatedAt;
        private List<StatusHistoryDto> history;
    }
}
