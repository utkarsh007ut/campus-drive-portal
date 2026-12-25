package com.campusdrive.portal.service;

import com.campusdrive.portal.dto.ResumeResponse;
import com.campusdrive.portal.entity.Application;
import com.campusdrive.portal.entity.ApplicationStatus;
import com.campusdrive.portal.entity.Resume;
import com.campusdrive.portal.entity.Student;
import com.campusdrive.portal.repository.ApplicationRepository;
import com.campusdrive.portal.repository.ResumeRepository;
import com.campusdrive.portal.repository.StudentRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Optional;

import static com.campusdrive.portal.service.ResumeValidation.validatePdfFile;

@Service
@Transactional(readOnly = true)
public class ResumeService {

    private static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024; // 5 MB

    private final ResumeRepository resumeRepository;
    private final StudentRepository studentRepository;
    private final ApplicationRepository applicationRepository;
    private final AuthorizationService authorizationService;
    private final ResumeStorage resumeStorage;

    public ResumeService(ResumeRepository resumeRepository,
                         StudentRepository studentRepository,
                         ApplicationRepository applicationRepository,
                         AuthorizationService authorizationService,
                         ResumeStorage resumeStorage) {
        this.resumeRepository = resumeRepository;
        this.studentRepository = studentRepository;
        this.applicationRepository = applicationRepository;
        this.authorizationService = authorizationService;
        this.resumeStorage = resumeStorage;
    }

    public List<ResumeResponse> listResumesForStudent(Long studentId, Long requesterId, String role) {
        Student student = authorizationService.requireStudent(studentId);
        requireResumeAccess(student, requesterId, role);
        return resumeRepository.findByStudentIdAndDeletedFalseOrderByUploadTimestampDesc(studentId).stream()
                .map(ResumeResponse::new)
                .toList();
    }

    public ResumeResponse getResume(Long resumeId, Long requesterId, String role) {
        Resume resume = resumeRepository.findByIdAndDeletedFalse(resumeId)
                .orElseThrow(() -> new IllegalArgumentException("Resume not found"));
        Student student = authorizationService.requireStudent(resume.getStudent().getId());
        requireResumeAccess(student, requesterId, role);
        return new ResumeResponse(resume);
    }

    public InputStream downloadResume(Long resumeId, Long requesterId, String role) throws IOException {
        Resume resume = resumeRepository.findByIdAndDeletedFalse(resumeId)
                .orElseThrow(() -> new IllegalArgumentException("Resume not found"));
        Student student = authorizationService.requireStudent(resume.getStudent().getId());
        requireResumeDownloadAccess(student, requesterId, role);
        return resumeStorage.retrieve(resume.getStorageFilename());
    }

    @Transactional
    public ResumeResponse uploadResume(Long studentId, Long requesterId, String role, MultipartFile file) throws IOException {
        Student student = authorizationService.requireStudent(studentId);
        requireStudentOwns(student, requesterId, role); // only the student can upload

        validatePdfFile(file, MAX_FILE_SIZE_BYTES);

        String storageFilename;
        try {
            storageFilename = resumeStorage.store(file.getInputStream(), file.getOriginalFilename(), file.getSize());
        } catch (IOException e) {
            throw new IOException("Failed to store resume file: " + e.getMessage(), e);
        }

        Resume resume = new Resume();
        resume.setStudent(student);
        resume.setOriginalFilename(sanitizeFilename(file.getOriginalFilename()));
        resume.setStorageFilename(storageFilename);
        resume.setContentType(file.getContentType() != null ? file.getContentType() : "application/pdf");
        resume.setFileSizeBytes(file.getSize());
        resume.setIsActive(false);
        resume.setDeleted(false);

        try {
            return new ResumeResponse(resumeRepository.save(resume));
        } catch (Exception e) {
            // DB save failed: clean up the orphaned file
            try {
                resumeStorage.delete(storageFilename);
            } catch (IOException ex) {
                // log and continue; the file is orphaned but the DB transaction rolled back
            }
            throw e;
        }
    }

    @Transactional
    public ResumeResponse setActiveResume(Long resumeId, Long studentId, Long requesterId, String role) {
        Student student = authorizationService.requireStudent(studentId);
        requireStudentOwns(student, requesterId, role); // only the student can activate

        Resume resume = resumeRepository.findByIdAndDeletedFalse(resumeId)
                .orElseThrow(() -> new IllegalArgumentException("Resume not found"));
        if (!resume.getStudent().getId().equals(studentId)) {
            throw new IllegalArgumentException("Resume does not belong to this student");
        }

        // Deactivate all other resumes for this student, then activate the target.
        // Done within a single transaction so at most one resume is active per student.
        resumeRepository.deactivateAllForStudent(studentId);
        resume.setIsActive(true);
        return new ResumeResponse(resumeRepository.save(resume));
    }

