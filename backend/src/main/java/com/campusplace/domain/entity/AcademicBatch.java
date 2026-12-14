package com.campusplace.domain.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "academic_batches")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AcademicBatch {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "graduation_year", nullable = false, unique = true)
    private Integer graduationYear;

    @Column(nullable = false, length = 50)
    private String label;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;
}
