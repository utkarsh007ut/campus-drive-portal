
package com.campusdrive.portal.service;

import com.campusdrive.portal.dto.AcademicVerificationSummary;
import com.campusdrive.portal.dto.CategoryBreakdown;
import com.campusdrive.portal.dto.ProfileCompletenessResponse;
import com.campusdrive.portal.dto.Recommendation;
import com.campusdrive.portal.entity.*;
import com.campusdrive.portal.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class ProfileCompletenessService {

    private static final int SCORING_VERSION = 1;
    private static final int MAX_SCORE = 100;

    private static final BigDecimal MAX_QUALIFICATION_GRADE =
            new BigDecimal("999.99");

    private final AcademicRecordRepository academicRecordRepository;
    private final EducationalQualificationRepository educationalQualificationRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final ProjectRepository projectRepository;
    private final CertificationRepository certificationRepository;
    private final AchievementRepository achievementRepository;
    private final ResumeRepository resumeRepository;

    public ProfileCompletenessService(
            AcademicRecordRepository academicRecordRepository,
            EducationalQualificationRepository educationalQualificationRepository,
            StudentSkillRepository studentSkillRepository,
            ProjectRepository projectRepository,
            CertificationRepository certificationRepository,
            AchievementRepository achievementRepository,
            ResumeRepository resumeRepository) {

        this.academicRecordRepository = academicRecordRepository;
        this.educationalQualificationRepository = educationalQualificationRepository;
        this.studentSkillRepository = studentSkillRepository;
        this.projectRepository = projectRepository;
        this.certificationRepository = certificationRepository;
        this.achievementRepository = achievementRepository;
        this.resumeRepository = resumeRepository;
    }

    public ProfileCompletenessResponse assess(Student student, String role) {

        Long studentId = student.getId();

        // Fetch each supporting collection exactly once.
        List<AcademicRecord> records =
                academicRecordRepository.findByStudentIdOrderBySemester(studentId);

        List<EducationalQualification> qualifications =
                educationalQualificationRepository.findByStudentId(studentId);

        List<StudentSkill> skills =
                studentSkillRepository.findByStudentId(studentId);

        List<Project> projects =
                projectRepository.findByStudentId(studentId);

        List<Certification> certifications =
                certificationRepository.findByStudentId(studentId);

        List<Achievement> achievements =
                achievementRepository.findByStudentId(studentId);

        List<Resume> resumes =
                resumeRepository.findByStudentIdAndDeletedFalse(studentId);

        List<CategoryBreakdown> categories = new ArrayList<>();
        List<Recommendation> recommendations = new ArrayList<>();

        categories.add(assessPersonal(student, role, recommendations));

        categories.add(assessAcademic(
                student, records, qualifications, role, recommendations));

        categories.add(assessSkills(skills, role, recommendations));

        categories.add(assessProjects(projects, role, recommendations));

        categories.add(assessCertificationsAchievements(
                certifications, achievements, role, recommendations));

        categories.add(assessResume(resumes, role, recommendations));

        int score = categories.stream()
                .mapToInt(CategoryBreakdown::getEarnedPoints)
                .sum();

        AcademicVerificationSummary verification =
                buildVerificationSummary(student, records, qualifications);

        addVerificationRecommendations(
                verification, role, recommendations);

        List<String> missingSections = categories.stream()
                .flatMap(category -> category.getMissingCriteria().stream())
                .distinct()
                .toList();

        List<String> suggestions = recommendations.stream()
                .map(Recommendation::getMessage)
                .toList();

        return new ProfileCompletenessResponse(
                score,
                missingSections,
                suggestions,
                MAX_SCORE,
                SCORING_VERSION,
                List.copyOf(categories),
                List.copyOf(recommendations),
                verification
        );
    }

    // =========================================================
    // 1. PERSONAL AND PROFESSIONAL PROFILE — 20 POINTS
    // =========================================================

    private CategoryBreakdown assessPersonal(
            Student student,
            String role,
            List<Recommendation> recommendations) {

        CategoryBuilder category = new CategoryBuilder(
                "personalProfessional",
                "Personal and professional",
                20,
                role,
                recommendations
        );

        category.check(
                isNotBlank(student.getName()),
                "name", 2, "STUDENT",
                "Add your full name.",
                "Advise the student to complete their full name."
        );

        category.check(
                isValidEmail(student.getEmail()),
                "email", 2, "COLLEGE",
                "Contact your college/TPO to correct your registered email.",
                "Review and correct the student's registered email through an authorized process."
        );

        category.check(
                isNotBlank(student.getHeadline()),
                "headline", 4, "STUDENT",
                "Add a professional headline describing your career interests.",
                "Advise the student to add a professional headline."
        );

        category.check(
                isNotBlank(student.getCareerObjective()),
                "careerObjective", 4, "STUDENT",
                "Add a career objective explaining your professional goals.",
                "Advise the student to add a career objective."
        );

        boolean validLink =
                isValidHttpUrl(student.getLinkedinProfile())
                || isValidHttpUrl(student.getGithubProfile())
                || isValidHttpUrl(student.getPortfolioUrl());

        category.check(
                validLink,
                "profileLink", 4, "STUDENT",
                "Add at least one valid LinkedIn, GitHub or portfolio URL.",
                "Advise the student to add a valid professional profile URL."
        );

        category.check(
                isNotBlank(student.getPreferredJobRoles()),
                "preferredJobRoles", 4, "STUDENT",
                "Specify your preferred job roles.",
                "Advise the student to specify preferred job roles."
        );

        return category.build();
    }

    // =========================================================
    // 2. ACADEMIC INFORMATION — 25 POINTS
    // =========================================================

    private CategoryBreakdown assessAcademic(
            Student student,
            List<AcademicRecord> records,
            List<EducationalQualification> qualifications,
            String role,
            List<Recommendation> recommendations) {

        CategoryBuilder category = new CategoryBuilder(
                "academic",
                "Academic",
                25,
                role,
                recommendations
        );

        category.check(
                isNotBlank(student.getBranch()),
                "branch", 4, "COLLEGE",
                "Contact your college/TPO to complete your branch information.",
                "Complete the student's branch information."
        );

        category.check(
                isValidGraduationYear(student.getGraduationYear()),
                "graduationYear", 4, "COLLEGE",
                "Contact your college/TPO to update your graduation year.",
                "Update the student's graduation year."
        );

        category.check(
                isValidCgpa(student.getCgpa()),
                "cgpa", 5, "COLLEGE",
                "Contact your college/TPO to update your authoritative CGPA.",
                "Update the student's authoritative CGPA."
        );

        category.check(
                isNotBlank(student.getEnrollmentNumber()),
                "enrollmentNumber", 4, "COLLEGE",
                "Contact your college/TPO to add your enrollment number.",
                "Complete the student's enrollment number."
        );

        category.check(
                qualifications.stream().anyMatch(this::isValidQualification),
                "educationalQualification", 4, "COLLEGE",
                "Contact your college/TPO to add valid educational qualifications.",
                "Add or correct the student's educational qualifications."
        );

        category.check(
                records.stream().anyMatch(this::isValidAcademicRecord),
                "semesterRecord", 4, "COLLEGE",
                "Contact your college/TPO to complete your semester records.",
                "Add or correct the student's semester records."
        );

        return category.build();
    }

    // =========================================================
    // 3. STRUCTURED SKILLS — 15 POINTS
    // =========================================================

    private CategoryBreakdown assessSkills(
            List<StudentSkill> skills,
            String role,
            List<Recommendation> recommendations) {

        CategoryBuilder category = new CategoryBuilder(
                "skills", "Skills", 15, role, recommendations);

        Set<String> distinct = new HashSet<>();

        for (StudentSkill skill : skills) {
            String name = normalizeText(skill.getSkillName());

            if (name != null) {
                distinct.add(name);
            }
        }

        int count = Math.min(distinct.size(), 3);
        int remaining = 3 - count;

        category.earn(count * 5);

        if (remaining > 0) {
            category.missing(
                    "skills",
                    remaining * 5,
                    "STUDENT",
                    "Add " + remaining
                            + " more distinct structured skill(s).",
                    "Advise the student to add " + remaining
                            + " more distinct structured skill(s)."
            );
        }

        return category.build();
    }

    // =========================================================
    // 4. PROJECTS — 15 POINTS
    // =========================================================

    private CategoryBreakdown assessProjects(
            List<Project> projects,
            String role,
            List<Recommendation> recommendations) {

        CategoryBuilder category = new CategoryBuilder(
                "projects", "Projects", 15, role, recommendations);

        Set<CompositeKey> distinct = new HashSet<>();

        for (Project project : projects) {
            String title = normalizeText(project.getTitle());
            String description = normalizeText(project.getDescription());

            if (title != null && description != null) {
                distinct.add(new CompositeKey(title, description));
            }
        }

        int count = Math.min(distinct.size(), 2);

        int earned = switch (count) {
            case 0 -> 0;
            case 1 -> 8;
            default -> 15;
        };

        category.earn(earned);

        if (count < 2) {
            int remaining = 2 - count;

            category.missing(
                    "projects",
                    15 - earned,
                    "STUDENT",
                    "Add " + remaining
                            + " more meaningful project(s) with a title and description.",
                    "Advise the student to add " + remaining
                            + " more meaningful project(s)."
            );
        }

        return category.build();
    }

    // =========================================================
    // 5. CERTIFICATIONS AND ACHIEVEMENTS — 15 POINTS
    // =========================================================

    private CategoryBreakdown assessCertificationsAchievements(
            List<Certification> certifications,
            List<Achievement> achievements,
            String role,
            List<Recommendation> recommendations) {

        CategoryBuilder category = new CategoryBuilder(
                "certificationsAchievements",
                "Certifications and achievements",
                15,
                role,
                recommendations
        );

        Set<CompositeKey> distinctCertifications = new HashSet<>();
        Set<String> distinctAchievements = new HashSet<>();

        for (Certification certification : certifications) {
            String title = normalizeText(certification.getTitle());

            String organization =
                    normalizeText(certification.getIssuingOrganization());

            if (title != null && organization != null) {
                distinctCertifications.add(
                        new CompositeKey(title, organization));
            }
        }

        for (Achievement achievement : achievements) {
            String title = normalizeText(achievement.getTitle());

            if (title != null) {
                distinctAchievements.add(title);
            }
        }

        int count = Math.min(
                distinctCertifications.size() + distinctAchievements.size(),
                3
        );

        category.earn(count * 5);

        int remaining = 3 - count;

        if (remaining > 0) {
            category.missing(
                    "certificationsAchievements",
                    remaining * 5,
                    "STUDENT",
                    "Add " + remaining
                            + " more distinct certification(s) or achievement(s).",
                    "Advise the student to add " + remaining
                            + " more distinct certification(s) or achievement(s)."
            );
        }

        return category.build();
    }

    // =========================================================
    // 6. RESUME READINESS — 10 POINTS
    // =========================================================

    private CategoryBreakdown assessResume(
            List<Resume> resumes,
            String role,
            List<Recommendation> recommendations) {

        CategoryBuilder category = new CategoryBuilder(
                "resume", "Resume", 10, role, recommendations);

        boolean hasUploaded = resumes.stream()
                .anyMatch(this::isValidResumeMetadata);

        boolean hasActive = resumes.stream()
                .anyMatch(resume ->
                        isValidResumeMetadata(resume)
                        && Boolean.TRUE.equals(resume.getIsActive()));

        category.check(
                hasUploaded,
                "resumeUploaded", 5, "STUDENT",
                "Upload a valid PDF resume.",
                "Advise the student to upload a valid PDF resume."
        );

        category.check(
                hasActive,
                "resumeActive", 5, "STUDENT",
                "Select an uploaded resume as your active resume.",
                "Advise the student to select an active resume."
        );

        return category.build();
    }

    // =========================================================
    // ACADEMIC VERIFICATION — INDEPENDENT OF SCORE
    // =========================================================

    private AcademicVerificationSummary buildVerificationSummary(
            Student student,
            List<AcademicRecord> records,
            List<EducationalQualification> qualifications) {

        long verifiedRecords = 0;
        long unverifiedRecords = 0;
        long rejectedRecords = 0;

        for (AcademicRecord record : records) {
            switch (normalizeStatus(record.getVerificationStatus())) {
                case "VERIFIED" -> verifiedRecords++;
                case "REJECTED" -> rejectedRecords++;
                default -> unverifiedRecords++;
            }
        }

        long verifiedQualifications = 0;
        long unverifiedQualifications = 0;
        long rejectedQualifications = 0;

        for (EducationalQualification qualification : qualifications) {
            switch (normalizeStatus(qualification.getVerificationStatus())) {
                case "VERIFIED" -> verifiedQualifications++;
                case "REJECTED" -> rejectedQualifications++;
                default -> unverifiedQualifications++;
            }
        }

        return new AcademicVerificationSummary(
                normalizeStatus(student.getAcademicVerificationStatus()),
                verifiedRecords,
                unverifiedRecords,
                rejectedRecords,
                verifiedQualifications,
                unverifiedQualifications,
                rejectedQualifications
        );
    }

    private void addVerificationRecommendations(
            AcademicVerificationSummary summary,
            String role,
            List<Recommendation> recommendations) {

        boolean studentViewer = "STUDENT".equals(role);

        if ("UNVERIFIED".equals(summary.getProfileStatus())) {
            recommendations.add(new Recommendation(
                    "academic_profileVerificationPending",
                    "academic",
                    "COLLEGE",
                    studentViewer
                            ? "Contact your college/TPO to review and verify your academic profile."
                            : "Review the student's academic profile and verify it when appropriate.",
                    0
            ));
        }

        if ("REJECTED".equals(summary.getProfileStatus())) {
            recommendations.add(new Recommendation(
                    "academic_profileVerificationRejected",
                    "academic",
                    "COLLEGE",
                    studentViewer
                            ? "Contact your college/TPO to resolve rejected academic profile information."
                            : "Review and resolve the student's rejected academic profile information.",
                    0
            ));
        }

        if (summary.getUnverifiedAcademicRecords() > 0) {
            recommendations.add(new Recommendation(
                    "academic_recordsVerificationPending",
                    "academic",
                    "COLLEGE",
                    studentViewer
                            ? "Request college review of your unverified semester records."
                            : "Review the student's unverified semester records.",
                    0
            ));
        }

        if (summary.getRejectedAcademicRecords() > 0) {
            recommendations.add(new Recommendation(
                    "academic_recordsVerificationRejected",
                    "academic",
                    "COLLEGE",
                    studentViewer
                            ? "Contact your college/TPO to resolve rejected semester records."
                            : "Review and resolve rejected semester records.",
                    0
            ));
        }

        if (summary.getUnverifiedEducationalQualifications() > 0) {
            recommendations.add(new Recommendation(
                    "academic_qualificationsVerificationPending",
                    "academic",
                    "COLLEGE",
                    studentViewer
                            ? "Request college review of your unverified educational qualifications."
                            : "Review the student's unverified educational qualifications.",
                    0
            ));
        }

        if (summary.getRejectedEducationalQualifications() > 0) {
            recommendations.add(new Recommendation(
                    "academic_qualificationsVerificationRejected",
                    "academic",
                    "COLLEGE",
                    studentViewer
                            ? "Contact your college/TPO to resolve rejected educational qualifications."
                            : "Review and resolve rejected educational qualifications.",
                    0
            ));
        }
    }

    // =========================================================
    // VALIDATION HELPERS — NO PERSISTED DATA MUTATION
    // =========================================================

    private boolean isValidHttpUrl(String value) {
        try {
            return ProfileValidation.cleanHttpUrl(
                    value, "profileLink") != null;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private boolean isValidEmail(String value) {
        try {
            return ProfileValidation.cleanEmail(value) != null;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private boolean isValidCgpa(Double value) {
        if (value == null) {
            return false;
        }

        try {
            ProfileValidation.validateCgpa(value);
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private boolean isValidGraduationYear(Integer value) {
        if (value == null) {
            return false;
        }

        try {
            ProfileValidation.validateGraduationYear(value);
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private boolean isValidAcademicRecord(AcademicRecord record) {
        if (record.getSemester() == null) {
            return false;
        }

        try {
            ProfileValidation.validateSemester(record.getSemester());

            ProfileValidation.validateYear(
                    record.getAcademicYear(), "academicYear");

            ProfileValidation.validateGrade(record.getCgpa(), "cgpa");

            ProfileValidation.validateGrade(record.getSgpa(), "sgpa");

            ProfileValidation.validatePercentage(record.getPercentage());

            ProfileValidation.validateNonNegative(
                    record.getBacklogs(), "backlogs");

            ProfileValidation.validateNonNegative(
                    record.getSubjectsPassed(), "subjectsPassed");

            ProfileValidation.validateNonNegative(
                    record.getSubjectsTotal(), "subjectsTotal");

            Integer passed = record.getSubjectsPassed();
            Integer total = record.getSubjectsTotal();

            return passed == null || total == null || passed <= total;

        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private boolean isValidQualification(
            EducationalQualification qualification) {

        if (qualification.getQualificationType() == null
                || qualification.getStatus() == null
                || !isNotBlank(qualification.getDegreeTitle())
                || !isNotBlank(qualification.getInstitutionName())) {

            return false;
        }

        int currentYear = LocalDate.now().getYear();

        Integer start = qualification.getStartYear();
        Integer completion = qualification.getCompletionYear();

        if (start != null
                && (start < 1950 || start > currentYear)) {
            return false;
        }

        if (completion != null
                && (completion < 1950
                || completion > currentYear + 10)) {
            return false;
        }

        if (start != null
                && completion != null
                && completion < start) {
            return false;
        }

        switch (qualification.getStatus()) {
            case COMPLETED -> {
                if (completion == null || completion > currentYear) {
                    return false;
                }
            }

            case DISCONTINUED -> {
                if (completion != null && completion > currentYear) {
                    return false;
                }
            }

            case IN_PROGRESS -> {
                // Expected completion may be in the future.
            }
        }

        BigDecimal percentage = qualification.getPercentage();
        BigDecimal cgpa = qualification.getCgpa();
        BigDecimal maxCgpa = qualification.getMaxCgpa();

        if (percentage != null
                && (percentage.signum() < 0
                || percentage.compareTo(BigDecimal.valueOf(100)) > 0)) {

            return false;
        }

        if (maxCgpa != null
                && (maxCgpa.signum() <= 0
                || maxCgpa.compareTo(MAX_QUALIFICATION_GRADE) > 0)) {

            return false;
        }

        BigDecimal effectiveMax =
                maxCgpa == null ? BigDecimal.TEN : maxCgpa;

        return cgpa == null
                || (cgpa.signum() >= 0
                && cgpa.compareTo(effectiveMax) <= 0
                && cgpa.compareTo(MAX_QUALIFICATION_GRADE) <= 0);
    }

    private boolean isValidResumeMetadata(Resume resume) {

        return Boolean.FALSE.equals(resume.getDeleted())
                && isNotBlank(resume.getOriginalFilename())
                && isNotBlank(resume.getStorageFilename())
                && "application/pdf".equalsIgnoreCase(
                        resume.getContentType())
                && resume.getFileSizeBytes() != null
                && resume.getFileSizeBytes() > 0
                && resume.getFileSizeBytes() <= 5L * 1024 * 1024;
    }

    private static String normalizeStatus(String status) {
        try {
            String normalized =
                    ProfileValidation.normalizeVerificationStatus(status);

            return normalized == null ? "UNVERIFIED" : normalized;

        } catch (IllegalArgumentException ex) {
            return "UNVERIFIED";
        }
    }

    private static boolean isNotBlank(String value) {
        return value != null && !value.isBlank();
    }

    private static String normalizeText(String value) {

        if (value == null) {
            return null;
        }

        String normalized = value.strip()
                .replaceAll("(?U)\\s+", " ")
                .strip()
                .toLowerCase(Locale.ROOT);

        return normalized.isEmpty() ? null : normalized;
    }

    // Collision-free duplicate identity.
    private record CompositeKey(String first, String second) {}

    // =========================================================
    // CATEGORY SCORING AND RECOMMENDATION BUILDER
    // =========================================================

    private static final class CategoryBuilder {

        private final String category;
        private final String label;
        private final int maxPoints;
        private final String viewerRole;
        private final List<Recommendation> recommendations;

        private final List<String> missingCriteria = new ArrayList<>();

        private int earnedPoints;

        private CategoryBuilder(
                String category,
                String label,
                int maxPoints,
                String viewerRole,
                List<Recommendation> recommendations) {

            this.category = category;
            this.label = label;
            this.maxPoints = maxPoints;
            this.viewerRole = viewerRole;
            this.recommendations = recommendations;
        }

        private void earn(int points) {
            earnedPoints += points;
        }

        private void check(
                boolean satisfied,
                String criterion,
                int points,
                String responsibleRole,
                String studentMessage,
                String collegeMessage) {

            if (satisfied) {
                earn(points);
            } else {
                missing(
                        criterion,
                        points,
                        responsibleRole,
                        studentMessage,
                        collegeMessage
                );
            }
        }

        private void missing(
                String criterion,
                int points,
                String responsibleRole,
                String studentMessage,
                String collegeMessage) {

            missingCriteria.add(criterion);

            String message = "STUDENT".equals(viewerRole)
                    ? studentMessage
                    : collegeMessage;

            recommendations.add(new Recommendation(
                    category + "_" + criterion,
                    category,
                    responsibleRole,
                    message,
                    points
            ));
        }

        private CategoryBreakdown build() {

            return new CategoryBreakdown(
                    category,
                    label,
                    earnedPoints,
                    maxPoints,
                    List.copyOf(missingCriteria)
            );
        }
    }
}
