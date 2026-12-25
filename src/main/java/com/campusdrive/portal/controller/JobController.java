package com.campusdrive.portal.controller;

import com.campusdrive.portal.dto.*;
import com.campusdrive.portal.entity.EmploymentType;
import com.campusdrive.portal.entity.JobStatus;
import com.campusdrive.portal.entity.WorkMode;
import com.campusdrive.portal.service.JobService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    @PostMapping("/drive/{driveId}")
    @PreAuthorize("hasRole('COLLEGE')")
    public JobResponse publish(@PathVariable Long driveId, @Valid @RequestBody PublishJobRequest req,
                               Authentication authentication) {
        Long collegeId = (Long) authentication.getPrincipal();
        return jobService.publishJob(driveId, collegeId, req);
    }

    @PostMapping("/drive/{driveId}/draft")
    @PreAuthorize("hasRole('COLLEGE')")
    public JobResponse createDraft(@PathVariable Long driveId, @Valid @RequestBody JobUpsertRequest req,
                                   Authentication authentication) {
        Long collegeId = (Long) authentication.getPrincipal();
        return jobService.createDraft(driveId, collegeId, req);
    }

    @PutMapping("/{jobId}")
    @PreAuthorize("hasRole('COLLEGE')")
    public JobResponse update(@PathVariable Long jobId, @Valid @RequestBody JobUpsertRequest req,
                              Authentication authentication) {
        Long collegeId = (Long) authentication.getPrincipal();
        return jobService.updateJob(jobId, collegeId, req);
    }

    @PostMapping("/{jobId}/publish")
    @PreAuthorize("hasRole('COLLEGE')")
    public JobResponse publishDraft(@PathVariable Long jobId, Authentication authentication) {
        Long collegeId = (Long) authentication.getPrincipal();
        return jobService.publishDraft(jobId, collegeId);
    }

    @PostMapping("/{jobId}/close")
    @PreAuthorize("hasRole('COLLEGE')")
    public JobResponse close(@PathVariable Long jobId, Authentication authentication) {
        Long collegeId = (Long) authentication.getPrincipal();
        return jobService.closeJob(jobId, collegeId);
    }

    @PostMapping("/{jobId}/reopen")
    @PreAuthorize("hasRole('COLLEGE')")
    public JobResponse reopen(@PathVariable Long jobId, Authentication authentication) {
        Long collegeId = (Long) authentication.getPrincipal();
        return jobService.reopenJob(jobId, collegeId);
    }

    @PostMapping("/{jobId}/cancel")
    @PreAuthorize("hasRole('COLLEGE')")
    public JobResponse cancel(@PathVariable Long jobId, Authentication authentication) {
        Long collegeId = (Long) authentication.getPrincipal();
        return jobService.cancelJob(jobId, collegeId);
    }

    @GetMapping("/{jobId}")
    @PreAuthorize("hasRole('STUDENT') or hasRole('COLLEGE') or hasRole('COMPANY')")
    public JobResponse getJob(@PathVariable Long jobId, Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        String role = role(authentication);
        return jobService.getJobForView(jobId, userId, role);
    }

    @GetMapping("/{jobId}/eligibility")
    @PreAuthorize("hasRole('STUDENT')")
    public EligibilityResult eligibility(@PathVariable Long jobId, Authentication authentication) {
        Long studentId = (Long) authentication.getPrincipal();
        return jobService.evaluateEligibility(jobId, studentId);
    }

    @GetMapping("/{jobId}/stats")
    @PreAuthorize("hasRole('COLLEGE') or hasRole('COMPANY')")
    public JobStatsResponse stats(@PathVariable Long jobId, Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        return jobService.getJobStats(jobId, userId, role(authentication));
    }

    @GetMapping("/recommendations")
    @PreAuthorize("hasRole('STUDENT')")
    public List<JobRecommendationResponse> recommendations(Authentication authentication) {
        Long studentId = (Long) authentication.getPrincipal();
        return jobService.recommendJobsForStudent(studentId);
    }

    @GetMapping
    @PreAuthorize("hasRole('STUDENT') or hasRole('COLLEGE')")
    public List<JobResponse> listVisible(Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        if (isStudent(authentication)) {
            return jobService.getJobsForStudent(userId);
        }
        return jobService.getJobsForCollege(userId);
    }

    @GetMapping("/company")
    @PreAuthorize("hasRole('COMPANY')")
    public List<JobResponse> myJobs(Authentication authentication) {
        Long companyId = (Long) authentication.getPrincipal();
        return jobService.getJobsForCompany(companyId);
    }

    @GetMapping("/search")
    @PreAuthorize("hasRole('STUDENT') or hasRole('COLLEGE')")
    public PageResponse<JobResponse> search(Authentication authentication,
                                            @RequestParam(required = false) String title,
                                            @RequestParam(required = false) String company,
                                            @RequestParam(required = false) String location,
                                            @RequestParam(required = false) EmploymentType employmentType,
                                            @RequestParam(required = false) WorkMode workMode,
                                            @RequestParam(required = false) JobStatus status,
                                            @RequestParam(required = false) Long minSalary,
                                            @RequestParam(required = false) Long maxSalary,
                                            @RequestParam(required = false) String skill,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime deadlineBefore,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime deadlineAfter,
                                            @RequestParam(required = false) Boolean eligibleOnly,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "10") int size,
                                            @RequestParam(required = false) String sortBy,
                                            @RequestParam(required = false, defaultValue = "desc") String sortDir) {
        Long userId = (Long) authentication.getPrincipal();
        if (isStudent(authentication)) {
            return jobService.searchJobsForStudent(userId, title, company, location, employmentType, workMode,
                    minSalary, maxSalary, skill, deadlineBefore, deadlineAfter, eligibleOnly, page, size, sortBy, sortDir);
        }
        return jobService.searchJobsForCollege(userId, title, company, location, employmentType, workMode, status,
                minSalary, maxSalary, skill, deadlineBefore, deadlineAfter, page, size, sortBy, sortDir);
    }

    @GetMapping("/company/search")
    @PreAuthorize("hasRole('COMPANY')")
    public PageResponse<JobResponse> searchForCompany(Authentication authentication,
                                                      @RequestParam(required = false) String title,
                                                      @RequestParam(required = false) String company,
                                                      @RequestParam(required = false) String location,
                                                      @RequestParam(required = false) EmploymentType employmentType,
                                                      @RequestParam(required = false) WorkMode workMode,
                                                      @RequestParam(required = false) JobStatus status,
                                                      @RequestParam(required = false) Long minSalary,
                                                      @RequestParam(required = false) Long maxSalary,
                                                      @RequestParam(required = false) String skill,
                                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime deadlineBefore,
                                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime deadlineAfter,
                                                      @RequestParam(defaultValue = "0") int page,
                                                      @RequestParam(defaultValue = "10") int size,
                                                      @RequestParam(required = false) String sortBy,
                                                      @RequestParam(required = false, defaultValue = "desc") String sortDir) {
        Long companyId = (Long) authentication.getPrincipal();
        return jobService.searchJobsForCompany(companyId, title, company, location, employmentType, workMode, status,
                minSalary, maxSalary, skill, deadlineBefore, deadlineAfter, page, size, sortBy, sortDir);
    }

    private boolean isStudent(Authentication authentication) {
        return authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_STUDENT"));
    }

    private String role(Authentication authentication) {
        return authentication.getAuthorities().stream().findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
    }
}
