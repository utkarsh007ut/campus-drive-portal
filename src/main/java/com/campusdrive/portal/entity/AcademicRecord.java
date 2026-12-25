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

    @Column(nullable = false)
    private Integer backlogs = 0;

    private Integer subjectsPassed;

    private Integer subjectsTotal;

    @Column(length = 30)
    private String verificationStatus = "UNVERIFIED";

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
        if (backlogs == null) backlogs = 0;
        if (verificationStatus == null) verificationStatus = "UNVERIFIED";
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
