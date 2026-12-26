package com.campusdrive.portal.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "academic_records", uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "semester"}))
@Getter
@Setter
@NoArgsConstructor
public class AcademicRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Column(nullable = false)
    private Integer semester;

    private Integer academicYear;

    @Column(length = 100)
    private String qualification;

    @Column(length = 255)
    private String institution;

    @Column(precision = 4, scale = 2)
    private BigDecimal cgpa;

    @Column(precision = 4, scale = 2)
    private BigDecimal sgpa;

    @Column(precision = 5, scale = 2)
    private BigDecimal percentage;

    private Integer backlogs;

    private Integer subjectsPassed;

    private Integer subjectsTotal;

    @Column(length = 30)
    private String verificationStatus = "UNVERIFIED";

    private Long verifiedByCollegeId;

    private LocalDateTime verifiedAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        applyLifecycleRules();
    }

    @PreUpdate
    void onUpdate() {
        applyLifecycleRules();
    }

    private void applyLifecycleRules() {
        LocalDateTime now = LocalDateTime.now();
        updatedAt = now;
        if (verificationStatus == null) {
            verificationStatus = "UNVERIFIED";
        }
        if (!"VERIFIED".equals(verificationStatus)) {
            verifiedByCollegeId = null;
            verifiedAt = null;
        }
    }
}
