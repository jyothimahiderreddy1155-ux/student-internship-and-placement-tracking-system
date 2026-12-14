package com.campusplace.repository;

import com.campusplace.domain.entity.EligibilityRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EligibilityRuleRepository extends JpaRepository<EligibilityRule, Long> {
    Optional<EligibilityRule> findByOpportunity_Id(Long opportunityId);
}
