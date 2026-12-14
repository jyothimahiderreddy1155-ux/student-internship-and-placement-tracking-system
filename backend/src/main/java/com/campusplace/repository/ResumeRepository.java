package com.campusplace.repository;

import com.campusplace.domain.entity.Resume;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResumeRepository extends JpaRepository<Resume, Long> {
    List<Resume> findByStudent_IdOrderByIsPrimaryDescUploadedAtDesc(Long studentId);
    Optional<Resume> findByStudent_IdAndIsPrimaryTrue(Long studentId);
    long countByStudent_Id(Long studentId);
}
