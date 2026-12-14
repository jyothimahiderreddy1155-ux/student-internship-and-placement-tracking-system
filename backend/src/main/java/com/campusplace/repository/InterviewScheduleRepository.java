package com.campusplace.repository;

import com.campusplace.domain.entity.InterviewSchedule;
import com.campusplace.domain.enums.InterviewStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface InterviewScheduleRepository extends JpaRepository<InterviewSchedule, Long> {
    List<InterviewSchedule> findAllByOrderByStartTimeAsc();
    List<InterviewSchedule> findByOpportunity_IdOrderByStartTimeAsc(Long opportunityId);
    List<InterviewSchedule> findByOpportunity_Company_IdOrderByStartTimeAsc(Long companyId);

    @Query("""
        SELECT DISTINCT i FROM InterviewSchedule i
        JOIN InterviewParticipant p ON p.interview = i
        WHERE p.user.id = :userId
          AND i.status IN :activeStatuses
          AND i.startTime < :endTime
          AND i.endTime > :startTime
          AND (:excludeInterviewId IS NULL OR i.id <> :excludeInterviewId)
    """)
    List<InterviewSchedule> findOverlappingActiveInterviewsForUser(
            @Param("userId") Long userId,
            @Param("activeStatuses") List<InterviewStatus> activeStatuses,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            @Param("excludeInterviewId") Long excludeInterviewId
    );

    @Query("""
        SELECT DISTINCT i FROM InterviewSchedule i
        JOIN InterviewParticipant p ON p.interview = i
        WHERE p.user.id = :userId
        ORDER BY i.startTime ASC
    """)
    List<InterviewSchedule> findAllForParticipantUser(@Param("userId") Long userId);

    @Query("""
        SELECT COUNT(DISTINCT i) FROM InterviewSchedule i
        JOIN InterviewParticipant p ON p.interview = i
        WHERE p.user.id = :userId
          AND p.participantRole = 'INTERVIEWER'
          AND i.status IN :activeStatuses
          AND i.startTime >= :dayStart
          AND i.startTime < :dayEnd
    """)
    long countDailyInterviewsForInterviewer(
            @Param("userId") Long userId,
            @Param("activeStatuses") List<InterviewStatus> activeStatuses,
            @Param("dayStart") LocalDateTime dayStart,
            @Param("dayEnd") LocalDateTime dayEnd
    );

    long countByStatusInAndStartTimeAfter(List<InterviewStatus> statuses, LocalDateTime after);
}
