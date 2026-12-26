package com.campusdrive.portal.dto;

import com.campusdrive.portal.entity.EducationalQualification;
import com.campusdrive.portal.entity.EducationStatus;
import com.campusdrive.portal.entity.QualificationType;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
public class EducationalQualificationResponse {
    private final Long id;
    private final Long studentId;
    private final QualificationType qualificationType;
    private final String degreeTitle;
    private final String institutionName;
    private final String boardOrUniversity;
    private final String fieldOfStudy;
    private final Integer startYear;
    private final Integer completionYear;
    private final EducationStatus status;
    private final BigDecimal percentage;
    private final BigDecimal cgpa;
    private final BigDecimal maxCgpa;
    private final String description;
    private final String verificationStatus;
    private final Long verifiedByCollegeId;
    private final LocalDateTime verifiedAt;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    public EducationalQualificationResponse(EducationalQualification qualification) {
        this.id = qualification.getId();
        this.studentId = qualification.getStudent() != null ? qualification.getStudent().getId() : null;
        this.qualificationType = qualification.getQualificationType();
        this.degreeTitle = qualification.getDegreeTitle();
        this.institutionName = qualification.getInstitutionName();
        this.boardOrUniversity = qualification.getBoardOrUniversity();
        this.fieldOfStudy = qualification.getFieldOfStudy();
        this.startYear = qualification.getStartYear();
        this.completionYear = qualification.getCompletionYear();
        this.status = qualification.getStatus();
        this.percentage = qualification.getPercentage();
        this.cgpa = qualification.getCgpa();
        this.maxCgpa = qualification.getMaxCgpa();
        this.description = qualification.getDescription();
        this.verificationStatus = qualification.getVerificationStatus();
        this.verifiedByCollegeId = qualification.getVerifiedByCollegeId();
        this.verifiedAt = qualification.getVerifiedAt();
        this.createdAt = qualification.getCreatedAt();
        this.updatedAt = qualification.getUpdatedAt();
    }
}
