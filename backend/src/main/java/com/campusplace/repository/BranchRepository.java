package com.campusplace.repository;

import com.campusplace.domain.entity.Branch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BranchRepository extends JpaRepository<Branch, Long> {
    Optional<Branch> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
}
