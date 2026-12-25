package com.campusdrive.portal.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "jobs")
@Getter
@Setter
@NoArgsConstructor
public class Job {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "campus_drive_id", nullable = false, unique = true)
    private CampusDrive campusDrive;

    @Column(nullable = false)
    private String title;

    @Column(length = 4000)
    private String description;

    @Column(columnDefinition = "TEXT")
    private String responsibilities;

    @Column(length = 4000)
    private String requirements;

    @Column(columnDefinition = "TEXT")
    private String requiredQualifications;

    @Column(columnDefinition = "TEXT")
    private String requiredSkills;

    @Column(columnDefinition = "TEXT")
    private String preferredSkills;

    private String location;

    @Enumerated(EnumType.STRING)
    private WorkMode workMode;

    @Enumerated(EnumType.STRING)
    private EmploymentType employmentType;

    private Long minSalary;
    private Long maxSalary;

    @Column(length = 10)
    private String salaryCurrency;

    @Enumerated(EnumType.STRING)
    private CompensationPeriod compensationPeriod;

    private Long stipendAmount;

    private Integer numberOfVacancies;

    private LocalDateTime applicationDeadline;

    @Column(columnDefinition = "TEXT")
    private String benefits;

    @Column(columnDefinition = "TEXT")
    private String selectionProcess;

    private Double minCgpa;

    @Column(length = 500)
    private String eligibleBranches;

    private Integer eligibleGraduationYearMin;
    private Integer eligibleGraduationYearMax;

    private Integer maxActiveBacklogs;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JobStatus status = JobStatus.PUBLISHED;

    private LocalDateTime publishedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime closedAt;

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
        if (status == null) status = JobStatus.PUBLISHED;
        if (status == JobStatus.PUBLISHED && publishedAt == null) publishedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}