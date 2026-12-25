package com.campusdrive.portal.service;

import com.campusdrive.portal.entity.CampusDrive;
import com.campusdrive.portal.entity.DriveStatus;
import com.campusdrive.portal.entity.Job;
import com.campusdrive.portal.entity.JobStatus;
import com.campusdrive.portal.repository.CampusDriveRepository;
import com.campusdrive.portal.repository.JobRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class DriveExpiryScheduler {

    private final CampusDriveRepository driveRepository;
    private final JobRepository jobRepository;

    public DriveExpiryScheduler(CampusDriveRepository driveRepository, JobRepository jobRepository) {
        this.driveRepository = driveRepository;
        this.jobRepository = jobRepository;
    }

    @Scheduled(fixedRate = 60 * 60 * 1000)
    @Transactional
    public void expireOverdueDrives() {
        List<CampusDrive> overdue = driveRepository
                .findByStatusAndExpiresAtBefore(DriveStatus.REQUESTED, LocalDateTime.now());

        for (CampusDrive drive : overdue) {
            drive.setStatus(DriveStatus.EXPIRED);
            drive.setRespondedAt(LocalDateTime.now());
        }

        if (!overdue.isEmpty()) {
            driveRepository.saveAll(overdue);
            System.out.println("Expired " + overdue.size() + " overdue drive request(s).");
        }
    }

    @Scheduled(fixedRate = 60 * 60 * 1000)
    @Transactional
    public void closeExpiredJobs() {
        LocalDateTime now = LocalDateTime.now();
        List<Job> expired = jobRepository.findByStatusAndApplicationDeadlineBefore(JobStatus.PUBLISHED, now);
        if (expired.isEmpty()) return;
        for (Job job : expired) {
            // idempotent: only published jobs past deadline
            if (job.getStatus() == JobStatus.PUBLISHED && job.getApplicationDeadline() != null && job.getApplicationDeadline().isBefore(now)) {
                job.setStatus(JobStatus.CLOSED);
                job.setClosedAt(now);
            }
        }
        jobRepository.saveAll(expired);
        System.out.println("Closed " + expired.size() + " expired job(s).");
    }
}