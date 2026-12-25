package com.campusdrive.portal.dto;

import com.campusdrive.portal.entity.Certification;
import lombok.Getter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
public class CertificationResponse {
    private final Long id;
    private final String title;
    private final String issuingOrganization;
    private final LocalDate issueDate;
    private final LocalDate expirationDate;
    private final String credentialId;
    private final String verificationUrl;
    private final String description;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    public CertificationResponse(Certification cert) {
        this.id = cert.getId();
        this.title = cert.getTitle();
        this.issuingOrganization = cert.getIssuingOrganization();
        this.issueDate = cert.getIssueDate();
        this.expirationDate = cert.getExpirationDate();
        this.credentialId = cert.getCredentialId();
        this.verificationUrl = cert.getVerificationUrl();
        this.description = cert.getDescription();
        this.createdAt = cert.getCreatedAt();
        this.updatedAt = cert.getUpdatedAt();
    }
}
