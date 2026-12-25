package com.campusdrive.portal.controller;

import com.campusdrive.portal.dto.ApplicationResponse;
import com.campusdrive.portal.dto.PageResponse;
import com.campusdrive.portal.dto.RejectApplicationRequest;
import com.campusdrive.portal.entity.ApplicationStatus;
import com.campusdrive.portal.service.ApplicationService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {
    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;

    }

    @PostMapping("/job/{jobId}")
    @PreAuthorize("hasRole('STUDENT')")
    public ApplicationResponse apply(@PathVariable Long jobId, Authentication authentication) {
        Long studentId = (Long) authentication.getPrincipal();
        return applicationService.apply(jobId, studentId);
    }

    @PostMapping("/{id}/shortlist")
    @PreAuthorize("hasRole('COLLEGE')")
    public ApplicationResponse shortlist(@PathVariable Long id, Authentication authentication) {
        Long collegeId = (Long) authentication.getPrincipal();
        return applicationService.shortlist(id, collegeId);
    }

    @PostMapping("/{id}/reject-by-college")
    @PreAuthorize("hasRole('COLLEGE')")
    public ApplicationResponse rejectByCollege(@PathVariable Long id, @Valid @RequestBody RejectApplicationRequest req,
                                               Authentication authentication) {
        Long collegeId = (Long) authentication.getPrincipal();
        return applicationService.rejectByCollege(id, collegeId, req);
    }

    @PostMapping("/{id}/company-decision")
    @PreAuthorize("hasRole('COMPANY')")
    public ApplicationResponse companyDecision(@PathVariable Long id, @RequestParam boolean select,
                                               Authentication authentication) {
        Long companyId = (Long) authentication.getPrincipal();
        return applicationService.companyDecision(id, companyId, select);
    }

    @GetMapping("/job/{jobId}")
    @PreAuthorize("hasRole('COLLEGE') or hasRole('COMPANY')")
    public List<ApplicationResponse> forJob(@PathVariable Long jobId, Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst()
                .map(a -> a.getAuthority().replace("ROLE_", ""))
                .orElse("");
        return applicationService.getApplicationsForJob(jobId, userId, role);
    }

    @GetMapping("/student")
    @PreAuthorize("hasRole('STUDENT')")
    public List<ApplicationResponse> forStudent(Authentication authentication) {
        Long studentId = (Long) authentication.getPrincipal();
        return applicationService.getApplicationsForStudent(studentId);
    }

    @GetMapping("/job/{jobId}/search")
    @PreAuthorize("hasRole('COLLEGE') or hasRole('COMPANY')")
    public PageResponse<ApplicationResponse> searchForJob(@PathVariable Long jobId,
                                                          @RequestParam(required = false) ApplicationStatus status,
                                                          @RequestParam(required = false) String studentName,
                                                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fromDate,
                                                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime toDate,
                                                          @RequestParam(defaultValue = "0") int page,
                                                          @RequestParam(defaultValue = "10") int size,
                                                          @RequestParam(required = false) String sortBy,
                                                          @RequestParam(required = false, defaultValue = "desc") String sortDir,
                                                          Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst()
                .map(a -> a.getAuthority().replace("ROLE_", ""))
                .orElse("");
        return applicationService.searchApplicationsForJob(jobId, userId, role, status, studentName, fromDate, toDate, page, size, sortBy, sortDir);
    }

    @GetMapping("/student/search")
    @PreAuthorize("hasRole('STUDENT')")
    public PageResponse<ApplicationResponse> searchMyApplications(@RequestParam(required = false) ApplicationStatus status,
                                                                 @RequestParam(required = false) String company,
                                                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fromDate,
                                                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime toDate,
                                                                 @RequestParam(defaultValue = "0") int page,
                                                                 @RequestParam(defaultValue = "10") int size,
                                                                 @RequestParam(required = false) String sortBy,
                                                                 @RequestParam(required = false, defaultValue = "desc") String sortDir,
                                                                 Authentication authentication) {
        Long studentId = (Long) authentication.getPrincipal();
        return applicationService.searchApplicationsForStudent(studentId, status, company, fromDate, toDate, page, size, sortBy, sortDir);
    }
}
