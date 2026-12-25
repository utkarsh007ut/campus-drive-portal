package com.campusdrive.portal.service;

import com.campusdrive.portal.dto.*;
import com.campusdrive.portal.entity.*;
import com.campusdrive.portal.repository.ApplicationRepository;
import com.campusdrive.portal.repository.CampusDriveRepository;
import com.campusdrive.portal.repository.JobRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class JobService {

    private static final Map<String, String> JOB_SORTS = Map.ofEntries(
            Map.entry("publishedAt", "publishedAt"),
            Map.entry("title", "title"),
            Map.entry("company", "campusDrive.company.name"),
            Map.entry("applicationDeadline", "applicationDeadline"),
            Map.entry("minSalary", "minSalary"),
            Map.entry("maxSalary", "maxSalary"),
            Map.entry("createdAt", "createdAt"),
            Map.entry("status", "status")
    );

    private final JobRepository jobRepository;
    private final CampusDriveRepository driveRepository;
    private final AuthorizationService authorizationService;
    private final ApplicationRepository applicationRepository;
    private final EligibilityService eligibilityService;

    public JobService(JobRepository jobRepository, CampusDriveRepository driveRepository,
                      AuthorizationService authorizationService,
                      ApplicationRepository applicationRepository,
                      EligibilityService eligibilityService) {
        this.jobRepository = jobRepository;
        this.driveRepository = driveRepository;
        this.authorizationService = authorizationService;
        this.applicationRepository = applicationRepository;
        this.eligibilityService = eligibilityService;
    }

    @Transactional
    public JobResponse publishJob(Long driveId, Long collegeId, PublishJobRequest req) {
        CampusDrive drive = authorizationService.requireDrive(driveId);
        authorizationService.requireDriveOwnedByCollege(drive, collegeId);
        if (drive.getStatus() != DriveStatus.ACCEPTED) {
            throw new IllegalStateException("Only an ACCEPTED drive can have a job published");
        }
        validateJobRequest(req.getMinSalary(), req.getMaxSalary(), req.getEligibleGraduationYearMin(), req.getEligibleGraduationYearMax(), req.getApplicationDeadline(), req.getNumberOfVacancies(), req.getSalaryCurrency(), req.getCompensationPeriod(), req.getStipendAmount());
        Job job = jobRepository.findByCampusDriveId(driveId).orElse(null);
        if (job != null && job.getStatus() != JobStatus.CANCELLED) {
            throw new IllegalStateException("A job has already been published for this drive");
        }
        if (job == null) {
            job = new Job();
            job.setCampusDrive(drive);
        }
        applyRequest(job, req);
        job.setStatus(JobStatus.PUBLISHED);
        job.setPublishedAt(LocalDateTime.now());
        job.setClosedAt(null);
        return new JobResponse(jobRepository.save(job));
    }

    @Transactional
    public JobResponse createDraft(Long driveId, Long collegeId, JobUpsertRequest req) {
        CampusDrive drive = authorizationService.requireDrive(driveId);
        authorizationService.requireDriveOwnedByCollege(drive, collegeId);
        if (drive.getStatus() != DriveStatus.ACCEPTED) {
            throw new IllegalStateException("Only an ACCEPTED drive can have a job draft");
        }
        validateJobRequest(req.getMinSalary(), req.getMaxSalary(), req.getEligibleGraduationYearMin(), req.getEligibleGraduationYearMax(), req.getApplicationDeadline(), req.getNumberOfVacancies(), req.getSalaryCurrency(), req.getCompensationPeriod(), req.getStipendAmount());
        Job job = jobRepository.findByCampusDriveId(driveId).orElse(null);
        if (job != null && job.getStatus() != JobStatus.CANCELLED) {
            throw new IllegalStateException("A job already exists for this drive");
        }
        if (job == null) {
            job = new Job();
            job.setCampusDrive(drive);
        }
        applyRequest(job, req);
        job.setStatus(JobStatus.DRAFT);
        job.setPublishedAt(null);
        job.setClosedAt(null);
        return new JobResponse(jobRepository.save(job));
    }

    @Transactional
    public JobResponse updateJob(Long jobId, Long collegeId, JobUpsertRequest req) {
        Job job = authorizationService.requireJob(jobId);
        authorizationService.requireJobOwnedByCollege(job, collegeId);
        if (job.getStatus() != JobStatus.DRAFT) {
            throw new IllegalStateException("Only DRAFT jobs can be edited");
        }
        validateJobRequest(req.getMinSalary(), req.getMaxSalary(), req.getEligibleGraduationYearMin(), req.getEligibleGraduationYearMax(), req.getApplicationDeadline(), req.getNumberOfVacancies(), req.getSalaryCurrency(), req.getCompensationPeriod(), req.getStipendAmount());
        applyRequest(job, req);
        return new JobResponse(jobRepository.save(job));
    }

    @Transactional
    public JobResponse publishDraft(Long jobId, Long collegeId) {
        Job job = authorizationService.requireJob(jobId);
        authorizationService.requireJobOwnedByCollege(job, collegeId);
        if (job.getStatus() != JobStatus.DRAFT) {
            throw new IllegalStateException("Only DRAFT jobs can be published");
        }
        validateJobForPublish(job);
        job.setStatus(JobStatus.PUBLISHED);
        job.setPublishedAt(LocalDateTime.now());
        job.setClosedAt(null);
        return new JobResponse(jobRepository.save(job));
    }

    @Transactional
    public JobResponse closeJob(Long jobId, Long collegeId) {
        Job job = authorizationService.requireJob(jobId);
        authorizationService.requireJobOwnedByCollege(job, collegeId);
        if (job.getStatus() != JobStatus.PUBLISHED) {
            throw new IllegalStateException("Only PUBLISHED jobs can be closed");
        }
        job.setStatus(JobStatus.CLOSED);
        job.setClosedAt(LocalDateTime.now());
        return new JobResponse(jobRepository.save(job));
    }

    @Transactional
    public JobResponse reopenJob(Long jobId, Long collegeId) {
        Job job = authorizationService.requireJob(jobId);
        authorizationService.requireJobOwnedByCollege(job, collegeId);
        if (job.getStatus() != JobStatus.CLOSED) {
            throw new IllegalStateException("Only CLOSED jobs can be reopened");
        }
        if (job.getApplicationDeadline() != null && job.getApplicationDeadline().isBefore(LocalDateTime.now())) {
            throw new IllegalStateException("Cannot reopen a job whose application deadline has passed");
        }
        job.setStatus(JobStatus.PUBLISHED);
        job.setClosedAt(null);
        if (job.getPublishedAt() == null) job.setPublishedAt(LocalDateTime.now());
        return new JobResponse(jobRepository.save(job));
    }

    @Transactional
    public JobResponse cancelJob(Long jobId, Long collegeId) {
        Job job = authorizationService.requireJob(jobId);
        authorizationService.requireJobOwnedByCollege(job, collegeId);
        if (job.getStatus() == JobStatus.CANCELLED) {
            throw new IllegalStateException("Job is already cancelled");
        }
        if (job.getStatus() == JobStatus.CLOSED) {
            throw new IllegalStateException("Closed jobs cannot be cancelled; reopen or keep closed");
        }
        job.setStatus(JobStatus.CANCELLED);
        job.setClosedAt(LocalDateTime.now());
        return new JobResponse(jobRepository.save(job));
    }

    public JobResponse getJobForView(Long jobId, Long requesterId, String role) {
        Job job = authorizationService.requireJob(jobId);
        if ("COLLEGE".equals(role)) {
            authorizationService.requireJobOwnedByCollege(job, requesterId);
        } else if ("COMPANY".equals(role)) {
            authorizationService.requireJobOwnedByCompany(job, requesterId);
        } else if ("STUDENT".equals(role)) {
            Student student = authorizationService.requireStudent(requesterId);
            authorizationService.requireStudentCanApplyToJob(student, job);
            if (job.getStatus() != JobStatus.PUBLISHED) {
                throw new org.springframework.security.access.AccessDeniedException("Access denied");
            }
        } else {
            throw new org.springframework.security.access.AccessDeniedException("Access denied");
        }
        return new JobResponse(job);
    }

    public List<JobResponse> getJobsForStudent(Long studentId) {
        Student student = authorizationService.requireStudent(studentId);
        Long collegeId = student.getCollege().getId();
        return jobRepository.findByCampusDriveCollegeId(collegeId).stream()
                .filter(j -> j.getStatus() == JobStatus.PUBLISHED)
                .map(JobResponse::new).toList();
    }

    public List<JobResponse> getJobsForCollege(Long collegeId) {
        return jobRepository.findByCampusDriveCollegeId(collegeId).stream().map(JobResponse::new).toList();
    }

    public List<JobResponse> getJobsForCompany(Long companyId) {
        return jobRepository.findByCampusDriveCompanyId(companyId).stream().map(JobResponse::new).toList();
    }

    public PageResponse<JobResponse> searchJobsForStudent(Long studentId, String title, String company,
                                                          String location, EmploymentType employmentType, WorkMode workMode,
                                                          Long minSalary, Long maxSalary, String skill,
                                                          LocalDateTime deadlineBefore, LocalDateTime deadlineAfter,
                                                          Boolean eligibleOnly,
                                                          int page, int size, String sortBy, String sortDir) {
        Student student = authorizationService.requireStudent(studentId);
        // Fetch all matching jobs (no DB pagination yet) so eligibility filtering happens
        // over the complete result set before final pagination. This guarantees correct
        // totalItems/totalPages and deterministic ordering with job ID as tie-breaker.
        if (page < 0 || size < 1 || size > PageRequestUtil.MAX_SIZE) {
            throw new IllegalArgumentException("Invalid pagination parameters");
        }
        String resolvedSortBy = PageRequestUtil.normalizeSortBy(sortBy, JOB_SORTS, "publishedAt");
        String resolvedSortDir = PageRequestUtil.normalizeSortDir(sortDir);
        boolean sortAsc = "asc".equalsIgnoreCase(resolvedSortDir);
        Comparator<Job> comparator = switch (resolvedSortBy) {
            case "title" -> Comparator.comparing(Job::getTitle, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
            case "company" -> Comparator.comparing(j -> j.getCampusDrive() != null && j.getCampusDrive().getCompany() != null
                    ? j.getCampusDrive().getCompany().getName() : null, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
            case "publishedAt" -> Comparator.comparing(Job::getPublishedAt, Comparator.nullsLast(Comparator.naturalOrder()));
            case "createdAt" -> Comparator.comparing(Job::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()));
            case "minSalary" -> Comparator.comparing(Job::getMinSalary, Comparator.nullsLast(Comparator.naturalOrder()));
            case "maxSalary" -> Comparator.comparing(Job::getMaxSalary, Comparator.nullsLast(Comparator.naturalOrder()));
            case "applicationDeadline" -> Comparator.comparing(Job::getApplicationDeadline, Comparator.nullsLast(Comparator.naturalOrder()));
            case "status" -> Comparator.comparing(j -> j.getStatus() != null ? j.getStatus().name() : null,
                    Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
            default -> Comparator.comparing(Job::getId, Comparator.naturalOrder());
        };
        if (!sortAsc) comparator = comparator.reversed();
        comparator = comparator.thenComparing(Job::getId, Comparator.naturalOrder());

        List<Job> matching = jobRepository.searchAllForCollege(student.getCollege().getId(), blankToNull(title), blankToNull(company),
                blankToNull(location), employmentType, workMode, JobStatus.PUBLISHED,
                minSalary, maxSalary, blankToNull(skill), deadlineBefore, deadlineAfter);
        matching.sort(comparator);

        List<JobResponse> allItems = matching.stream()
                .filter(j -> eligibleOnly == null || !eligibleOnly || "ELIGIBLE".equals(eligibilityService.evaluate(student, j).overallStatus()))
                .map(JobResponse::new).toList();

        long totalItems = allItems.size();

        // Manual pagination over the (possibly filtered) list with deterministic ordering.
        int fromIndex = Math.min(page * size, allItems.size());
        int toIndex = Math.min(fromIndex + size, allItems.size());
        List<JobResponse> pagedItems = allItems.subList(fromIndex, toIndex);

        int totalPages = (int) Math.ceil((double) totalItems / size);
        return new PageResponse<>(pagedItems, page, size, totalItems, totalPages, resolvedSortBy, resolvedSortDir);
    }

    public PageResponse<JobResponse> searchJobsForCollege(Long collegeId, String title, String company,
                                                          String location, EmploymentType employmentType, WorkMode workMode,
                                                          JobStatus status,
                                                          Long minSalary, Long maxSalary, String skill,
                                                          LocalDateTime deadlineBefore, LocalDateTime deadlineAfter,
                                                          int page, int size, String sortBy, String sortDir) {
        Pageable pageable = PageRequestUtil.build(page, size, sortBy, sortDir, JOB_SORTS, "publishedAt");
        Page<Job> result = jobRepository.searchForCollege(collegeId, blankToNull(title), blankToNull(company),
                blankToNull(location), employmentType, workMode, status,
                minSalary, maxSalary, blankToNull(skill), deadlineBefore, deadlineAfter, pageable);
        return toPageResponse(result, sortBy, sortDir);
    }

    public PageResponse<JobResponse> searchJobsForCompany(Long companyId, String title, String company,
                                                          String location, EmploymentType employmentType, WorkMode workMode,
                                                          JobStatus status,
                                                          Long minSalary, Long maxSalary, String skill,
                                                          LocalDateTime deadlineBefore, LocalDateTime deadlineAfter,
                                                          int page, int size, String sortBy, String sortDir) {
        Pageable pageable = PageRequestUtil.build(page, size, sortBy, sortDir, JOB_SORTS, "publishedAt");
        Page<Job> result = jobRepository.searchForCompany(companyId, blankToNull(title), blankToNull(company),
                blankToNull(location), employmentType, workMode, status,
                minSalary, maxSalary, blankToNull(skill), deadlineBefore, deadlineAfter, pageable);
        return toPageResponse(result, sortBy, sortDir);
    }

    public List<JobRecommendationResponse> recommendJobsForStudent(Long studentId) {
        Student student = authorizationService.requireStudent(studentId);
        List<Job> jobs = jobRepository.findPublishedForCollege(student.getCollege().getId());
        return jobs.stream()
                .map(j -> {
                    EligibilityResult eval = eligibilityService.evaluate(student, j);
                    return new JobRecommendationResponse(new JobResponse(j), eval.overallStatus(), eligibilityService.matchingReasons(student, j));
                })
                .filter(r -> "ELIGIBLE".equals(r.matchStatus()))
                .toList();
    }

    public EligibilityResult evaluateEligibility(Long jobId, Long studentId) {
        Job job = authorizationService.requireJob(jobId);
        Student student = authorizationService.requireStudent(studentId);
        authorizationService.requireStudentCanApplyToJob(student, job);
        return eligibilityService.evaluate(student, job);
    }

    public JobStatsResponse getJobStats(Long jobId, Long requesterId, String role) {
        Job job = authorizationService.requireJob(jobId);
        if ("COLLEGE".equals(role)) authorizationService.requireJobOwnedByCollege(job, requesterId);
        else if ("COMPANY".equals(role)) authorizationService.requireJobOwnedByCompany(job, requesterId);
        else throw new org.springframework.security.access.AccessDeniedException("Access denied");

        long total = applicationRepository.countByJobId(jobId);
        long shortlisted = applicationRepository.countByJobIdAndStatus(jobId, ApplicationStatus.SHORTLISTED_BY_COLLEGE);
        long forwarded = applicationRepository.countByJobIdAndStatus(jobId, ApplicationStatus.FORWARDED_TO_COMPANY);
        long selected = applicationRepository.countByJobIdAndStatus(jobId, ApplicationStatus.SELECTED);
        // "shortlisted" in stats means college-shortlisted/forwarded to company (current workflow sets FORWARDED_TO_COMPANY).
        long shortlistedTotal = shortlisted + forwarded;
        Integer remaining = job.getNumberOfVacancies() == null ? null : (int) Math.max(0, job.getNumberOfVacancies() - selected);
        return new JobStatsResponse(jobId, job.getNumberOfVacancies(), total, shortlistedTotal, forwarded, selected, remaining);
    }

    private void applyRequest(Job job, PublishJobRequest req) {
        job.setTitle(req.getTitle());
        job.setDescription(req.getDescription());
        job.setResponsibilities(req.getResponsibilities());
        job.setRequirements(req.getRequirements());
        job.setRequiredQualifications(req.getRequiredQualifications());
        job.setRequiredSkills(req.getRequiredSkills());
        job.setPreferredSkills(req.getPreferredSkills());
        job.setLocation(req.getLocation());
        job.setWorkMode(req.getWorkMode());
        job.setEmploymentType(req.getEmploymentType());
        job.setMinSalary(req.getMinSalary());
        job.setMaxSalary(req.getMaxSalary());
        job.setSalaryCurrency(blankToNull(req.getSalaryCurrency()));
        job.setCompensationPeriod(req.getCompensationPeriod());
        job.setStipendAmount(req.getStipendAmount());
        job.setNumberOfVacancies(req.getNumberOfVacancies());
        job.setApplicationDeadline(req.getApplicationDeadline());
        job.setBenefits(req.getBenefits());
        job.setSelectionProcess(req.getSelectionProcess());
        job.setMinCgpa(req.getMinCgpa());
        job.setEligibleBranches(req.getEligibleBranches());
        job.setEligibleGraduationYearMin(req.getEligibleGraduationYearMin());
        job.setEligibleGraduationYearMax(req.getEligibleGraduationYearMax());
        job.setMaxActiveBacklogs(req.getMaxActiveBacklogs());
    }

    private void applyRequest(Job job, JobUpsertRequest req) {
        job.setTitle(req.getTitle());
        job.setDescription(req.getDescription());
        job.setResponsibilities(req.getResponsibilities());
        job.setRequirements(req.getRequirements());
        job.setRequiredQualifications(req.getRequiredQualifications());
        job.setRequiredSkills(req.getRequiredSkills());
        job.setPreferredSkills(req.getPreferredSkills());
        job.setLocation(req.getLocation());
        job.setWorkMode(req.getWorkMode());
        job.setEmploymentType(req.getEmploymentType());
        job.setMinSalary(req.getMinSalary());
        job.setMaxSalary(req.getMaxSalary());
        job.setSalaryCurrency(blankToNull(req.getSalaryCurrency()));
        job.setCompensationPeriod(req.getCompensationPeriod());
        job.setStipendAmount(req.getStipendAmount());
        job.setNumberOfVacancies(req.getNumberOfVacancies());
        job.setApplicationDeadline(req.getApplicationDeadline());
        job.setBenefits(req.getBenefits());
        job.setSelectionProcess(req.getSelectionProcess());
        job.setMinCgpa(req.getMinCgpa());
        job.setEligibleBranches(req.getEligibleBranches());
        job.setEligibleGraduationYearMin(req.getEligibleGraduationYearMin());
        job.setEligibleGraduationYearMax(req.getEligibleGraduationYearMax());
        job.setMaxActiveBacklogs(req.getMaxActiveBacklogs());
    }

    private void validateJobRequest(Long minSalary, Long maxSalary, Integer gradMin, Integer gradMax,
                                    LocalDateTime deadline, Integer vacancies, String currency,
                                    CompensationPeriod period, Long stipend) {
        if (minSalary != null && maxSalary != null && minSalary > maxSalary) {
            throw new IllegalArgumentException("minSalary must be <= maxSalary");
        }
        if (gradMin != null && gradMax != null && gradMin > gradMax) {
            throw new IllegalArgumentException("eligibleGraduationYearMin must be <= eligibleGraduationYearMax");
        }
        if (vacancies != null && vacancies < 1) {
            throw new IllegalArgumentException("numberOfVacancies must be >= 1");
        }
        if ((minSalary != null || maxSalary != null || stipend != null) && (currency == null || currency.isBlank())) {
            throw new IllegalArgumentException("salaryCurrency is required when salary/stipend is provided");
        }
        if (stipend != null && period != CompensationPeriod.STIPEND) {
            throw new IllegalArgumentException("compensationPeriod must be STIPEND when stipendAmount is provided");
        }
        if (deadline != null && !deadline.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("applicationDeadline must be in the future");
        }
    }

    private void validateJobForPublish(Job job) {
        if (job.getTitle() == null || job.getTitle().isBlank()) throw new IllegalArgumentException("title is required");
        if (job.getMinSalary() != null && job.getMaxSalary() != null && job.getMinSalary() > job.getMaxSalary()) {
            throw new IllegalArgumentException("minSalary must be <= maxSalary");
        }
        if (job.getApplicationDeadline() != null && job.getApplicationDeadline().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("applicationDeadline must be in the future");
        }
    }

    private PageResponse<JobResponse> toPageResponse(Page<Job> result, String sortBy, String sortDir) {
        String resolvedSortBy = PageRequestUtil.normalizeSortBy(sortBy, JOB_SORTS, "publishedAt");
        String resolvedSortDir = PageRequestUtil.normalizeSortDir(sortDir);
        List<JobResponse> items = result.getContent().stream().map(JobResponse::new).toList();
        return new PageResponse<>(items, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages(), resolvedSortBy, resolvedSortDir);
    }

    private PageResponse<JobResponse> toPageResponse(Page<Job> result, List<JobResponse> items, String sortBy, String sortDir) {
        String resolvedSortBy = PageRequestUtil.normalizeSortBy(sortBy, JOB_SORTS, "publishedAt");
        String resolvedSortDir = PageRequestUtil.normalizeSortDir(sortDir);
        return new PageResponse<>(items, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages(), resolvedSortBy, resolvedSortDir);
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
