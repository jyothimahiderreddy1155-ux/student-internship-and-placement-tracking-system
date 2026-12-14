package com.campusplace.repository;

import com.campusplace.domain.entity.RecruitmentRound;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RecruitmentRoundRepository extends JpaRepository<RecruitmentRound, Long> {
    List<RecruitmentRound> findByOpportunity_IdOrderByRoundNumberAsc(Long opportunityId);
}
