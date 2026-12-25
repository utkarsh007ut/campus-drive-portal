package com.campusdrive.portal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class CertificationRequest {
    @NotBlank
    @Size(max = 255)
    private String title;

    @NotBlank
    @Size(max = 255)
    private String issuingOrganization;

    private LocalDate issueDate;

    private LocalDate expirationDate;

    @Size(max = 255)
    private String credentialId;

    @Size(max = 1000)
    private String verificationUrl;

    @Size(max = 4000)
    private String description;
}
