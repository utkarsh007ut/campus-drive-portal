
package com.campusdrive.portal;

import com.campusdrive.portal.entity.*;
import com.campusdrive.portal.repository.*;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class Stage5B2TaskCIntegrationTests {

    @Autowired private MockMvc mockMvc;

    @Autowired private CollegeRepository collegeRepository;
    @Autowired private CompanyRepository companyRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private AdminRepository adminRepository;

    @Autowired private StudentSkillRepository skillRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private CertificationRepository certificationRepository;
    @Autowired private AchievementRepository achievementRepository;
    @Autowired private ResumeRepository resumeRepository;
    @Autowired private AcademicRecordRepository academicRecordRepository;
    @Autowired private EducationalQualificationRepository qualificationRepository;

    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private EntityManager entityManager;

    private static final String PASSWORD = "TaskCTestPassword123!";

    private College collegeA;
    private College collegeB;

    private Student studentA;
    private Student studentB;

    private Company company;
    private Admin admin;

    private String suffix;

    @BeforeEach
    void setUp() {

        suffix = UUID.randomUUID().toString();

        collegeA = saveCollege("College A", email("college-a"));
        collegeB = saveCollege("College B", email("college-b"));

        studentA = saveStudent(
                "Student A",
                email("student-a"),
                collegeA
        );

        studentB = saveStudent(
                "Student B",
                email("student-b"),
                collegeB
        );

        company = new Company();
        company.setName("Task C Company");
        company.setEmail(email("company"));
        company.setPassword(passwordEncoder.encode(PASSWORD));
        company.setStatus(ApprovalStatus.APPROVED);

        company = companyRepository.save(company);

        admin = new Admin();
        admin.setName("Task C Admin");
        admin.setEmail(email("admin"));
        admin.setPassword(passwordEncoder.encode(PASSWORD));

        admin = adminRepository.save(admin);

        entityManager.flush();
    }

    // =========================================================
    // AUTHENTICATION AND AUTHORIZATION
    // =========================================================

    @Test
    void studentCanReadOwnCompleteness() throws Exception {

        String token = login(studentA.getEmail());

        mockMvc.perform(get(endpoint(studentA.getId()))
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(9))
                .andExpect(jsonPath("$.maxScore").value(100))
                .andExpect(jsonPath("$.scoringVersion").value(1));
    }

    @Test
    void collegeCanReadOwnStudentCompleteness() throws Exception {

        String token = login(collegeA.getEmail());

        mockMvc.perform(get(endpoint(studentA.getId()))
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(9))
                .andExpect(jsonPath("$.maxScore").value(100));
    }

    @Test
    void studentCannotReadAnotherStudentsCompleteness() throws Exception {

        String token = login(studentB.getEmail());

        mockMvc.perform(get(endpoint(studentA.getId()))
                        .header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
    }

    @Test
    void collegeCannotReadAnotherCollegesStudent() throws Exception {

        String token = login(collegeB.getEmail());

        mockMvc.perform(get(endpoint(studentA.getId()))
                        .header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
    }

    @Test
    void companyCannotReadStudentCompleteness() throws Exception {

        String token = login(company.getEmail());

        mockMvc.perform(get(endpoint(studentA.getId()))
                        .header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCannotReadStudentCompleteness() throws Exception {

        String token = login(admin.getEmail());

        mockMvc.perform(get(endpoint(studentA.getId()))
                        .header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
    }

    @Test
    void anonymousRequestIsUnauthorized() throws Exception {

        mockMvc.perform(get(endpoint(studentA.getId())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidJwtIsUnauthorized() throws Exception {

        mockMvc.perform(get(endpoint(studentA.getId()))
                        .header(
                                "Authorization",
                                "Bearer invalid.jwt.token"
                        ))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void missingStudentReturnsNotFound() throws Exception {

        String token = login(collegeA.getEmail());

        Long missingId = Long.MAX_VALUE;

        assertFalse(studentRepository.existsById(missingId));

        mockMvc.perform(get(endpoint(missingId))
                        .header("Authorization", bearer(token)))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON));
    }

    // =========================================================
    // RESPONSE CONTRACT
    // =========================================================

    @Test
    void responsePreservesLegacyAndStructuredFields() throws Exception {

        String token = login(studentA.getEmail());

        mockMvc.perform(get(endpoint(studentA.getId()))
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())

                .andExpect(jsonPath("$.score").isNumber())
                .andExpect(jsonPath("$.maxScore").value(100))
                .andExpect(jsonPath("$.scoringVersion").value(1))

                .andExpect(jsonPath("$.missingSections").isArray())
                .andExpect(jsonPath("$.suggestions").isArray())

                .andExpect(jsonPath("$.categories", hasSize(6)))
                .andExpect(jsonPath("$.categories[0].category")
                        .value("personalProfessional"))
                .andExpect(jsonPath("$.categories[0].label").isString())
                .andExpect(jsonPath("$.categories[0].earnedPoints").value(4))
                .andExpect(jsonPath("$.categories[0].maxPoints").value(20))
                .andExpect(jsonPath("$.categories[0].missingCriteria")
                        .isArray())
                .andExpect(jsonPath("$.categories[0].missing")
                        .doesNotExist())

                .andExpect(jsonPath("$.recommendations").isArray())
                .andExpect(jsonPath("$.recommendations[0].code").isString())
                .andExpect(jsonPath("$.recommendations[0].category").isString())
                .andExpect(jsonPath("$.recommendations[0].responsibleRole")
                        .isString())
                .andExpect(jsonPath("$.recommendations[0].message").isString())
                .andExpect(jsonPath("$.recommendations[0].pointsAvailable")
                        .isNumber())

                .andExpect(jsonPath("$.academicVerification.profileStatus")
                        .value("UNVERIFIED"))
                .andExpect(jsonPath("$.academicVerification.verifiedAcademicRecords")
                        .value(0))
                .andExpect(jsonPath("$.academicVerification.unverifiedAcademicRecords")
                        .value(0))
                .andExpect(jsonPath("$.academicVerification.rejectedAcademicRecords")
                        .value(0))
                .andExpect(jsonPath("$.academicVerification.verifiedEducationalQualifications")
                        .value(0))
                .andExpect(jsonPath("$.academicVerification.unverifiedEducationalQualifications")
                        .value(0))
                .andExpect(jsonPath("$.academicVerification.rejectedEducationalQualifications")
                        .value(0));
    }

    @Test
    void responseDoesNotExposePrivateProfileValues() throws Exception {

        String token = login(studentA.getEmail());

        String response = mockMvc.perform(get(endpoint(studentA.getId()))
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.token").doesNotExist())
                .andExpect(jsonPath("$.student").doesNotExist())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertFalse(response.contains(studentA.getEmail()));
        assertFalse(response.contains(studentA.getPassword()));
        assertFalse(response.contains(PASSWORD));
        assertFalse(response.contains(token));
    }

    @Test
    void studentAndCollegeReceiveSameNumericScore() throws Exception {

        String studentToken = login(studentA.getEmail());
        String collegeToken = login(collegeA.getEmail());

        mockMvc.perform(get(endpoint(studentA.getId()))
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(9))
                .andExpect(jsonPath(
                        "$.recommendations[?(@.code == 'academic_branch')].responsibleRole",
                        hasItem("COLLEGE")
                ));

        mockMvc.perform(get(endpoint(studentA.getId()))
                        .header("Authorization", bearer(collegeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(9))
                .andExpect(jsonPath(
                        "$.recommendations[?(@.code == 'personalProfessional_headline')].responsibleRole",
                        hasItem("STUDENT")
                ));
    }

    // =========================================================
    // DATABASE-BACKED SCORING
    // =========================================================

    @Test
    void persistedProfessionalChangesRecalculateScore() throws Exception {

        String token = login(studentA.getEmail());

        mockMvc.perform(get(endpoint(studentA.getId()))
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(9));

        studentA.setHeadline("Java Developer");
        studentA.setCareerObjective("Build reliable applications.");

        studentRepository.saveAndFlush(studentA);
        entityManager.clear();

        mockMvc.perform(get(endpoint(studentA.getId()))
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(17));
    }

    @Test
    void persistedStructuredSkillsContributeToScore() throws Exception {

        String token = login(studentA.getEmail());

        saveSkill(studentA, "Java");
        saveSkill(studentA, "SQL");
        saveSkill(studentA, "React");

        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get(endpoint(studentA.getId()))
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(24))
                .andExpect(jsonPath(
                        "$.categories[?(@.category == 'skills')].earnedPoints",
                        hasItem(15)
                ));
    }

    @Test
    void anotherStudentsSkillsDoNotAffectOwnScore() throws Exception {

        String token = login(studentA.getEmail());

        saveSkill(studentB, "Java");
        saveSkill(studentB, "SQL");
        saveSkill(studentB, "React");

        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get(endpoint(studentA.getId()))
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(9))
                .andExpect(jsonPath(
                        "$.categories[?(@.category == 'skills')].earnedPoints",
                        hasItem(0)
                ));
    }

    @Test
    void persistedAcademicVerificationDoesNotInflateScore() throws Exception {

        String token = login(studentA.getEmail());

        studentA.setAcademicVerificationStatus("VERIFIED");
        studentA.setAcademicVerifiedByCollegeId(collegeA.getId());
        studentA.setAcademicVerifiedAt(java.time.LocalDateTime.now());

        studentRepository.saveAndFlush(studentA);
        entityManager.clear();

        mockMvc.perform(get(endpoint(studentA.getId()))
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(9))
                .andExpect(jsonPath("$.academicVerification.profileStatus")
                        .value("VERIFIED"));
    }

    @Test
    void completePersistedProfileScoresExactlyOneHundred() throws Exception {

        String token = login(studentA.getEmail());

        populateCompleteProfile();

        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get(endpoint(studentA.getId()))
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(100))
                .andExpect(jsonPath("$.maxScore").value(100))
                .andExpect(jsonPath("$.missingSections", hasSize(0)))
                .andExpect(jsonPath("$.categories[*].earnedPoints",
                        contains(20, 25, 15, 15, 15, 10)));
    }

    // =========================================================
    // READ-ONLY AND DETERMINISTIC BEHAVIOUR
    // =========================================================

    @Test
    void repeatedGetRequestsAreDeterministicAndDoNotMutateData()
            throws Exception {

        String token = login(studentA.getEmail());

        populateCompleteProfile();

        entityManager.flush();
        entityManager.clear();

        Long id = studentA.getId();

        Student before = studentRepository.findById(id).orElseThrow();

        String originalHeadline = before.getHeadline();
        String originalStatus = before.getAcademicVerificationStatus();
        Double originalCgpa = before.getCgpa();

        var originalUpdatedAt = before.getUpdatedAt();

        long originalStudentCount = studentRepository.count();
        long originalSkillCount = skillRepository.count();
        long originalProjectCount = projectRepository.count();
        long originalCertificationCount = certificationRepository.count();
        long originalAchievementCount = achievementRepository.count();
        long originalResumeCount = resumeRepository.count();
        long originalAcademicCount = academicRecordRepository.count();
        long originalQualificationCount = qualificationRepository.count();

        entityManager.clear();

        String first = mockMvc.perform(get(endpoint(id))
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        entityManager.flush();
        entityManager.clear();

        String second = mockMvc.perform(get(endpoint(id))
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        entityManager.flush();
        entityManager.clear();

        assertEquals(first, second);

        Student after = studentRepository.findById(id).orElseThrow();

        assertEquals(originalHeadline, after.getHeadline());
        assertEquals(originalStatus, after.getAcademicVerificationStatus());
        assertEquals(originalCgpa, after.getCgpa());
        assertEquals(originalUpdatedAt, after.getUpdatedAt());

        assertEquals(originalStudentCount, studentRepository.count());
        assertEquals(originalSkillCount, skillRepository.count());
        assertEquals(originalProjectCount, projectRepository.count());
        assertEquals(originalCertificationCount, certificationRepository.count());
        assertEquals(originalAchievementCount, achievementRepository.count());
        assertEquals(originalResumeCount, resumeRepository.count());
        assertEquals(originalAcademicCount, academicRecordRepository.count());
        assertEquals(originalQualificationCount, qualificationRepository.count());
    }

    // =========================================================
    // FIXTURE HELPERS
    // =========================================================

    private String email(String prefix) {
        return prefix + "-" + suffix + "@test.example";
    }

    private String endpoint(Long studentId) {
        return "/api/students/" + studentId + "/profile/completeness";
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private String login(String email) throws Exception {

        String body = "{\"email\":\"" + email
                + "\",\"password\":\"" + PASSWORD + "\"}";

        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isString())
                .andReturn().getResponse().getContentAsString();

        String marker = "\"token\":\"";

        int markerIndex = response.indexOf(marker);

        assertTrue(markerIndex >= 0, "Login response must contain a token");

        int start = markerIndex + marker.length();
        int end = response.indexOf('"', start);

        assertTrue(end > start, "JWT must not be empty");

        return response.substring(start, end);
    }

    private College saveCollege(String name, String email) {

        College college = new College();

        college.setName(name);
        college.setEmail(email);
        college.setPassword(passwordEncoder.encode(PASSWORD));
        college.setStatus(ApprovalStatus.APPROVED);

        return collegeRepository.save(college);
    }

    private Student saveStudent(
            String name,
            String email,
            College college) {

        Student student = new Student();

        student.setName(name);
        student.setEmail(email);
        student.setPassword(passwordEncoder.encode(PASSWORD));
        student.setCollege(college);
        student.setCgpa(8.5);

        return studentRepository.save(student);
    }

    private void saveSkill(Student student, String name) {

        StudentSkill skill = new StudentSkill();

        skill.setStudent(student);
        skill.setSkillName(name);

        skillRepository.save(skill);
    }

    private void saveProject(String title, String description) {

        Project project = new Project();

        project.setStudent(studentA);
        project.setTitle(title);
        project.setDescription(description);

        projectRepository.save(project);
    }

    private void saveCertification(String title, String issuer) {

        Certification certification = new Certification();

        certification.setStudent(studentA);
        certification.setTitle(title);
        certification.setIssuingOrganization(issuer);

        certificationRepository.save(certification);
    }

    private void populateCompleteProfile() {

        int currentYear = LocalDate.now().getYear();

        studentA.setHeadline("Full Stack Java Developer");
        studentA.setCareerObjective("Build reliable software.");
        studentA.setGithubProfile("https://github.com/test-student");
        studentA.setPreferredJobRoles("Software Engineer");

        studentA.setBranch("Computer Science");
        studentA.setGraduationYear(currentYear + 2);
        studentA.setEnrollmentNumber("TEST-" + suffix);
        studentA.setCgpa(8.5);

        studentRepository.save(studentA);

        AcademicRecord record = new AcademicRecord();

        record.setStudent(studentA);
        record.setSemester(1);
        record.setAcademicYear(currentYear);
        record.setQualification("B.Tech");
        record.setInstitution("College A");
        record.setSgpa(new java.math.BigDecimal("8.50"));

        academicRecordRepository.save(record);

        EducationalQualification qualification =
                new EducationalQualification();

        qualification.setStudent(studentA);
        qualification.setQualificationType(QualificationType.CLASS_12);
        qualification.setStatus(EducationStatus.COMPLETED);
        qualification.setDegreeTitle("Class 12");
        qualification.setInstitutionName("Example School");
        qualification.setStartYear(currentYear - 3);
        qualification.setCompletionYear(currentYear - 2);

        qualificationRepository.save(qualification);

        saveSkill(studentA, "Java");
        saveSkill(studentA, "SQL");
        saveSkill(studentA, "React");

        saveProject("Campus Portal", "Campus recruitment application");
        saveProject("Portfolio", "Professional portfolio website");

        saveCertification("Java", "Example Institute A");
        saveCertification("SQL", "Example Institute B");

        Achievement achievement = new Achievement();

        achievement.setStudent(studentA);
        achievement.setTitle("Hackathon Winner");

        achievementRepository.save(achievement);

        Resume resume = new Resume();

        resume.setStudent(studentA);
        resume.setOriginalFilename("resume.pdf");
        resume.setStorageFilename("test-" + suffix + ".pdf");
        resume.setContentType("application/pdf");
        resume.setFileSizeBytes(1024L);
        resume.setIsActive(true);
        resume.setDeleted(false);
        resume.setUploadTimestamp(java.time.LocalDateTime.now());

        resumeRepository.save(resume);
    }
}
