package com.campusdrive.portal.dto;

import com.campusdrive.portal.entity.Project;
import lombok.Getter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
public class ProjectResponse {
    private final Long id;
    private final String title;
    private final String description;
    private final String technologiesUsed;
    private final String projectType;
    private final String contribution;
    private final LocalDate startDate;
    private final LocalDate completionDate;
    private final String githubUrl;
    private final String liveDemoUrl;
    private final String status;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    public ProjectResponse(Project project) {
        this.id = project.getId();
        this.title = project.getTitle();
        this.description = project.getDescription();
        this.technologiesUsed = project.getTechnologiesUsed();
        this.projectType = project.getProjectType();
        this.contribution = project.getContribution();
        this.startDate = project.getStartDate();
        this.completionDate = project.getCompletionDate();
        this.githubUrl = project.getGithubUrl();
        this.liveDemoUrl = project.getLiveDemoUrl();
        this.status = project.getStatus();
        this.createdAt = project.getCreatedAt();
        this.updatedAt = project.getUpdatedAt();
    }
}
