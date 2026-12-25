package com.campusdrive.portal.service;

import com.campusdrive.portal.entity.Application;
import com.campusdrive.portal.entity.CampusDrive;
import com.campusdrive.portal.entity.Job;
import com.campusdrive.portal.entity.Student;
import com.campusdrive.portal.repository.ApplicationRepository;
import com.campusdrive.portal.repository.CampusDriveRepository;
import com.campusdrive.portal.repository.JobRepository;
import com.campusdrive.portal.repository.StudentRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.NoSuchElementException;

@Service
public class AuthorizationService {

    private final JobRepository jobRepository;
    private final StudentRepository studentRepository;
    private final ApplicationRepository applicationRepository;
    private final CampusDriveRepository campusDriveRepository;

    public AuthorizationService(JobRepository jobRepository,
                                StudentRepository studentRepository,
                                ApplicationRepository applicationRepository,
                                CampusDriveRepository campusDriveRepository) {
        this.jobRepository = jobRepository;
        this.studentRepository = studentRepository;
        this.applicationRepository = applicationRepository;
        this.campusDriveRepository = campusDriveRepository;
    }

    public Student requireStudent(Long studentId) {
        return studentRepository.findById(studentId)
                .orElseThrow(() -> new NoSuchElementException("Student not found"));
    }

    public Job requireJob(Long jobId) {
        return jobRepository.findById(jobId)
                .orElseThrow(() -> new NoSuchElementException("Job not found"));
    }

    public Application requireApplication(Long applicationId) {
        return applicationRepository.findById(applicationId)
                .orElseThrow(() -> new NoSuchElementException("Application not found"));
    }

    public CampusDrive requireDrive(Long driveId) {
        return campusDriveRepository.findById(driveId)
                .orElseThrow(() -> new NoSuchElementException("Drive not found"));
    }

    public void requireJobOwnedByCollege(Job job, Long collegeId) {
        if (!job.getCampusDrive().getCollege().getId().equals(collegeId)) {
            throw new AccessDeniedException("Access denied");
        }
    }

    public void requireJobOwnedByCompany(Job job, Long companyId) {
        if (!job.getCampusDrive().getCompany().getId().equals(companyId)) {
            throw new AccessDeniedException("Access denied");
        }
    }

    public void requireDriveOwnedByCollege(CampusDrive drive, Long collegeId) {
        if (!drive.getCollege().getId().equals(collegeId)) {
            throw new AccessDeniedException("Access denied");
        }
    }

    public void requireApplicationOwnedByCollege(Application application, Long collegeId) {
        if (!application.getStudent().getCollege().getId().equals(collegeId)) {
            throw new AccessDeniedException("Access denied");
        }
    }

    public void requireApplicationOwnedByCompany(Application application, Long companyId) {
        if (!application.getJob().getCampusDrive().getCompany().getId().equals(companyId)) {
            throw new AccessDeniedException("Access denied");
        }
    }

    public void requireStudentOwnsApplication(Application application, Long studentId) {
        if (!application.getStudent().getId().equals(studentId)) {
            throw new AccessDeniedException("Access denied");
        }
    }

    public void requireStudentCanApplyToJob(Student student, Job job) {
        Long studentCollegeId = student.getCollege().getId();
        Long jobCollegeId = job.getCampusDrive().getCollege().getId();
        if (!studentCollegeId.equals(jobCollegeId)) {
            throw new AccessDeniedException("Access denied");
        }
    }
}
