package com.campusdrive.portal.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.Locale;

@Entity
@Table(name = "educational_qualifications", uniqueConstraints = @UniqueConstraint(
        name = "uq_educational_qualification_fingerprint",
        columnNames = {"student_id", "qualification_fingerprint"}))
@Getter
@Setter
@NoArgsConstructor
public class EducationalQualification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private QualificationType qualificationType;

    @Column(nullable = false, length = 200)
    private String degreeTitle;

    @Column(nullable = false, length = 255)
    private String institutionName;

    @Column(length = 255)
    private String boardOrUniversity;

    @Column(length = 150)
    private String fieldOfStudy;

    private Integer startYear;

    private Integer completionYear;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EducationStatus status;

    @Column(precision = 5, scale = 2)
    private BigDecimal percentage;

    @Column(precision = 5, scale = 2)
    private BigDecimal cgpa;

    @Column(precision = 5, scale = 2)
    private BigDecimal maxCgpa;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(length = 30)
    private String verificationStatus = "UNVERIFIED";

    private Long verifiedByCollegeId;

    private LocalDateTime verifiedAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @Column(nullable = false, length = 64)
    private String qualificationFingerprint;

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
        updatedAt = LocalDateTime.now();
        if (verificationStatus == null) {
            verificationStatus = "UNVERIFIED";
        }
        if (!"VERIFIED".equals(verificationStatus)) {
            verifiedByCollegeId = null;
            verifiedAt = null;
        }
        qualificationFingerprint = computeFingerprint();
    }

    public String computeFingerprint() {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            updateField(md, qualificationType != null ? qualificationType.name() : null);
            updateField(md, normalizeText(degreeTitle));
            updateField(md, normalizeText(institutionName));
            updateField(md, normalizeText(fieldOfStudy));
            updateField(md, startYear == null ? null : String.valueOf(startYear));
            updateField(md, completionYear == null ? null : String.valueOf(completionYear));
            byte[] digest = md.digest();
            StringBuilder sb = new StringBuilder(64);
            for (byte b : digest) {
                sb.append(String.format(Locale.ROOT, "%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }

    private static String normalizeText(String value) {
        if (value == null) return null;
        String collapsed = value.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
        return collapsed.isEmpty() ? null : collapsed;
    }

    private static void updateField(MessageDigest md, String value) {
        byte[] raw = value == null ? new byte[0] : value.getBytes(StandardCharsets.UTF_8);
        md.update(String.format(Locale.ROOT, "%08d", raw.length).getBytes(StandardCharsets.UTF_8));
        md.update(raw);
    }
}
