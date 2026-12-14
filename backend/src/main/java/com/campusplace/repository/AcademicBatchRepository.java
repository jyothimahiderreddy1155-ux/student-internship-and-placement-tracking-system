package com.campusplace.repository;

import com.campusplace.domain.entity.AcademicBatch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AcademicBatchRepository extends JpaRepository<AcademicBatch, Long> {
    Optional<AcademicBatch> findByGraduationYear(Integer graduationYear);
    boolean existsByGraduationYear(Integer graduationYear);
}
