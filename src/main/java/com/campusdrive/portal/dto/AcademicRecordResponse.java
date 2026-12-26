package com.campusdrive.portal.dto;

import com.campusdrive.portal.entity.AcademicRecord;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
public class AcademicRecordResponse {
    private final Long id;
    private final Long studentId;
    private final Integer semester;
    private final Integer academicYear;
    private final String qualification;
    private final String institution;
    private final BigDecimal cgpa;
    private final BigDecimal sgpa;
    private final BigDecimal percentage;
    private final Integer backlogs;
    private final Integer subjectsPassed;
    private final Integer subjectsTotal;
    private final String verificationStatus;
    private final Long verifiedByCollegeId;
    private final LocalDateTime verifiedAt;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    public AcademicRecordResponse(AcademicRecord record) {
        this.id = record.getId();
        this.studentId = record.getStudent() != null ? record.getStudent().getId() : null;
        this.semester = record.getSemester();
        this.academicYear = record.getAcademicYear();
        this.qualification = record.getQualification();
        this.institution = record.getInstitution();
        this.cgpa = record.getCgpa();
        this.sgpa = record.getSgpa();
        this.percentage = record.getPercentage();
        this.backlogs = record.getBacklogs();
        this.subjectsPassed = record.getSubjectsPassed();
        this.subjectsTotal = record.getSubjectsTotal();
        this.verificationStatus = record.getVerificationStatus();
        this.verifiedByCollegeId = record.getVerifiedByCollegeId();
        this.verifiedAt = record.getVerifiedAt();
        this.createdAt = record.getCreatedAt();
        this.updatedAt = record.getUpdatedAt();
    }
}
