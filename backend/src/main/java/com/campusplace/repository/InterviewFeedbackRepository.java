package com.campusplace.repository;

import com.campusplace.domain.entity.InterviewFeedback;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InterviewFeedbackRepository extends JpaRepository<InterviewFeedback, Long> {
    List<InterviewFeedback> findByInterview_Id(Long interviewId);
    List<InterviewFeedback> findByApplication_Id(Long applicationId);
    Optional<InterviewFeedback> findByInterview_IdAndApplication_IdAndInterviewer_Id(Long interviewId, Long applicationId, Long interviewerId);
}
