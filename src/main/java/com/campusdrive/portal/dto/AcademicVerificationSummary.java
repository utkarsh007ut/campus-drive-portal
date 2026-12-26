package com.campusdrive.portal.dto;

import lombok.Getter;

@Getter
public class AcademicVerificationSummary {
    private final String profileStatus;
    private final long verifiedAcademicRecords;
    private final long unverifiedAcademicRecords;
    private final long rejectedAcademicRecords;
    private final long verifiedEducationalQualifications;
    private final long unverifiedEducationalQualifications;
    private final long rejectedEducationalQualifications;

    public AcademicVerificationSummary(String profileStatus,
                                       long verifiedAcademicRecords, long unverifiedAcademicRecords, long rejectedAcademicRecords,
                                       long verifiedEducationalQualifications, long unverifiedEducationalQualifications, long rejectedEducationalQualifications) {
        this.profileStatus = profileStatus;
        this.verifiedAcademicRecords = verifiedAcademicRecords;
        this.unverifiedAcademicRecords = unverifiedAcademicRecords;
        this.rejectedAcademicRecords = rejectedAcademicRecords;
        this.verifiedEducationalQualifications = verifiedEducationalQualifications;
        this.unverifiedEducationalQualifications = unverifiedEducationalQualifications;
        this.rejectedEducationalQualifications = rejectedEducationalQualifications;
    }
}
