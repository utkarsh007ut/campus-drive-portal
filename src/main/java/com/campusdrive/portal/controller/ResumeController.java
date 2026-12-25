package com.campusdrive.portal.controller;

import com.campusdrive.portal.dto.ResumeResponse;
import com.campusdrive.portal.service.ResumeService;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

@RestController
@RequestMapping("/api/resumes")
public class ResumeController {

    private final ResumeService resumeService;

    public ResumeController(ResumeService resumeService) {
        this.resumeService = resumeService;
    }

    /**
     * List the authenticated student's own resumes.
     * GET /api/resumes/me
     */
    @GetMapping("/me")
    public List<ResumeResponse> listMyResumes(Authentication authentication) {
        Long studentId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        if (!"STUDENT".equals(role)) {
            throw new SecurityException("Access denied");
        }
        return resumeService.listResumesForStudent(studentId, studentId, role);
    }

    /**
     * List resumes for a specific student (college-only).
     * GET /api/resumes/student/{studentId}
     */
    @GetMapping("/student/{studentId}")
    public List<ResumeResponse> listStudentResumes(@PathVariable Long studentId, Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        if (!"COLLEGE".equals(role)) {
            throw new SecurityException("Access denied");
        }
        return resumeService.listResumesForStudent(studentId, requesterId, role);
    }

    /**
     * Get the active resume for a student (college or student).
     * GET /api/resumes/student/{studentId}/active
     */
    @GetMapping("/student/{studentId}/active")
    public ResumeResponse getActiveResume(@PathVariable Long studentId, Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        if (!"STUDENT".equals(role) && !"COLLEGE".equals(role)) {
            throw new SecurityException("Access denied");
        }
        return resumeService.getActiveResume(studentId, requesterId, role);
    }

    /**
     * Get resume metadata by ID (student or college).
     * GET /api/resumes/{resumeId}
     */
    @GetMapping("/{resumeId}")
    public ResumeResponse getResume(@PathVariable Long resumeId, Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        if (!"STUDENT".equals(role) && !"COLLEGE".equals(role)) {
            throw new SecurityException("Access denied");
        }
        return resumeService.getResume(resumeId, requesterId, role);
    }

    /**
     * Download a resume file.
     * - Students: own resumes.
     * - Colleges: their students' resumes.
     * - Companies: only through authorized relationships (student forwarded to company).
     * GET /api/resumes/{resumeId}/download
     */
    @GetMapping("/{resumeId}/download")
    public ResponseEntity<InputStreamResource> downloadResume(@PathVariable Long resumeId,
                                                              Authentication authentication) throws IOException {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        if (!"STUDENT".equals(role) && !"COLLEGE".equals(role) && !"COMPANY".equals(role)) {
            throw new SecurityException("Access denied");
        }

        // We need the resume to determine content type and filename. The service
        // enforces download authorization (including company relationship checks).
        var resume = resumeService.findResumeForDownload(resumeId, requesterId, role);
        InputStream stream = resumeService.downloadResume(resumeId, requesterId, role);

        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + resume.getOriginalFilename() + "\"");
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(resume.getContentType()))
                .headers(headers)
                .body(new InputStreamResource(stream));
    }

    /**
     * Upload a resume for the authenticated student.
     * POST /api/resumes
     */
    @PostMapping
    public ResumeResponse uploadResume(@RequestParam("file") MultipartFile file, Authentication authentication) throws IOException {
        Long studentId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        if (!"STUDENT".equals(role)) {
            throw new SecurityException("Access denied");
        }
        return resumeService.uploadResume(studentId, studentId, role, file);
    }

    /**
     * Set a resume as active for the authenticated student.
     * PUT /api/resumes/{resumeId}/active
     */
    @PutMapping("/{resumeId}/active")
    public ResumeResponse setActiveResume(@PathVariable Long resumeId, Authentication authentication) {
        Long studentId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        if (!"STUDENT".equals(role)) {
            throw new SecurityException("Access denied");
        }
        return resumeService.setActiveResume(resumeId, studentId, studentId, role);
    }

    /**
     * Delete a resume owned by the authenticated student.
     * DELETE /api/resumes/{resumeId}
     */
    @DeleteMapping("/{resumeId}")
    public void deleteResume(@PathVariable Long resumeId, Authentication authentication) {
        Long studentId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        if (!"STUDENT".equals(role)) {
            throw new SecurityException("Access denied");
        }
        resumeService.deleteResume(resumeId, studentId, studentId, role);
    }
}
