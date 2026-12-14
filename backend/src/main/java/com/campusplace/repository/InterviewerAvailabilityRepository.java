package com.campusplace.repository;

import com.campusplace.domain.entity.InterviewerAvailability;
import com.campusplace.domain.enums.AvailabilityType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface InterviewerAvailabilityRepository extends JpaRepository<InterviewerAvailability, Long> {
    List<InterviewerAvailability> findByUser_IdOrderByStartTimeAsc(Long userId);

    @Query("""
        SELECT a FROM InterviewerAvailability a
        WHERE a.user.id = :userId
          AND a.availabilityType = :type
          AND a.startTime < :endTime
          AND a.endTime > :startTime
    """)
    List<InterviewerAvailability> findOverlappingBlocks(
            @Param("userId") Long userId,
            @Param("type") AvailabilityType type,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );
}
