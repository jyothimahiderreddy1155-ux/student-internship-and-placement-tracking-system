package com.campusplace.repository;

import com.campusplace.domain.entity.EligibilityEvaluation;
import com.campusplace.domain.enums.EligibilityStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EligibilityEvaluationRepository extends JpaRepository<EligibilityEvaluation, Long> {
    Optional<EligibilityEvaluation> findByOpportunity_IdAndStudent_Id(Long opportunityId, Long studentId);
    List<EligibilityEvaluation> findByOpportunity_Id(Long opportunityId);
    List<EligibilityEvaluation> findByStudent_Id(Long studentId);
    long countByOpportunity_IdAndStatus(Long opportunityId, EligibilityStatus status);
}
