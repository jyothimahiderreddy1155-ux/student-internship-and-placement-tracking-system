package com.campusplace.repository;

import com.campusplace.domain.entity.Company;
import com.campusplace.domain.enums.CompanyVerificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CompanyRepository extends JpaRepository<Company, Long> {
    Optional<Company> findByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCase(String name);
    List<Company> findByVerificationStatus(CompanyVerificationStatus status);
}
