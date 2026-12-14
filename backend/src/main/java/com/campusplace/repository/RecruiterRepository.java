package com.campusplace.repository;

import com.campusplace.domain.entity.Recruiter;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RecruiterRepository extends JpaRepository<Recruiter, Long> {
    Optional<Recruiter> findByUser_Id(Long userId);
    List<Recruiter> findByCompany_Id(Long companyId);
}