    @Transactional
    public void deleteResume(Long resumeId, Long studentId, Long requesterId, String role) {
        Student student = authorizationService.requireStudent(studentId);
        requireStudentOwns(student, requesterId, role); // only the student can delete

        Resume resume = resumeRepository.findByIdAndDeletedFalse(resumeId)
                .orElseThrow(() -> new IllegalArgumentException("Resume not found"));
        if (!resume.getStudent().getId().equals(studentId)) {
            throw new IllegalArgumentException("Resume does not belong to this student");
        }

        // Protect resumes referenced by existing applications: if the student has any
        // applications, the resume cannot be deleted (it may have been used in those).
        boolean hasApplications = applicationRepository.existsByStudentId(studentId);
        if (hasApplications) {
            throw new IllegalStateException("Cannot delete a resume referenced by existing applications");
        }

        // Soft-delete: mark deleted, keep the file until a retention policy is approved.
        resume.setDeleted(true);
        resume.setIsActive(false);
        resumeRepository.save(resume);
    }

    public ResumeResponse getActiveResume(Long studentId, Long requesterId, String role) {
        Student student = authorizationService.requireStudent(studentId);
        requireResumeAccess(student, requesterId, role);
        return resumeRepository.findActiveByStudentId(studentId)
                .map(ResumeResponse::new)
                .orElseThrow(() -> new IllegalArgumentException("No active resume found for this student"));
    }

    /* ---------- authorization ---------- */

    /**
     * View access to a student's resume list/metadata.
     * - STUDENT: own resumes only.
     * - COLLEGE: resumes of their own students.
     * - COMPANY: not allowed to list resumes directly.
     */
    private void requireResumeAccess(Student student, Long requesterId, String role) {
        switch (role) {
            case "STUDENT" -> {
                if (!student.getId().equals(requesterId)) {
                    throw new AccessDeniedException("Access denied");
                }
            }
            case "COLLEGE" -> {
                if (student.getCollege() == null || !student.getCollege().getId().equals(requesterId)) {
                    throw new AccessDeniedException("Access denied");
                }
            }
            default -> throw new AccessDeniedException("Access denied");
        }
    }

    /**
     * Download access to a resume file.
     * - STUDENT: own resumes.
     * - COLLEGE: resumes of their own students.
     * - COMPANY: only through an authorized relationship - the student must have an
     *   application to a job owned by the company that has been forwarded to the company
     *   (FORWARDED_TO_COMPANY or beyond). Candidates who have not reached this stage are
     *   not visible to the company.
     */
    private void requireResumeDownloadAccess(Student student, Long requesterId, String role) {
        switch (role) {
            case "STUDENT" -> {
                if (!student.getId().equals(requesterId)) {
                    throw new AccessDeniedException("Access denied");
                }
            }
            case "COLLEGE" -> {
                if (student.getCollege() == null || !student.getCollege().getId().equals(requesterId)) {
                    throw new AccessDeniedException("Access denied");
                }
            }
            case "COMPANY" -> {
                boolean authorized = applicationRepository.existsByStudentIdAndJob_CampusDrive_CompanyIdAndStatusIn(
        student.getId(), requesterId,
        List.of(ApplicationStatus.FORWARDED_TO_COMPANY, ApplicationStatus.SELECTED));
                if (!authorized) {
                    throw new AccessDeniedException("Access denied: candidate has not reached the company-visible stage");
                }
            }
            default -> throw new AccessDeniedException("Access denied");
        }
    }

    private void requireStudentOwns(Student student, Long requesterId, String role) {
        if (!"STUDENT".equals(role) || !student.getId().equals(requesterId)) {
            throw new AccessDeniedException("Access denied");
        }
    }

    private String sanitizeFilename(String originalFilename) {
        if (originalFilename == null) return "resume.pdf";
        String name = originalFilename.replaceAll("[^a-zA-Z0-9._-]", "_");
        return name.isEmpty() ? "resume.pdf" : name;
    }

    /* package-private for testing */ Optional<Resume> findResume(Long id) {
        return resumeRepository.findById(id);
    }

    /**
     * Fetch a resume entity after enforcing download authorization. Used by the
     * controller to obtain content type and original filename for the download
     * response headers.
     */
    public Resume findResumeForDownload(Long resumeId, Long requesterId, String role) {
        Resume resume = resumeRepository.findByIdAndDeletedFalse(resumeId)
                .orElseThrow(() -> new IllegalArgumentException("Resume not found"));
        Student student = authorizationService.requireStudent(resume.getStudent().getId());
        requireResumeDownloadAccess(student, requesterId, role);
        return resume;
    }
}
