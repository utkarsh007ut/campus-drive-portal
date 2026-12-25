package com.campusdrive.portal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class AchievementRequest {
    @NotBlank
    @Size(max = 255)
    private String title;

    @Size(max = 100)
    private String category;

    @Size(max = 255)
    private String organization;

    private LocalDate achievementDate;

    @Size(max = 4000)
    private String description;

    @Size(max = 1000)
    private String supportingUrl;
}
