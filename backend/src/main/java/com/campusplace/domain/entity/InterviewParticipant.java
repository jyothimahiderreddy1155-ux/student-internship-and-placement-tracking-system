package com.campusplace.domain.entity;

import com.campusplace.domain.enums.AttendanceStatus;
import com.campusplace.domain.enums.ParticipantRole;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "interview_participants")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InterviewParticipant {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "interview_id", nullable = false)
    private InterviewSchedule interview;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "participant_role", nullable = false, length = 30)
    private ParticipantRole participantRole;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id")
    private Application application;

    @Enumerated(EnumType.STRING)
    @Column(name = "attendance_status", nullable = false, length = 30)
    @Builder.Default
    private AttendanceStatus attendanceStatus = AttendanceStatus.INVITED;

    @PrePersist
    void prePersist() {
        if (attendanceStatus == null) attendanceStatus = AttendanceStatus.INVITED;
    }
}
