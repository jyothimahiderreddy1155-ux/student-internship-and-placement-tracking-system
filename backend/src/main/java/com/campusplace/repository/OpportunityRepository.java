package com.campusplace.repository;

import com.campusplace.domain.entity.Opportunity;
import com.campusplace.domain.enums.OpportunityStatus;
import com.campusplace.domain.enums.OpportunityType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OpportunityRepository extends JpaRepository<Opportunity, Long> {
    List<Opportunity> findByCompany_IdOrderByCreatedAtDesc(Long companyId);
    List<Opportunity> findByStatusInOrderByCreatedAtDesc(List<OpportunityStatus> statuses);
    List<Opportunity> findAllByOrderByCreatedAtDesc();
    long countByStatusIn(List<OpportunityStatus> statuses);
    long countByOpportunityType(OpportunityType type);
}
