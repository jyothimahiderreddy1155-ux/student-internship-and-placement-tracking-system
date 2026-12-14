package com.campusplace.repository;

import com.campusplace.domain.entity.Student;
import com.campusplace.domain.enums.PlacementStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByUser_Id(Long userId);
    Optional<Student> findByRollNumberIgnoreCase(String rollNumber);
    boolean existsByRollNumberIgnoreCase(String rollNumber);
    List<Student> findByBatch_GraduationYear(Integer graduationYear);
    long countByPlacementStatus(PlacementStatus status);
}
