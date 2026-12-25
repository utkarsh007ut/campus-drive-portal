package com.campusdrive.portal.dto;

import com.campusdrive.portal.entity.Achievement;
import lombok.Getter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
public class AchievementResponse {
    private final Long id;
    private final String title;
    private final String category;
    private final String organization;
    private final LocalDate achievementDate;
    private final String description;
    private final String supportingUrl;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    public AchievementResponse(Achievement achievement) {
        this.id = achievement.getId();
        this.title = achievement.getTitle();
        this.category = achievement.getCategory();
        this.organization = achievement.getOrganization();
        this.achievementDate = achievement.getAchievementDate();
        this.description = achievement.getDescription();
        this.supportingUrl = achievement.getSupportingUrl();
        this.createdAt = achievement.getCreatedAt();
        this.updatedAt = achievement.getUpdatedAt();
    }
}
