package com.campusdrive.portal.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AcademicVerificationRequest {
    @NotBlank
    private String status;
}
