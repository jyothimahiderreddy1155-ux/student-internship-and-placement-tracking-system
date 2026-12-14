package com.campusplace.domain.entity;

import com.campusplace.domain.enums.ProficiencyLevel;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity
@Table(name = "student_skills")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentSkill {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Column(name = "skill_name", nullable = false, length = 100)
    private String skillName;

    @Enumerated(EnumType.STRING)
    @Column(name = "proficiency_level", nullable = false, length = 40)
    private ProficiencyLevel proficiencyLevel;

    @Column(name = "years_experience", precision = 4, scale = 1)
    @Builder.Default
    private BigDecimal yearsExperience = BigDecimal.ZERO;
}
