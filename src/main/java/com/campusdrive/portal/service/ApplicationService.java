package com.campusdrive.portal.service;

import com.campusdrive.portal.dto.ApplicationResponse;
import com.campusdrive.portal.dto.PageRequestUtil;
import com.campusdrive.portal.dto.PageResponse;
import com.campusdrive.portal.dto.RejectApplicationRequest;
import com.campusdrive.portal.entity.*;
import com.campusdrive.portal.repository.ApplicationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class ApplicationService {

    private static final Map<String, String> APP_SORTS = Map.of(
            "appliedAt", "appliedAt",
            "status", "status",
            "studentName", "student.name",
            "company", "job.campusDrive.company.name"
    );
    private static final Set<ApplicationStatus> COMPANY_VISIBLE_STATUSES = Set.of(
            ApplicationStatus.FORWARDED_TO_COMPANY,
            ApplicationStatus.SELECTED,
            ApplicationStatus.REJECTED_BY_COMPANY
    );

    private final ApplicationRepository applicationRepository;
    private final AuthorizationService authorizationService;
    private final NotificationService notificationService;
    private final EligibilityService eligibilityService;

    public ApplicationService(ApplicationRepository applicationRepository,
                              AuthorizationService authorizationService,
                              NotificationService notificationService,
                              EligibilityService eligibilityService) {
        this.applicationRepository = applicationRepository;
        this.authorizationService = authorizationService;
        this.notificationService = notificationService;
        this.eligibilityService = eligibilityService;
    }

    @Transactional
    public ApplicationResponse apply(Long jobId, Long studentId) {
        Job job = authorizationService.requireJob(jobId);
        Student student = authorizationService.requireStudent(studentId);
        authorizationService.requireStudentCanApplyToJob(student, job);

        if (job.getStatus() != JobStatus.PUBLISHED) {
            throw new IllegalStateException("Applications are allowed only for published jobs");
        }
        if (job.getApplicationDeadline() != null && LocalDateTime.now().isAfter(job.getApplicationDeadline())) {
            throw new IllegalStateException("Application deadline has passed for this job");
        }
        if (applicationRepository.findByJobIdAndStudentId(jobId, studentId).isPresent()) {
            throw new IllegalStateException("You have already applied to this job");
        }
        eligibilityService.assertEligibleForApplication(student, job);

        Application application = new Application();
        application.setJob(job);
        application.setStudent(student);
        application.setStatus(ApplicationStatus.APPLIED);

        return new ApplicationResponse(applicationRepository.save(application));
    }

    @Transactional
    public ApplicationResponse shortlist(Long applicationId, Long collegeId) {
        Application app = getOwnedByCollege(applicationId, collegeId);
        app.setStatus(ApplicationStatus.FORWARDED_TO_COMPANY);
        app.setDecidedAt(LocalDateTime.now());
        Application saved = applicationRepository.save(app);

        notificationService.notify(app.getStudent().getEmail(), "Application Shortlisted",
                "Your application for " + app.getJob().getTitle() + " has been shortlisted and forwarded to the company.");

        return new ApplicationResponse(saved);
    }

    @Transactional
    public ApplicationResponse rejectByCollege(Long applicationId, Long collegeId, RejectApplicationRequest req) {
        Application app = getOwnedByCollege(applicationId, collegeId);
        app.setStatus(ApplicationStatus.REJECTED_BY_COLLEGE);
        app.setRejectionReason(req.getReason());
        app.setDecidedAt(LocalDateTime.now());
        Application saved = applicationRepository.save(app);

        notificationService.notify(app.getStudent().getEmail(), "Application Update",
                "Your application for " + app.getJob().getTitle() + " was not shortlisted. Reason: " + req.getReason());

        return new ApplicationResponse(saved);
    }

    @Transactional
    public ApplicationResponse companyDecision(Long applicationId, Long companyId, boolean select) {
        Application app = authorizationService.requireApplication(applicationId);
        authorizationService.requireApplicationOwnedByCompany(app, companyId);

        if (app.getStatus() != ApplicationStatus.FORWARDED_TO_COMPANY) {
            throw new IllegalStateException("Only forwarded applications can be decided by the company");
        }

        app.setStatus(select ? ApplicationStatus.SELECTED : ApplicationStatus.REJECTED_BY_COMPANY);
        app.setDecidedAt(LocalDateTime.now());
        Application saved = applicationRepository.save(app);

        notificationService.notify(app.getStudent().getEmail(), "Final Placement Decision",
                select ? "Congratulations! You have been selected for " + app.getJob().getTitle() + "."
                        : "You were not selected for " + app.getJob().getTitle() + ".");

        return new ApplicationResponse(saved);
    }

    public List<ApplicationResponse> getApplicationsForJob(Long jobId, Long requesterId, String role) {
        Job job = authorizationService.requireJob(jobId);
        if ("COLLEGE".equals(role)) {
            authorizationService.requireJobOwnedByCollege(job, requesterId);
            return applicationRepository.findByJobId(jobId).stream().map(ApplicationResponse::new).toList();
        }
        if ("COMPANY".equals(role)) {
            authorizationService.requireJobOwnedByCompany(job, requesterId);
            return applicationRepository.findByJobId(jobId).stream()
                    .filter(a -> COMPANY_VISIBLE_STATUSES.contains(a.getStatus()))
                    .map(ApplicationResponse::new)
                    .toList();
        }
        throw new org.springframework.security.access.AccessDeniedException("Access denied");
    }

    public List<ApplicationResponse> getApplicationsForStudent(Long studentId) {
        authorizationService.requireStudent(studentId);
        return applicationRepository.findByStudentId(studentId).stream().map(ApplicationResponse::new).toList();
    }

    public PageResponse<ApplicationResponse> searchApplicationsForJob(Long jobId, Long requesterId, String role,
                                                                      ApplicationStatus status, String studentName,
                                                                      LocalDateTime fromDate, LocalDateTime toDate,
                                                                      int page, int size, String sortBy, String sortDir) {
        Job job = authorizationService.requireJob(jobId);
        validateDateRange(fromDate, toDate);
        Pageable pageable = PageRequestUtil.build(page, size, sortBy, sortDir, APP_SORTS, "appliedAt");
        Page<Application> result;
        if ("COLLEGE".equals(role)) {
            authorizationService.requireJobOwnedByCollege(job, requesterId);
            result = applicationRepository.searchForJob(jobId, status, blankToNull(studentName), fromDate, toDate, pageable);
        } else if ("COMPANY".equals(role)) {
            authorizationService.requireJobOwnedByCompany(job, requesterId);
            if (status != null && !COMPANY_VISIBLE_STATUSES.contains(status)) {
                // do not leak existence of non-visible statuses; return empty page
                result = Page.empty(pageable);
            } else {
                result = applicationRepository.searchForJobAndStatuses(jobId, COMPANY_VISIBLE_STATUSES, status, blankToNull(studentName), fromDate, toDate, pageable);
            }
        } else {
            throw new org.springframework.security.access.AccessDeniedException("Access denied");
        }
        return toPageResponse(result, sortBy, sortDir);
    }

    public PageResponse<ApplicationResponse> searchApplicationsForStudent(Long studentId, ApplicationStatus status, String company,
                                                                          LocalDateTime fromDate, LocalDateTime toDate,
                                                                          int page, int size, String sortBy, String sortDir) {
        authorizationService.requireStudent(studentId);
        validateDateRange(fromDate, toDate);
        Pageable pageable = PageRequestUtil.build(page, size, sortBy, sortDir, APP_SORTS, "appliedAt");
        Page<Application> result = applicationRepository.searchForStudent(studentId, status, blankToNull(company), fromDate, toDate, pageable);
        return toPageResponse(result, sortBy, sortDir);
    }

    private PageResponse<ApplicationResponse> toPageResponse(Page<Application> result, String sortBy, String sortDir) {
        String resolvedSortBy = PageRequestUtil.normalizeSortBy(sortBy, APP_SORTS, "appliedAt");
        String resolvedSortDir = PageRequestUtil.normalizeSortDir(sortDir);
        List<ApplicationResponse> items = result.getContent().stream().map(ApplicationResponse::new).toList();
        return new PageResponse<>(items, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages(), resolvedSortBy, resolvedSortDir);
    }

    private void validateDateRange(LocalDateTime fromDate, LocalDateTime toDate) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("fromDate must be before or equal to toDate");
        }
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private Application getOwnedByCollege(Long applicationId, Long collegeId) {
        Application app = authorizationService.requireApplication(applicationId);
        authorizationService.requireApplicationOwnedByCollege(app, collegeId);
        if (app.getStatus() != ApplicationStatus.APPLIED) {
            throw new IllegalStateException("This application has already been decided");
        }
        return app;
    }
}