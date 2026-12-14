package com.campusplace.repository;

import com.campusplace.domain.entity.StudentAcademics;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StudentAcademicsRepository extends JpaRepository<StudentAcademics, Long> {
    Optional<StudentAcademics> findByStudent_Id(Long studentId);
}
