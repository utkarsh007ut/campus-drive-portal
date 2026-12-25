package com.campusdrive.portal.dto;

import com.campusdrive.portal.entity.Resume;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class ResumeResponse {
    private final Long id;
    private final String originalFilename;
    private final String contentType;
    private final Long fileSizeBytes;
    private final LocalDateTime uploadTimestamp;
    private final Boolean isActive;
    private final Boolean deleted;

    public ResumeResponse(Resume resume) {
        this.id = resume.getId();
        this.originalFilename = resume.getOriginalFilename();
        this.contentType = resume.getContentType();
        this.fileSizeBytes = resume.getFileSizeBytes();
        this.uploadTimestamp = resume.getUploadTimestamp();
        this.isActive = resume.getIsActive();
        this.deleted = resume.getDeleted();
    }
}
