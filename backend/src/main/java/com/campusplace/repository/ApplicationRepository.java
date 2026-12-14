package com.campusplace.repository;

import com.campusplace.domain.entity.Application;
import com.campusplace.domain.enums.ApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApplicationRepository extends JpaRepository<Application, Long> {
    Optional<Application> findByOpportunity_IdAndStudent_Id(Long opportunityId, Long studentId);
    boolean existsByOpportunity_IdAndStudent_Id(Long opportunityId, Long studentId);
    boolean existsByResume_Id(Long resumeId);
    List<Application> findByStudent_IdOrderByAppliedAtDesc(Long studentId);
    List<Application> findByOpportunity_IdOrderByAppliedAtDesc(Long opportunityId);
    List<Application> findByOpportunity_Company_IdOrderByAppliedAtDesc(Long companyId);
    long countByStatus(ApplicationStatus status);
    long countByStatusIn(List<ApplicationStatus> statuses);
    long countByOpportunity_Id(Long opportunityId);
}
