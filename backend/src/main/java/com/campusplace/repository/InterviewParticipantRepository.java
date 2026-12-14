package com.campusplace.repository;

import com.campusplace.domain.entity.InterviewParticipant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InterviewParticipantRepository extends JpaRepository<InterviewParticipant, Long> {
    List<InterviewParticipant> findByInterview_Id(Long interviewId);
    List<InterviewParticipant> findByApplication_Id(Long applicationId);
    void deleteByInterview_Id(Long interviewId);
}
