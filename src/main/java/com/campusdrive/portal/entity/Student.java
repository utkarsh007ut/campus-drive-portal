package com.campusdrive.portal.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.Locale;

@Entity
@Table(name = "students", uniqueConstraints = @UniqueConstraint(name = "uq_students_college_enrollment", columnNames = {"college_id", "enrollment_number"}))
@Getter
@Setter
@NoArgsConstructor
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    private Double cgpa;

    @Column(length = 1000)
    private String skills; // simple comma-separated list for now, e.g. "Java, SQL, React"

    @Column(length = 100)
    private String branch;

    private Integer graduationYear;

    private Integer activeBacklogs;

    private Integer historicalBacklogs;

    @Column(length = 1000)
    private String qualifications;

    // Professional profile fields (student-editable)
    @Column(length = 255)
    private String headline;

    @Column(columnDefinition = "TEXT")
    private String careerObjective;

    @Column(length = 255)
    private String contactEmail;

    @Column(length = 500)
    private String linkedinProfile;

    @Column(length = 500)
    private String githubProfile;

    @Column(length = 500)
    private String portfolioUrl;

    @Column(length = 500)
    private String preferredJobRoles;

    @Column(length = 500)
    private String preferredLocations;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private WorkMode preferredWorkMode;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private EmploymentType preferredEmploymentType;

    private LocalDateTime placementAvailabilityStart;

    @Column(length = 100)
    private String preferredWorkSchedule;

    // Academic fields (college-controlled / verified)
    @Column(length = 100)
    private String enrollmentNumber;

    @Column(length = 100)
    private String specialization;

    private Integer currentSemester;

    @Column(length = 30)
    private String academicVerificationStatus = "UNVERIFIED";

    private Long academicVerifiedByCollegeId;

    private LocalDateTime academicVerifiedAt;

    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "college_id", nullable = false)
    private College college;

    @PrePersist
    void onCreate() {
        applyLifecycleRules();
    }

    @PreUpdate
    void onUpdate() {
        applyLifecycleRules();
    }

    private void applyLifecycleRules() {
        updatedAt = LocalDateTime.now();
        if (academicVerificationStatus == null) {
            academicVerificationStatus = "UNVERIFIED";
        }
        if (enrollmentNumber != null) {
            String normalized = enrollmentNumber.trim().toUpperCase(Locale.ROOT);
            enrollmentNumber = normalized.isEmpty() ? null : normalized;
        }
        if (!"VERIFIED".equals(academicVerificationStatus)) {
            academicVerifiedByCollegeId = null;
            academicVerifiedAt = null;
        }
    }
}
