package com.campusdrive.portal.service;

import com.campusdrive.portal.dto.EligibilityCriterionResult;
import com.campusdrive.portal.dto.EligibilityResult;
import com.campusdrive.portal.entity.*;
import com.campusdrive.portal.repository.ApplicationRepository;
import com.campusdrive.portal.repository.AchievementRepository;
import com.campusdrive.portal.repository.CertificationRepository;
import com.campusdrive.portal.repository.ProjectRepository;
import com.campusdrive.portal.repository.StudentSkillRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class EligibilityService {

    private final ApplicationRepository applicationRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final CertificationRepository certificationRepository;
    private final ProjectRepository projectRepository;
    private final AchievementRepository achievementRepository;

    public EligibilityService(ApplicationRepository applicationRepository,
                              StudentSkillRepository studentSkillRepository,
                              CertificationRepository certificationRepository,
                              ProjectRepository projectRepository,
                              AchievementRepository achievementRepository) {
        this.applicationRepository = applicationRepository;
        this.studentSkillRepository = studentSkillRepository;
        this.certificationRepository = certificationRepository;
        this.projectRepository = projectRepository;
        this.achievementRepository = achievementRepository;
    }

    public EligibilityResult evaluate(Student student, Job job) {
        List<EligibilityCriterionResult> criteria = new ArrayList<>();
        boolean incomplete = false;
        boolean ineligible = false;

        // college authorization
        boolean sameCollege = student.getCollege() != null && job.getCampusDrive() != null
                && job.getCampusDrive().getCollege() != null
                && Objects.equals(student.getCollege().getId(), job.getCampusDrive().getCollege().getId());
        criteria.add(new EligibilityCriterionResult("college", sameCollege ? "PASS" : "FAIL",
                sameCollege ? "Student belongs to the job's college." : "Student does not belong to this college drive."));
        if (!sameCollege) ineligible = true;

        // job status
        boolean statusOk = job.getStatus() == JobStatus.PUBLISHED;
        criteria.add(new EligibilityCriterionResult("jobStatus", statusOk ? "PASS" : "FAIL",
                statusOk ? "Job is published." : "Job is not open for applications."));
        if (!statusOk) ineligible = true;

        // deadline
        if (job.getApplicationDeadline() == null) {
            criteria.add(new EligibilityCriterionResult("deadline", "PASS", "No application deadline configured."));
        } else {
            boolean beforeDeadline = !LocalDateTime.now().isAfter(job.getApplicationDeadline());
            criteria.add(new EligibilityCriterionResult("deadline", beforeDeadline ? "PASS" : "FAIL",
                    beforeDeadline ? "Application deadline has not passed." : "Application deadline has passed."));
            if (!beforeDeadline) ineligible = true;
        }

        // duplicate
        boolean alreadyApplied = applicationRepository.findByJobIdAndStudentId(job.getId(), student.getId()).isPresent();
        criteria.add(new EligibilityCriterionResult("duplicateApplication", alreadyApplied ? "FAIL" : "PASS",
                alreadyApplied ? "Student has already applied to this job." : "No existing application found."));
        if (alreadyApplied) ineligible = true;

        // CGPA (authoritative value from Student entity)
        if (job.getMinCgpa() != null) {
            if (student.getCgpa() == null) {
                criteria.add(new EligibilityCriterionResult("minCgpa", "INCOMPLETE_PROFILE", "Student CGPA is missing."));
                incomplete = true;
            } else {
                boolean ok = student.getCgpa() >= job.getMinCgpa();
                criteria.add(new EligibilityCriterionResult("minCgpa", ok ? "PASS" : "FAIL",
                        ok ? "CGPA meets requirement." : "CGPA " + student.getCgpa() + " is below minimum " + job.getMinCgpa() + "."));
                if (!ok) ineligible = true;
            }
        }

        // branches (authoritative value from Student entity)
        Set<String> allowedBranches = parseCsv(job.getEligibleBranches());
        if (!allowedBranches.isEmpty()) {
            if (isBlank(student.getBranch())) {
                criteria.add(new EligibilityCriterionResult("branch", "INCOMPLETE_PROFILE", "Student branch is missing."));
                incomplete = true;
            } else {
                boolean ok = containsIgnoreCase(allowedBranches, student.getBranch());
                criteria.add(new EligibilityCriterionResult("branch", ok ? "PASS" : "FAIL",
                        ok ? "Branch is eligible." : "Branch '" + student.getBranch() + "' is not in eligible branches."));
                if (!ok) ineligible = true;
            }
        }

        // graduation year (authoritative value from Student entity)
        if (job.getEligibleGraduationYearMin() != null || job.getEligibleGraduationYearMax() != null) {
            if (student.getGraduationYear() == null) {
                criteria.add(new EligibilityCriterionResult("graduationYear", "INCOMPLETE_PROFILE", "Student graduation year is missing."));
                incomplete = true;
            } else {
                int y = student.getGraduationYear();
                boolean ok = (job.getEligibleGraduationYearMin() == null || y >= job.getEligibleGraduationYearMin())
                        && (job.getEligibleGraduationYearMax() == null || y <= job.getEligibleGraduationYearMax());
                criteria.add(new EligibilityCriterionResult("graduationYear", ok ? "PASS" : "FAIL",
                        ok ? "Graduation year is eligible." : "Graduation year " + y + " is outside allowed range."));
                if (!ok) ineligible = true;
            }
        }

        // backlogs (authoritative value from Student entity)
        if (job.getMaxActiveBacklogs() != null) {
            if (student.getActiveBacklogs() == null) {
                criteria.add(new EligibilityCriterionResult("maxActiveBacklogs", "INCOMPLETE_PROFILE", "Student active backlog count is missing."));
                incomplete = true;
            } else {
                boolean ok = student.getActiveBacklogs() <= job.getMaxActiveBacklogs();
                criteria.add(new EligibilityCriterionResult("maxActiveBacklogs", ok ? "PASS" : "FAIL",
                        ok ? "Backlog count is within limit." : "Active backlogs " + student.getActiveBacklogs() + " exceed maximum " + job.getMaxActiveBacklogs() + "."));
                if (!ok) ineligible = true;
            }
        }

        // required qualifications
        Set<String> requiredQuals = parseCsv(job.getRequiredQualifications());
        if (!requiredQuals.isEmpty()) {
            Set<String> studentQuals = parseCsv(student.getQualifications());
            if (studentQuals.isEmpty()) {
                criteria.add(new EligibilityCriterionResult("requiredQualifications", "INCOMPLETE_PROFILE", "Student qualifications are missing."));
                incomplete = true;
            } else {
                List<String> missing = requiredQuals.stream().filter(r -> !containsIgnoreCase(studentQuals, r)).toList();
                boolean ok = missing.isEmpty();
                criteria.add(new EligibilityCriterionResult("requiredQualifications", ok ? "PASS" : "FAIL",
                        ok ? "Required qualifications satisfied." : "Missing qualifications: " + String.join(", ", missing)));
                if (!ok) ineligible = true;
            }
        }

        // required skills - use structured StudentSkill data as the authoritative source,
        // falling back to the legacy comma-separated skills field. Projects and
        // certifications are NOT treated as equivalent to required skills.
        Set<String> requiredSkills = parseCsv(job.getRequiredSkills());
        if (!requiredSkills.isEmpty()) {
            Set<String> studentSkills = collectStudentSkills(student);
            if (studentSkills.isEmpty()) {
                criteria.add(new EligibilityCriterionResult("requiredSkills", "INCOMPLETE_PROFILE", "Student skills are missing."));
                incomplete = true;
            } else {
                List<String> missing = requiredSkills.stream().filter(r -> !containsIgnoreCase(studentSkills, r)).toList();
                boolean ok = missing.isEmpty();
                criteria.add(new EligibilityCriterionResult("requiredSkills", ok ? "PASS" : "FAIL",
                        ok ? "Required skills satisfied." : "Missing skills: " + String.join(", ", missing)));
                if (!ok) ineligible = true;
            }
        }

        String overall = ineligible ? "INELIGIBLE" : (incomplete ? "INCOMPLETE_PROFILE" : "ELIGIBLE");
        return new EligibilityResult(overall, criteria);
    }

    public void assertEligibleForApplication(Student student, Job job) {
        EligibilityResult result = evaluate(student, job);
        if ("ELIGIBLE".equals(result.overallStatus())) return;
        String reason = result.criteria().stream()
                .filter(c -> !"PASS".equals(c.status()))
                .map(EligibilityCriterionResult::reason)
                .findFirst()
                .orElse("Not eligible for this job.");
        if ("INCOMPLETE_PROFILE".equals(result.overallStatus())) {
            throw new IllegalStateException("Profile incomplete for eligibility: " + reason);
        }
        throw new IllegalStateException(reason);
    }

    public List<String> matchingReasons(Student student, Job job) {
        List<String> reasons = new ArrayList<>();
        if (job.getMinCgpa() != null && student.getCgpa() != null && student.getCgpa() >= job.getMinCgpa()) {
            reasons.add("CGPA meets minimum (" + job.getMinCgpa() + "+)");
        }
        Set<String> allowedBranches = parseCsv(job.getEligibleBranches());
        if (!allowedBranches.isEmpty() && !isBlank(student.getBranch()) && containsIgnoreCase(allowedBranches, student.getBranch())) {
            reasons.add("Branch eligible (" + student.getBranch() + ")");
        }
        Set<String> reqSkills = parseCsv(job.getRequiredSkills());
        Set<String> studentSkills = collectStudentSkills(student);
        if (!reqSkills.isEmpty() && !studentSkills.isEmpty()) {
            long matched = reqSkills.stream().filter(r -> containsIgnoreCase(studentSkills, r)).count();
            if (matched > 0) reasons.add("Matched " + matched + "/" + reqSkills.size() + " required skills");
        }
        if (job.getLocation() != null && !job.getLocation().isBlank()) reasons.add("Location: " + job.getLocation());
        if (job.getWorkMode() != null) reasons.add("Work mode: " + job.getWorkMode());
        if (reasons.isEmpty()) reasons.add("Open to your college");
        return reasons;
    }

    /**
     * Collects a student's skills from the structured StudentSkill entity, falling back
     * to the legacy comma-separated skills field on Student. Projects and certifications
     * are intentionally NOT included here - they are supplementary evidence, not a
     * substitute for required skills.
     */
    private Set<String> collectStudentSkills(Student student) {
        Set<String> skills = new LinkedHashSet<>();
        List<StudentSkill> studentSkills = studentSkillRepository.findByStudentId(student.getId());
        for (StudentSkill s : studentSkills) {
            if (s.getSkillName() != null) skills.add(s.getSkillName().trim().toLowerCase(Locale.ROOT));
        }
        if (skills.isEmpty() && !isBlank(student.getSkills())) {
            for (String part : student.getSkills().split(",")) {
                String t = part.trim();
                if (!t.isEmpty()) skills.add(t.toLowerCase(Locale.ROOT));
            }
        }
        return skills;
    }

    private static Set<String> parseCsv(String value) {
        if (value == null || value.isBlank()) return Set.of();
        Set<String> out = new LinkedHashSet<>();
        for (String part : value.split(",")) {
            String t = part.trim();
            if (!t.isEmpty()) out.add(t.toLowerCase(Locale.ROOT));
        }
        return out;
    }

    private static boolean containsIgnoreCase(Set<String> set, String value) {
        if (value == null) return false;
        return set.contains(value.trim().toLowerCase(Locale.ROOT));
    }

    private static boolean isBlank(String v) { return v == null || v.isBlank(); }
}
