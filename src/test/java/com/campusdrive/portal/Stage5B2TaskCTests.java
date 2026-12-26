
package com.campusdrive.portal;

import com.campusdrive.portal.dto.*;
import com.campusdrive.portal.entity.*;
import com.campusdrive.portal.repository.*;
import com.campusdrive.portal.service.ProfileCompletenessService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class Stage5B2TaskCTests {

    private static final Long STUDENT_ID = 1L;

    private AcademicRecordRepository academicRecords;
    private EducationalQualificationRepository qualifications;
    private StudentSkillRepository skills;
    private ProjectRepository projects;
    private CertificationRepository certifications;
    private AchievementRepository achievements;
    private ResumeRepository resumes;

    private ProfileCompletenessService service;
    private Student student;

    @BeforeEach
    void setUp() {

        academicRecords = mock(AcademicRecordRepository.class);
        qualifications = mock(EducationalQualificationRepository.class);
        skills = mock(StudentSkillRepository.class);
        projects = mock(ProjectRepository.class);
        certifications = mock(CertificationRepository.class);
        achievements = mock(AchievementRepository.class);
        resumes = mock(ResumeRepository.class);

        service = new ProfileCompletenessService(
                academicRecords,
                qualifications,
                skills,
                projects,
                certifications,
                achievements,
                resumes
        );

        student = new Student();
        student.setId(STUDENT_ID);
        student.setName("Test Student");
        student.setEmail("student@example.com");

        when(academicRecords.findByStudentIdOrderBySemester(STUDENT_ID))
                .thenReturn(List.of());

        when(qualifications.findByStudentId(STUDENT_ID))
                .thenReturn(List.of());

        when(skills.findByStudentId(STUDENT_ID))
                .thenReturn(List.of());

        when(projects.findByStudentId(STUDENT_ID))
                .thenReturn(List.of());

        when(certifications.findByStudentId(STUDENT_ID))
                .thenReturn(List.of());

        when(achievements.findByStudentId(STUDENT_ID))
                .thenReturn(List.of());

        when(resumes.findByStudentIdAndDeletedFalse(STUDENT_ID))
                .thenReturn(List.of());
    }

    // =========================================================
    // BASIC SCORING
    // =========================================================

    @Test
    void minimalProfileScoresFourPoints() {

        ProfileCompletenessResponse response = assess();

        assertEquals(4, response.getScore());
        assertEquals(100, response.getMaxScore());
        assertEquals(1, response.getScoringVersion());
        assertEquals(6, response.getCategories().size());

        assertEquals(4, earned(response, "personalProfessional"));
        assertEquals(0, earned(response, "academic"));
        assertEquals(0, earned(response, "skills"));
        assertEquals(0, earned(response, "projects"));
        assertEquals(0, earned(response, "certificationsAchievements"));
        assertEquals(0, earned(response, "resume"));

        assertArithmetic(response);
    }

    @Test
    void emptyProfileScoresZero() {

        student.setName(" ");
        student.setEmail(null);

        ProfileCompletenessResponse response = assess();

        assertEquals(0, response.getScore());
        assertArithmetic(response);
    }

    @Test
    void completeProfileScoresExactlyOneHundred() {

        populateCompleteProfile();

        ProfileCompletenessResponse response = assess();

        assertEquals(100, response.getScore());

        assertEquals(20, earned(response, "personalProfessional"));
        assertEquals(25, earned(response, "academic"));
        assertEquals(15, earned(response, "skills"));
        assertEquals(15, earned(response, "projects"));
        assertEquals(15, earned(response, "certificationsAchievements"));
        assertEquals(10, earned(response, "resume"));

        assertTrue(response.getMissingSections().isEmpty());

        assertTrue(response.getRecommendations().stream()
                .allMatch(r -> r.getPointsAvailable() == 0));

        assertArithmetic(response);
    }

    @Test
    void categoryOrderAndMaximumPointsAreStable() {

        ProfileCompletenessResponse response = assess();

        assertEquals(
                List.of(
                        "personalProfessional",
                        "academic",
                        "skills",
                        "projects",
                        "certificationsAchievements",
                        "resume"
                ),
                response.getCategories().stream()
                        .map(CategoryBreakdown::getCategory)
                        .toList()
        );

        assertEquals(
                List.of(20, 25, 15, 15, 15, 10),
                response.getCategories().stream()
                        .map(CategoryBreakdown::getMaxPoints)
                        .toList()
        );
    }

    // =========================================================
    // PERSONAL PROFILE VALIDATION
    // =========================================================

    @Test
    void invalidUrlsDoNotEarnPoints() {

        student.setLinkedinProfile("javascript:alert(1)");
        student.setGithubProfile("https://");
        student.setPortfolioUrl("https://user:password@example.com");

        ProfileCompletenessResponse response = assess();

        assertEquals(4, earned(response, "personalProfessional"));

        assertEquals(
                4,
                recommendationPoints(
                        response, "personalProfessional_profileLink")
        );

        assertArithmetic(response);
    }

    @Test
    void oneValidUrlEarnsFourPointsOnly() {

        student.setLinkedinProfile("https://linkedin.com/in/student");
        student.setGithubProfile("https://github.com/student");
        student.setPortfolioUrl("https://example.com/?page=1#projects");

        ProfileCompletenessResponse response = assess();

        assertEquals(8, earned(response, "personalProfessional"));
        assertArithmetic(response);
    }

    @Test
    void blankProfessionalFieldsDoNotEarnPoints() {

        student.setHeadline("   ");
        student.setCareerObjective("\t\n");
        student.setPreferredJobRoles(" ");

        assertEquals(4, earned(assess(), "personalProfessional"));
    }

    @Test
    void malformedEmailDoesNotEarnPoints() {

        student.setEmail("invalid-email");

        ProfileCompletenessResponse response = assess();

        assertEquals(2, earned(response, "personalProfessional"));

        assertEquals(
                2,
                recommendationPoints(
                        response, "personalProfessional_email")
        );
    }

    // =========================================================
    // ACADEMIC VALIDATION
    // =========================================================

    @Test
    void zeroCgpaIsKnownButNullCgpaIsUnknown() {

        student.setCgpa(0.0);

        assertEquals(5, earned(assess(), "academic"));

        student.setCgpa(null);

        assertEquals(0, earned(assess(), "academic"));
    }

    @Test
    void invalidCgpaValuesDoNotEarnPoints() {

        for (Double value : List.of(
                -0.1,
                10.1,
                Double.NaN,
                Double.POSITIVE_INFINITY,
                Double.NEGATIVE_INFINITY)) {

            student.setCgpa(value);

            assertEquals(0, earned(assess(), "academic"));
        }
    }

    @Test
    void invalidGraduationYearDoesNotEarnPoints() {

        student.setGraduationYear(1900);

        assertEquals(0, earned(assess(), "academic"));

        student.setGraduationYear(LocalDate.now().getYear() + 11);

        assertEquals(0, earned(assess(), "academic"));

        student.setGraduationYear(LocalDate.now().getYear() + 2);

        assertEquals(4, earned(assess(), "academic"));
    }

    @Test
    void invalidSemesterRecordDoesNotEarnPoints() {

        AcademicRecord record = academicRecord();

        record.setSemester(13);

        when(academicRecords.findByStudentIdOrderBySemester(STUDENT_ID))
                .thenReturn(List.of(record));

        assertEquals(0, earned(assess(), "academic"));

        record.setSemester(1);
        record.setSgpa(new BigDecimal("10.01"));

        assertEquals(0, earned(assess(), "academic"));

        record.setSgpa(new BigDecimal("8.50"));
        record.setSubjectsPassed(6);
        record.setSubjectsTotal(5);

        assertEquals(0, earned(assess(), "academic"));
    }

    @Test
    void academicRecordWithUnknownOptionalScoresIsAccepted() {

        AcademicRecord record = academicRecord();

        record.setCgpa(null);
        record.setSgpa(null);
        record.setPercentage(null);
        record.setBacklogs(null);

        when(academicRecords.findByStudentIdOrderBySemester(STUDENT_ID))
                .thenReturn(List.of(record));

        assertEquals(4, earned(assess(), "academic"));
    }

    @Test
    void invalidQualificationTimelineDoesNotEarnPoints() {

        EducationalQualification qualification = qualification();

        qualification.setCompletionYear(
                LocalDate.now().getYear() + 1);

        when(qualifications.findByStudentId(STUDENT_ID))
                .thenReturn(List.of(qualification));

        assertEquals(0, earned(assess(), "academic"));

        qualification.setStatus(EducationStatus.IN_PROGRESS);

        assertEquals(4, earned(assess(), "academic"));

        qualification.setStartYear(
                LocalDate.now().getYear() + 2);

        assertEquals(0, earned(assess(), "academic"));
    }

    @Test
    void qualificationScoresRespectDeclaredScale() {

        EducationalQualification qualification = qualification();

        qualification.setCgpa(new BigDecimal("8.50"));
        qualification.setMaxCgpa(new BigDecimal("4.00"));

        when(qualifications.findByStudentId(STUDENT_ID))
                .thenReturn(List.of(qualification));

        assertEquals(0, earned(assess(), "academic"));

        qualification.setCgpa(new BigDecimal("3.50"));

        assertEquals(4, earned(assess(), "academic"));

        qualification.setMaxCgpa(BigDecimal.ZERO);

        assertEquals(0, earned(assess(), "academic"));
    }

    // =========================================================
    // SKILLS
    // =========================================================

    @Test
    void legacySkillTextDoesNotEarnStructuredSkillPoints() {

        student.setSkills("Java, SQL, React");

        assertEquals(0, earned(assess(), "skills"));
    }

    @Test
    void duplicateAndBlankSkillsDoNotInflateScore() {

        when(skills.findByStudentId(STUDENT_ID))
                .thenReturn(List.of(
                        skill("Java"),
                        skill(" java "),
                        skill("JAVA"),
                        skill(" "),
                        skill("SQL")
                ));

        ProfileCompletenessResponse response = assess();

        assertEquals(10, earned(response, "skills"));

        assertEquals(
                5,
                recommendationPoints(response, "skills_skills")
        );

        assertArithmetic(response);
    }

    @Test
    void skillsAreCappedAtFifteenPoints() {

        when(skills.findByStudentId(STUDENT_ID))
                .thenReturn(List.of(
                        skill("Java"),
                        skill("SQL"),
                        skill("React"),
                        skill("Python"),
                        skill("Docker")
                ));

        ProfileCompletenessResponse response = assess();

        assertEquals(15, earned(response, "skills"));
        assertArithmetic(response);
    }

    // =========================================================
    // PROJECTS
    // =========================================================

    @Test
    void oneMeaningfulProjectEarnsEightPoints() {

        when(projects.findByStudentId(STUDENT_ID))
                .thenReturn(List.of(
                        project("Portal", "Recruitment application"),
                        project(" portal ", " recruitment application "),
                        project("Incomplete", " ")
                ));

        ProfileCompletenessResponse response = assess();

        assertEquals(8, earned(response, "projects"));

        assertEquals(
                7,
                recommendationPoints(response, "projects_projects")
        );

        assertArithmetic(response);
    }

    @Test
    void projectCompositeKeysDoNotHaveDelimiterCollisions() {

        when(projects.findByStudentId(STUDENT_ID))
                .thenReturn(List.of(
                        project("A|B", "C"),
                        project("A", "B|C")
                ));

        assertEquals(15, earned(assess(), "projects"));
    }

    @Test
    void projectPointsAreCappedAtFifteen() {

        when(projects.findByStudentId(STUDENT_ID))
                .thenReturn(List.of(
                        project("One", "Description one"),
                        project("Two", "Description two"),
                        project("Three", "Description three")
                ));

        assertEquals(15, earned(assess(), "projects"));
    }

    // =========================================================
    // CERTIFICATIONS AND ACHIEVEMENTS
    // =========================================================

    @Test
    void duplicateCertificationsAndAchievementsAreNotCounted() {

        when(certifications.findByStudentId(STUDENT_ID))
                .thenReturn(List.of(
                        certification("Java", "Example Institute"),
                        certification(" java ", "example institute"),
                        certification("Invalid", " ")
                ));

        when(achievements.findByStudentId(STUDENT_ID))
                .thenReturn(List.of(
                        achievement("Hackathon Winner"),
                        achievement(" hackathon winner "),
                        achievement(" ")
                ));

        ProfileCompletenessResponse response = assess();

        assertEquals(
                10,
                earned(response, "certificationsAchievements")
        );

        assertEquals(
                5,
                recommendationPoints(
                        response,
                        "certificationsAchievements_certificationsAchievements")
        );

        assertArithmetic(response);
    }

    @Test
    void certificationCompositeKeysDoNotHaveDelimiterCollisions() {

        when(certifications.findByStudentId(STUDENT_ID))
                .thenReturn(List.of(
                        certification("A|B", "C"),
                        certification("A", "B|C")
                ));

        assertEquals(
                10,
                earned(assess(), "certificationsAchievements")
        );
    }

    @Test
    void combinedCertificationsAndAchievementsAreCapped() {

        when(certifications.findByStudentId(STUDENT_ID))
                .thenReturn(List.of(
                        certification("Java", "Institute A"),
                        certification("SQL", "Institute B")
                ));

        when(achievements.findByStudentId(STUDENT_ID))
                .thenReturn(List.of(
                        achievement("Winner"),
                        achievement("Finalist"),
                        achievement("Volunteer")
                ));

        assertEquals(
                15,
                earned(assess(), "certificationsAchievements")
        );
    }

    // =========================================================
    // RESUME READINESS
    // =========================================================

    @Test
    void inactiveResumeEarnsFivePoints() {

        when(resumes.findByStudentIdAndDeletedFalse(STUDENT_ID))
                .thenReturn(List.of(resume(false, false)));

        ProfileCompletenessResponse response = assess();

        assertEquals(5, earned(response, "resume"));

        assertEquals(
                5,
                recommendationPoints(response, "resume_resumeActive")
        );

        assertArithmetic(response);
    }

    @Test
    void activeResumeEarnsTenPoints() {

        when(resumes.findByStudentIdAndDeletedFalse(STUDENT_ID))
                .thenReturn(List.of(resume(true, false)));

        assertEquals(10, earned(assess(), "resume"));
    }

    @Test
    void deletedResumeDoesNotEarnPoints() {

        when(resumes.findByStudentIdAndDeletedFalse(STUDENT_ID))
                .thenReturn(List.of(resume(true, true)));

        assertEquals(0, earned(assess(), "resume"));
    }

    @Test
    void multipleActiveResumesDoNotInflateScore() {

        when(resumes.findByStudentIdAndDeletedFalse(STUDENT_ID))
                .thenReturn(List.of(
                        resume(true, false),
                        resume(true, false)
                ));

        assertEquals(10, earned(assess(), "resume"));
    }

    @Test
    void invalidResumeMetadataDoesNotEarnPoints() {

        Resume resume = resume(true, false);

        when(resumes.findByStudentIdAndDeletedFalse(STUDENT_ID))
                .thenReturn(List.of(resume));

        resume.setContentType("text/plain");

        assertEquals(0, earned(assess(), "resume"));

        resume.setContentType("application/pdf");
        resume.setFileSizeBytes(0L);

        assertEquals(0, earned(assess(), "resume"));

        resume.setFileSizeBytes(5L * 1024 * 1024 + 1);

        assertEquals(0, earned(assess(), "resume"));
    }

    // =========================================================
    // VERIFICATION AND RESPONSIBLE ROLES
    // =========================================================

    @Test
    void verificationStatusDoesNotChangeCompletenessScore() {

        populateCompleteProfile();

        student.setAcademicVerificationStatus("UNVERIFIED");

        int before = assess().getScore();

        student.setAcademicVerificationStatus("VERIFIED");

        ProfileCompletenessResponse after = assess();

        assertEquals(before, after.getScore());
        assertEquals("VERIFIED",
                after.getAcademicVerification().getProfileStatus());

        student.setAcademicVerificationStatus("REJECTED");

        assertEquals(before, assess().getScore());
    }

    @Test
    void verificationCountsIncludeUnknownStatusesAsUnverified() {

        AcademicRecord verified = academicRecord();
        verified.setVerificationStatus("VERIFIED");

        AcademicRecord rejected = academicRecord();
        rejected.setVerificationStatus("REJECTED");

        AcademicRecord unknown = academicRecord();
        unknown.setVerificationStatus("UNKNOWN");

        AcademicRecord missing = academicRecord();
        missing.setVerificationStatus(null);

        when(academicRecords.findByStudentIdOrderBySemester(STUDENT_ID))
                .thenReturn(List.of(
                        verified, rejected, unknown, missing));

        EducationalQualification q = qualification();
        q.setVerificationStatus("REJECTED");

        when(qualifications.findByStudentId(STUDENT_ID))
                .thenReturn(List.of(q));

        AcademicVerificationSummary summary =
                assess().getAcademicVerification();

        assertEquals(1L, summary.getVerifiedAcademicRecords());
        assertEquals(1L, summary.getRejectedAcademicRecords());
        assertEquals(2L, summary.getUnverifiedAcademicRecords());

        assertEquals(0L, summary.getVerifiedEducationalQualifications());
        assertEquals(1L, summary.getRejectedEducationalQualifications());
        assertEquals(0L, summary.getUnverifiedEducationalQualifications());

        assertEquals("UNKNOWN", unknown.getVerificationStatus());
        assertNull(missing.getVerificationStatus());
    }

    @Test
    void verificationRecommendationsCarryZeroPoints() {

        student.setAcademicVerificationStatus("REJECTED");

        ProfileCompletenessResponse response = assess();

        assertEquals(
                0,
                recommendationPoints(
                        response,
                        "academic_profileVerificationRejected")
        );

        assertArithmetic(response);
    }

    @Test
    void emptyAcademicCollectionsHaveNoRecordVerificationRecommendations() {

        ProfileCompletenessResponse response = assess();

        assertFalse(response.getRecommendations().stream()
                .anyMatch(r ->
                        r.getCode().startsWith("academic_recordsVerification")
                        || r.getCode().startsWith(
                                "academic_qualificationsVerification")));
    }

    @Test
    void bothViewerRolesReceiveSameScoreAndResponsibleRoles() {

        ProfileCompletenessResponse studentResponse =
                service.assess(student, "STUDENT");

        ProfileCompletenessResponse collegeResponse =
                service.assess(student, "COLLEGE");

        assertEquals(
                studentResponse.getScore(),
                collegeResponse.getScore()
        );

        for (Recommendation studentRecommendation :
                studentResponse.getRecommendations()) {

            Recommendation collegeRecommendation =
                    recommendation(
                            collegeResponse,
                            studentRecommendation.getCode()
                    );

            assertEquals(
                    studentRecommendation.getResponsibleRole(),
                    collegeRecommendation.getResponsibleRole()
            );

            assertEquals(
                    studentRecommendation.getPointsAvailable(),
                    collegeRecommendation.getPointsAvailable()
            );
        }

        assertEquals(
                "COLLEGE",
                recommendation(
                        studentResponse, "academic_cgpa")
                        .getResponsibleRole()
        );

        assertEquals(
                "STUDENT",
                recommendation(
                        collegeResponse, "personalProfessional_headline")
                        .getResponsibleRole()
        );

        assertNotEquals(
                recommendation(
                        studentResponse, "academic_cgpa").getMessage(),
                recommendation(
                        collegeResponse, "academic_cgpa").getMessage()
        );
    }

    // =========================================================
    // DETERMINISM, QUERY COUNT AND RESPONSE CONTRACT
    // =========================================================

    @Test
    void assessmentIsDeterministic() {

        populateCompleteProfile();

        ProfileCompletenessResponse first = assess();
        ProfileCompletenessResponse second = assess();

        assertEquals(first.getScore(), second.getScore());
        assertEquals(first.getMissingSections(), second.getMissingSections());
        assertEquals(first.getSuggestions(), second.getSuggestions());

        assertEquals(
                first.getRecommendations().stream()
                        .map(Recommendation::getCode)
                        .toList(),
                second.getRecommendations().stream()
                        .map(Recommendation::getCode)
                        .toList()
        );
    }

    @Test
    void eachSupportingRepositoryIsQueriedExactlyOnce() {

        assess();

        verify(academicRecords)
                .findByStudentIdOrderBySemester(STUDENT_ID);

        verify(qualifications).findByStudentId(STUDENT_ID);
        verify(skills).findByStudentId(STUDENT_ID);
        verify(projects).findByStudentId(STUDENT_ID);
        verify(certifications).findByStudentId(STUDENT_ID);
        verify(achievements).findByStudentId(STUDENT_ID);

        verify(resumes)
                .findByStudentIdAndDeletedFalse(STUDENT_ID);

        verifyNoMoreInteractions(
                academicRecords,
                qualifications,
                skills,
                projects,
                certifications,
                achievements,
                resumes
        );
    }

    @Test
    void assessmentRecalculatesAfterProfileChanges() {

        assertEquals(4, assess().getScore());

        student.setHeadline("Java Developer");

        assertEquals(8, assess().getScore());

        student.setHeadline(null);

        assertEquals(4, assess().getScore());
    }

    @Test
    void responsePreservesLegacyFieldsAndUniqueRecommendationCodes() {

        ProfileCompletenessResponse response = assess();

        assertNotNull(response.getMissingSections());
        assertNotNull(response.getSuggestions());
        assertNotNull(response.getCategories());
        assertNotNull(response.getRecommendations());
        assertNotNull(response.getAcademicVerification());

        assertEquals(
                response.getRecommendations().stream()
                        .map(Recommendation::getMessage)
                        .toList(),
                response.getSuggestions()
        );

        assertEquals(
                response.getRecommendations().size(),
                response.getRecommendations().stream()
                        .map(Recommendation::getCode)
                        .distinct()
                        .count()
        );

        assertArithmetic(response);
    }

    // =========================================================
    // ASSERTION HELPERS
    // =========================================================

    private ProfileCompletenessResponse assess() {
        return service.assess(student, "STUDENT");
    }

    private int earned(
            ProfileCompletenessResponse response,
            String category) {

        return response.getCategories().stream()
                .filter(c -> category.equals(c.getCategory()))
                .findFirst()
                .orElseThrow()
                .getEarnedPoints();
    }

    private Recommendation recommendation(
            ProfileCompletenessResponse response,
            String code) {

        return response.getRecommendations().stream()
                .filter(r -> code.equals(r.getCode()))
                .findFirst()
                .orElseThrow();
    }

    private int recommendationPoints(
            ProfileCompletenessResponse response,
            String code) {

        return recommendation(response, code).getPointsAvailable();
    }

    private void assertArithmetic(ProfileCompletenessResponse response) {

        int earned = response.getCategories().stream()
                .mapToInt(CategoryBreakdown::getEarnedPoints)
                .sum();

        int maximum = response.getCategories().stream()
                .mapToInt(CategoryBreakdown::getMaxPoints)
                .sum();

        int available = response.getRecommendations().stream()
                .mapToInt(Recommendation::getPointsAvailable)
                .sum();

        assertEquals(100, maximum);
        assertEquals(earned, response.getScore());
        assertEquals(100, earned + available);

        assertTrue(response.getScore() >= 0);
        assertTrue(response.getScore() <= 100);

        for (CategoryBreakdown category : response.getCategories()) {

            assertTrue(category.getEarnedPoints() >= 0);

            assertTrue(
                    category.getEarnedPoints() <= category.getMaxPoints()
            );

            int categoryAvailable =
                    response.getRecommendations().stream()
                            .filter(r -> category.getCategory()
                                    .equals(r.getCategory()))
                            .mapToInt(Recommendation::getPointsAvailable)
                            .sum();

            assertEquals(
                    category.getMaxPoints(),
                    category.getEarnedPoints() + categoryAvailable
            );
        }
    }

    // =========================================================
    // TEST FIXTURE HELPERS
    // =========================================================

    private StudentSkill skill(String name) {

        StudentSkill skill = new StudentSkill();

        skill.setStudent(student);
        skill.setSkillName(name);

        return skill;
    }

    private Project project(String title, String description) {

        Project project = new Project();

        project.setStudent(student);
        project.setTitle(title);
        project.setDescription(description);

        return project;
    }

    private Certification certification(
            String title, String organization) {

        Certification certification = new Certification();

        certification.setStudent(student);
        certification.setTitle(title);
        certification.setIssuingOrganization(organization);

        return certification;
    }

    private Achievement achievement(String title) {

        Achievement achievement = new Achievement();

        achievement.setStudent(student);
        achievement.setTitle(title);

        return achievement;
    }

    private AcademicRecord academicRecord() {

        AcademicRecord record = new AcademicRecord();

        record.setStudent(student);
        record.setSemester(1);
        record.setAcademicYear(LocalDate.now().getYear());
        record.setQualification("B.Tech");
        record.setInstitution("Example College");
        record.setSgpa(new BigDecimal("8.50"));

        return record;
    }

    private EducationalQualification qualification() {

        EducationalQualification qualification =
                new EducationalQualification();

        qualification.setStudent(student);
        qualification.setQualificationType(QualificationType.CLASS_12);
        qualification.setStatus(EducationStatus.COMPLETED);
        qualification.setDegreeTitle("Class 12");
        qualification.setInstitutionName("Example School");

        qualification.setStartYear(LocalDate.now().getYear() - 3);
        qualification.setCompletionYear(LocalDate.now().getYear() - 2);

        return qualification;
    }

    private Resume resume(boolean active, boolean deleted) {

        Resume resume = new Resume();

        resume.setStudent(student);
        resume.setOriginalFilename("resume.pdf");
        resume.setStorageFilename("test-resume.pdf");
        resume.setContentType("application/pdf");
        resume.setFileSizeBytes(1024L);
        resume.setIsActive(active);
        resume.setDeleted(deleted);

        return resume;
    }

    private void populateCompleteProfile() {

        student.setHeadline("Full Stack Java Developer");
        student.setCareerObjective("Build reliable software.");
        student.setGithubProfile("https://github.com/student");
        student.setPreferredJobRoles("Software Engineer");

        student.setBranch("Computer Science");
        student.setGraduationYear(LocalDate.now().getYear() + 2);
        student.setCgpa(8.5);
        student.setEnrollmentNumber("TEST001");

        when(academicRecords.findByStudentIdOrderBySemester(STUDENT_ID))
                .thenReturn(List.of(academicRecord()));

        when(qualifications.findByStudentId(STUDENT_ID))
                .thenReturn(List.of(qualification()));

        when(skills.findByStudentId(STUDENT_ID))
                .thenReturn(List.of(
                        skill("Java"),
                        skill("SQL"),
                        skill("React")
                ));

        when(projects.findByStudentId(STUDENT_ID))
                .thenReturn(List.of(
                        project("Recruitment Portal", "Campus hiring system"),
                        project("Portfolio", "Professional portfolio website")
                ));

        when(certifications.findByStudentId(STUDENT_ID))
                .thenReturn(List.of(
                        certification("Java", "Institute A"),
                        certification("SQL", "Institute B")
                ));

        when(achievements.findByStudentId(STUDENT_ID))
                .thenReturn(List.of(
                        achievement("Hackathon Winner")
                ));

        when(resumes.findByStudentIdAndDeletedFalse(STUDENT_ID))
                .thenReturn(List.of(resume(true, false)));
    }
}
