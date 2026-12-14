package com.campusplace.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "eligibility_rules")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EligibilityRule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "opportunity_id", nullable = false, unique = true)
    private Opportunity opportunity;

    @Column(name = "min_cgpa", precision = 4, scale = 2)
    private BigDecimal minCgpa;

    @Column(name = "max_active_backlogs")
    private Integer maxActiveBacklogs;

    @Column(name = "max_total_backlogs")
    private Integer maxTotalBacklogs;

    @Column(name = "min_tenth_percentage", precision = 5, scale = 2)
    private BigDecimal minTenthPercentage;

    @Column(name = "min_twelfth_or_diploma_percentage", precision = 5, scale = 2)
    private BigDecimal minTwelfthOrDiplomaPercentage;

    @Column(name = "allowed_branches_json", columnDefinition = "TEXT")
    private String allowedBranchesJson;

    @Column(name = "allowed_graduation_years_json", columnDefinition = "TEXT")
    private String allowedGraduationYearsJson;

    @Column(name = "required_skills_json", columnDefinition = "TEXT")
    private String requiredSkillsJson;

    @Column(name = "required_certifications_json", columnDefinition = "TEXT")
    private String requiredCertificationsJson;

    @Column(name = "custom_conditions_json", columnDefinition = "TEXT")
    private String customConditionsJson;

    @Column(name = "allow_officer_override", nullable = false)
    @Builder.Default
    private Boolean allowOfficerOverride = true;

    @Column(name = "rule_version", nullable = false)
    @Builder.Default
    private Integer ruleVersion = 1;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    void touch() {
        updatedAt = LocalDateTime.now();
        if (allowOfficerOverride == null) allowOfficerOverride = true;
        if (ruleVersion == null) ruleVersion = 1;
    }
}
