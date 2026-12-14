package com.campusplace.repository;

import com.campusplace.domain.entity.Certification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CertificationRepository extends JpaRepository<Certification, Long> {
    List<Certification> findByStudent_Id(Long studentId);
}
