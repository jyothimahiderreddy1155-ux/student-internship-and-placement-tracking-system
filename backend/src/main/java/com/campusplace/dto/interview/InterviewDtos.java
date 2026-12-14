package com.campusplace.dto.interview;

import com.campusplace.domain.enums.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

public class InterviewDtos {

    @Data
    public static class ScheduleInterviewRequest {
        @NotNull
        private Long opportunityId;
        private Long roundId;
        @NotBlank
        private String title;
        @NotNull
        private InterviewMode mode;
        @NotNull
        private LocalDateTime startTime;
        @NotNull
        private LocalDateTime endTime;
        private String meetingUrl;
        private String platformName;
        private String venue;
        private String building;
        private String roomNumber;
        @NotEmpty(message = "At least one application/candidate must be specified")
        private List<Long> applicationIds;
        @NotEmpty(message = "At least one interviewer user ID must be specified")
        private List<Long> interviewerUserIds;
    }

    @Data
    public static class AutoScheduleRequest {
        @NotNull
        private Long opportunityId;
        private Long roundId;
        private String titlePrefix;
        @NotNull
        private InterviewMode mode;
        @NotNull
        private LocalDateTime windowStart;
        @NotNull
        private LocalDateTime windowEnd;
        @NotNull @Min(15) @Max(240)
        private Integer durationMinutes;
        @Min(0) @Max(120)
        private Integer bufferMinutes = 10;
        private String meetingUrl;
        private String platformName;
        private String venue;
        private String building;
        private String roomNumber;
        @NotEmpty
        private List<Long> applicationIds;
        @NotEmpty
        private List<Long> interviewerUserIds;
    }

    @Data
    public static class RescheduleRequest {
        @NotNull
        private LocalDateTime startTime;
        @NotNull
        private LocalDateTime endTime;
        private InterviewMode mode;
        private String meetingUrl;
        private String platformName;
        private String venue;
        private String building;
        private String roomNumber;
        private String reason;
    }

    @Data
    public static class CancelInterviewRequest {
        @NotBlank(message = "Cancellation reason is required")
        private String reason;
    }

    @Data
    public static class SubmitFeedbackRequest {
        @NotNull
        private Long applicationId;
        @Min(1) @Max(5)
        private Integer technicalScore;
        @Min(1) @Max(5)
        private Integer communicationScore;
        @Min(1) @Max(5)
        private Integer problemSolvingScore;
        @NotNull @Min(1) @Max(5)
        private Integer overallRating;
        @NotBlank
        private String recommendation;
        private String comments;
    }

    @Data
    public static class AvailabilityBlockRequest {
        @NotNull
        private LocalDateTime startTime;
        @NotNull
        private LocalDateTime endTime;
        private AvailabilityType availabilityType = AvailabilityType.UNAVAILABLE;
        private String reason;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ParticipantDto {
        private Long userId;
        private String fullName;
        private String email;
        private ParticipantRole participantRole;
        private Long applicationId;
        private AttendanceStatus attendanceStatus;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FeedbackDto {
        private Long id;
        private Long interviewId;
        private Long applicationId;
        private String candidateName;
        private String interviewerName;
        private Integer technicalScore;
        private Integer communicationScore;
        private Integer problemSolvingScore;
        private Integer overallRating;
        private String recommendation;
        private String comments;
        private LocalDateTime submittedAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InterviewResponse {
        private Long id;
        private Long opportunityId;
        private String opportunityTitle;
        private String companyName;
        private Long roundId;
        private String roundName;
        private String title;
        private InterviewMode mode;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private String meetingUrl;
        private String platformName;
        private String venue;
        private String building;
        private String roomNumber;
        private InterviewStatus status;
        private Integer rescheduleCount;
        private String cancellationReason;
        private List<ParticipantDto> participants;
        private List<FeedbackDto> feedback;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UnscheduledCandidateReport {
        private Long applicationId;
        private String studentName;
        private String rollNumber;
        private String reason;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AutoScheduleResponse {
        private List<InterviewResponse> scheduled;
        private List<UnscheduledCandidateReport> unscheduled;
    }
}
