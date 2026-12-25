package com.campusdrive.portal.dto;

import com.campusdrive.portal.entity.StudentSkill;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class StudentSkillResponse {
    private final Long id;
    private final String skillName;
    private final String category;
    private final String proficiencyLevel;
    private final Integer experienceMonths;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    public StudentSkillResponse(StudentSkill skill) {
        this.id = skill.getId();
        this.skillName = skill.getSkillName();
        this.category = skill.getCategory();
        this.proficiencyLevel = skill.getProficiencyLevel();
        this.experienceMonths = skill.getExperienceMonths();
        this.createdAt = skill.getCreatedAt();
        this.updatedAt = skill.getUpdatedAt();
    }
}
