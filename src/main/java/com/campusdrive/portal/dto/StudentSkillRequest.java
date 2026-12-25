package com.campusdrive.portal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class StudentSkillRequest {
    @NotBlank
    @Size(max = 100)
    private String skillName;

    @Size(max = 50)
    private String category;

    @Size(max = 30)
    private String proficiencyLevel;

    private Integer experienceMonths;
}
