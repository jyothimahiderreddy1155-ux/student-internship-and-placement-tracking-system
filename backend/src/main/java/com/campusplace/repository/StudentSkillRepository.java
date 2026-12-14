package com.campusplace.repository;

import com.campusplace.domain.entity.StudentSkill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentSkillRepository extends JpaRepository<StudentSkill, Long> {
    List<StudentSkill> findByStudent_Id(Long studentId);
    Optional<StudentSkill> findByStudent_IdAndSkillNameIgnoreCase(Long studentId, String skillName);
}
