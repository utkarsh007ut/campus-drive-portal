package com.campusdrive.portal;

import com.campusdrive.portal.entity.*;
import com.campusdrive.portal.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class Stage5B2TaskBTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private CollegeRepository collegeRepository;
    @Autowired private CompanyRepository companyRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private EducationalQualificationRepository qualificationRepository;
    @Autowired private AcademicRecordRepository academicRecordRepository;
    @Autowired private CampusDriveRepository campusDriveRepository;
    @Autowired private JobRepository jobRepository;
    @Autowired private ApplicationRepository applicationRepository;
    @Autowired private AdminRepository adminRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private College collegeA;
    private College collegeB;
    private Company companyA;
    private Student studentA;
    private Student studentB;

    @BeforeEach
    void setUp() {
        applicationRepository.deleteAll();
        jobRepository.deleteAll();
        campusDriveRepository.deleteAll();
        qualificationRepository.deleteAll();
        academicRecordRepository.deleteAll();
        studentRepository.deleteAll();
        collegeRepository.deleteAll();
        companyRepository.deleteAll();
        adminRepository.deleteAll();

        collegeA = saveCollege("College A", "collegea@test.com");
        collegeB = saveCollege("College B", "collegeb@test.com");
        companyA = saveCompany("Company A", "companya@test.com");
        studentA = saveStudent("Alice", "alice@test.com", collegeA, 8.5);
        studentB = saveStudent("Bob", "bob@test.com", collegeB, 7.0);
    }

    private String qualifiedBody(String degree, String institution, int start, int completion) {
        return "{" +
                "\"qualificationType\":\"CLASS_10\"," +
                "\"degreeTitle\":\"" + degree + "\"," +
                "\"institutionName\":\"" + institution + "\"," +
                "\"boardOrUniversity\":\"CBSE\"," +
                "\"fieldOfStudy\":\"General\"," +
                "\"startYear\":" + start + "," +
                "\"completionYear\":" + completion + "," +
                "\"status\":\"COMPLETED\"," +
                "\"percentage\":92.5" +
                "}";
    }

    private long createQualification(String token, Long studentId, String body) throws Exception {
        String json = mockMvc.perform(post("/api/students/" + studentId + "/educational-qualifications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return extractId(json);
    }

    @Test
    void multipleQualificationsIndependentOfSemestersAndUnknownScoresRemainNull() throws Exception {
        String collegeToken = login("collegea@test.com", "password");

        long class10 = createQualification(collegeToken, studentA.getId(), qualifiedBody("Class 10", "School One", 2016, 2017));
        String class12Body = "{\"qualificationType\":\"CLASS_12\",\"degreeTitle\":\"Class 12\"," +
                "\"institutionName\":\"School One\",\"boardOrUniversity\":\"CBSE\",\"fieldOfStudy\":\"Science\"," +
                "\"startYear\":2017,\"completionYear\":2019,\"status\":\"COMPLETED\"}";
        long class12 = createQualification(collegeToken, studentA.getId(), class12Body);
        String ongoingDegree = "{\"qualificationType\":\"UNDERGRADUATE\",\"degreeTitle\":\"BTech\"," +
                "\"institutionName\":\"College A\",\"fieldOfStudy\":\"CSE\",\"startYear\":2019," +
                "\"status\":\"IN_PROGRESS\"}";
        long degree = createQualification(collegeToken, studentA.getId(), ongoingDegree);
        assertNotEquals(class10, class12);
        assertNotEquals(class12, degree);

        mockMvc.perform(get("/api/students/" + studentA.getId() + "/educational-qualifications")
                        .header("Authorization", "Bearer " + login("alice@test.com", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].qualificationType").value("CLASS_10"))
                .andExpect(jsonPath("$[0].startYear").value(2016))
                .andExpect(jsonPath("$[2].qualificationType").value("UNDERGRADUATE"))
                .andExpect(jsonPath("$[2].completionYear").value(nullValue()))
                .andExpect(jsonPath("$[2].percentage").value(nullValue()))
                .andExpect(jsonPath("$[2].cgpa").value(nullValue()))
                .andExpect(jsonPath("$[0].semester").doesNotExist());

        // Creating qualifications never rewrites the student's authoritative CGPA.
        assertEquals(8.5, studentRepository.findById(studentA.getId()).orElseThrow().getCgpa());
    }

    @Test
    void collegeCanCreateUpdateAndDeleteQualification() throws Exception {
        String collegeToken = login("collegea@test.com", "password");
        long id = createQualification(collegeToken, studentA.getId(), qualifiedBody("Class 10", "School One", 2016, 2017));

        String updateBody = "{\"qualificationType\":\"CLASS_10\",\"degreeTitle\":\"Class 10 (Revised)\"," +
                "\"institutionName\":\"School Two\",\"boardOrUniversity\":\"ICSE\",\"fieldOfStudy\":\"General\"," +
                "\"startYear\":2015,\"completionYear\":2017,\"status\":\"COMPLETED\"," +
                "\"percentage\":88.0,\"description\":\"Updated details\"}";
        mockMvc.perform(put("/api/students/" + studentA.getId() + "/educational-qualifications/" + id)
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON).content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.degreeTitle").value("Class 10 (Revised)"))
                .andExpect(jsonPath("$.institutionName").value("School Two"))
                .andExpect(jsonPath("$.description").value("Updated details"))
                .andExpect(jsonPath("$.verificationStatus").value("UNVERIFIED"));

        assertTrue(qualificationRepository.findById(id).isPresent());

        mockMvc.perform(delete("/api/students/" + studentA.getId() + "/educational-qualifications/" + id)
                        .header("Authorization", "Bearer " + collegeToken))
                .andExpect(status().isOk());
        assertTrue(qualificationRepository.findById(id).isEmpty());
    }

    @Test
    void verificationLifecycleOwnershipAndMetadataRules() throws Exception {
        String collegeToken = login("collegea@test.com", "password");
        String otherCollegeToken = login("collegeb@test.com", "password");
        String studentToken = login("alice@test.com", "password");
        long id = createQualification(collegeToken, studentA.getId(), qualifiedBody("Class 10", "School One", 2016, 2017));

        // Client-supplied verification metadata is never trusted.
        String forged = "{\"qualificationType\":\"CLASS_12\",\"degreeTitle\":\"Class 12\"," +
                "\"institutionName\":\"School One\",\"status\":\"COMPLETED\",\"startYear\":2017,\"completionYear\":2019," +
                "\"verificationStatus\":\"VERIFIED\",\"verifiedByCollegeId\":" + collegeA.getId() + "}";
        mockMvc.perform(post("/api/students/" + studentA.getId() + "/educational-qualifications")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON).content(forged))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificationStatus").value("UNVERIFIED"))
                .andExpect(jsonPath("$.verifiedByCollegeId").value(nullValue()))
                .andExpect(jsonPath("$.verifiedAt").value(nullValue()));

        // Only owning college can verify.
        mockMvc.perform(post("/api/students/" + studentA.getId() + "/educational-qualifications/" + id + "/verification")
                        .header("Authorization", "Bearer " + otherCollegeToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"VERIFIED\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/students/" + studentA.getId() + "/educational-qualifications/" + id + "/verification")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"VERIFIED\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/students/" + studentA.getId() + "/educational-qualifications/" + id + "/verification")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"VERIFIED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificationStatus").value("VERIFIED"))
                .andExpect(jsonPath("$.verifiedByCollegeId").value(collegeA.getId().intValue()))
                .andExpect(jsonPath("$.verifiedAt").value(notNullValue()));

        // Unchanged re-save preserves verification.
        mockMvc.perform(put("/api/students/" + studentA.getId() + "/educational-qualifications/" + id)
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON).content(qualifiedBody("Class 10", "School One", 2016, 2017)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificationStatus").value("VERIFIED"))
                .andExpect(jsonPath("$.verifiedByCollegeId").value(collegeA.getId().intValue()));

        // Material change invalidates verification and clears metadata.
        String changed = qualifiedBody("Class 10", "School One", 2016, 2017).replace("92.5", "93.0");
        mockMvc.perform(put("/api/students/" + studentA.getId() + "/educational-qualifications/" + id)
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON).content(changed))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificationStatus").value("UNVERIFIED"))
                .andExpect(jsonPath("$.verifiedByCollegeId").value(nullValue()))
                .andExpect(jsonPath("$.verifiedAt").value(nullValue()));

        // REJECTED records no verifier metadata and clears stale metadata.
        mockMvc.perform(post("/api/students/" + studentA.getId() + "/educational-qualifications/" + id + "/verification")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"VERIFIED\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/students/" + studentA.getId() + "/educational-qualifications/" + id + "/verification")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"REJECTED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificationStatus").value("REJECTED"))
                .andExpect(jsonPath("$.verifiedByCollegeId").value(nullValue()))
                .andExpect(jsonPath("$.verifiedAt").value(nullValue()));

        mockMvc.perform(post("/api/students/" + studentA.getId() + "/educational-qualifications/" + id + "/verification")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"BOGUS\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void authorizationRestrictsCrossStudentCrossCollegeCompanyAndAdmin() throws Exception {
        String collegeAToken = login("collegea@test.com", "password");
        String collegeBToken = login("collegeb@test.com", "password");
        String studentAToken = login("alice@test.com", "password");
        String studentBToken = login("bob@test.com", "password");
        String companyToken = login("companya@test.com", "password");
        Admin admin = new Admin();
        admin.setEmail("admin@test.com");
        admin.setPassword(passwordEncoder.encode("password"));
        admin.setName("Admin");
        adminRepository.save(admin);
        String adminToken = login("admin@test.com", "password");

        long id = createQualification(collegeAToken, studentA.getId(), qualifiedBody("Class 10", "School One", 2016, 2017));

        // Student can read own, not another student's.
        mockMvc.perform(get("/api/students/" + studentA.getId() + "/educational-qualifications")
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
        mockMvc.perform(get("/api/students/" + studentA.getId() + "/educational-qualifications")
                        .header("Authorization", "Bearer " + studentBToken))
                .andExpect(status().isForbidden());

        // Other college cannot read, modify, delete, verify or create under studentA.
        mockMvc.perform(get("/api/students/" + studentA.getId() + "/educational-qualifications")
                        .header("Authorization", "Bearer " + collegeBToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/students/" + studentA.getId() + "/educational-qualifications")
                        .header("Authorization", "Bearer " + collegeBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(qualifiedBody("Class 12", "School Two", 2017, 2019)))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/students/" + studentA.getId() + "/educational-qualifications/" + id)
                        .header("Authorization", "Bearer " + collegeBToken)
                        .contentType(MediaType.APPLICATION_JSON).content(qualifiedBody("Hacked", "School One", 2016, 2017)))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/students/" + studentA.getId() + "/educational-qualifications/" + id)
                        .header("Authorization", "Bearer " + collegeBToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/students/" + studentA.getId() + "/educational-qualifications/" + id + "/verification")
                        .header("Authorization", "Bearer " + collegeBToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"VERIFIED\"}"))
                .andExpect(status().isForbidden());

        // Student cannot modify, delete or verify.
        mockMvc.perform(post("/api/students/" + studentA.getId() + "/educational-qualifications")
                        .header("Authorization", "Bearer " + studentAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(qualifiedBody("Class 12", "School Two", 2017, 2019)))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/students/" + studentA.getId() + "/educational-qualifications/" + id)
                        .header("Authorization", "Bearer " + studentAToken)
                        .contentType(MediaType.APPLICATION_JSON).content(qualifiedBody("Hacked", "School One", 2016, 2017)))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/students/" + studentA.getId() + "/educational-qualifications/" + id)
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/students/" + studentA.getId() + "/educational-qualifications/" + id + "/verification")
                        .header("Authorization", "Bearer " + studentAToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"VERIFIED\"}"))
                .andExpect(status().isForbidden());

        // Company and admin have no access through these endpoints.
        for (String token : new String[]{companyToken, adminToken}) {
            mockMvc.perform(get("/api/students/" + studentA.getId() + "/educational-qualifications")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/students/" + studentA.getId() + "/educational-qualifications")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(qualifiedBody("Class 12", "School Two", 2017, 2019)))
                    .andExpect(status().isForbidden());
            mockMvc.perform(put("/api/students/" + studentA.getId() + "/educational-qualifications/" + id)
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(qualifiedBody("Hacked", "School One", 2016, 2017)))
                    .andExpect(status().isForbidden());
            mockMvc.perform(delete("/api/students/" + studentA.getId() + "/educational-qualifications/" + id)
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/students/" + studentA.getId() + "/educational-qualifications/" + id + "/verification")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"VERIFIED\"}"))
                    .andExpect(status().isForbidden());
        }

        // Owning college retains control; qualification untouched by denied calls.
        assertEquals("Class 10", qualificationRepository.findById(id).orElseThrow().getDegreeTitle());
    }

    @Test
    void invalidAcademicValuesAreRejectedWithoutPartialPersistence() throws Exception {
        String collegeToken = login("collegea@test.com", "password");

        String[] invalidBodies = {
                qualifiedBody("Class 10", "School One", 2016, 2017).replace("92.5", "100.01"),
                qualifiedBody("Class 10", "School One", 2016, 2017).replace("92.5", "-1"),
                qualifiedBody("Class 11", "School One", 2018, 2017),
                qualifiedBody("Class 12", "School One", 1949, 2017),
                "{\"qualificationType\":\"CLASS_10\",\"degreeTitle\":\"X\",\"institutionName\":\"S\"," +
                        "\"status\":\"COMPLETED\",\"startYear\":2016,\"completionYear\":2017,\"cgpa\":11.5}",
                "{\"qualificationType\":\"CLASS_10\",\"degreeTitle\":\"X\",\"institutionName\":\"S\"," +
                        "\"status\":\"COMPLETED\",\"startYear\":2016,\"completionYear\":2017,\"cgpa\":9.5,\"maxCgpa\":8.0}",
                "{\"qualificationType\":\"CLASS_10\",\"degreeTitle\":\"X\",\"institutionName\":\"S\"," +
                        "\"status\":\"COMPLETED\",\"startYear\":2016,\"completionYear\":2017,\"cgpa\":-1,\"maxCgpa\":10}",
                "{\"qualificationType\":\"CLASS_10\",\"degreeTitle\":\"X\",\"institutionName\":\"S\"," +
                        "\"status\":\"COMPLETED\",\"startYear\":2016,\"completionYear\":2017,\"cgpa\":5,\"maxCgpa\":0}",
                "{\"qualificationType\":\"CLASS_10\",\"institutionName\":\"S\"," +
                        "\"status\":\"COMPLETED\",\"startYear\":2016,\"completionYear\":2017}",
                "{\"qualificationType\":\"CLASS_10\",\"degreeTitle\":\"X\"," +
                        "\"status\":\"COMPLETED\",\"startYear\":2016,\"completionYear\":2017}"
        };

        for (String body : invalidBodies) {
            mockMvc.perform(post("/api/students/" + studentA.getId() + "/educational-qualifications")
                            .header("Authorization", "Bearer " + collegeToken)
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        assertEquals(0, qualificationRepository.findByStudentId(studentA.getId()).size());
    }

    @Test
    void cgpaWithinDeclaredGradingScaleIsAcceptedAndOngoingWithoutCompletionYearAllowed() throws Exception {
        String collegeToken = login("collegea@test.com", "password");
        String body = "{\"qualificationType\":\"UNDERGRADUATE\",\"degreeTitle\":\"BTech\"," +
                "\"institutionName\":\"College A\",\"fieldOfStudy\":\"CSE\",\"startYear\":2022," +
                "\"status\":\"IN_PROGRESS\",\"cgpa\":8.75,\"maxCgpa\":10.0}";
        mockMvc.perform(post("/api/students/" + studentA.getId() + "/educational-qualifications")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completionYear").value(nullValue()))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.cgpa").value(8.75))
                .andExpect(jsonPath("$.maxCgpa").value(10.0));
    }

    @Test
    void duplicateQualificationsArePreventedButLegitimateMultipleDegreesAllowed() throws Exception {
        String collegeToken = login("collegea@test.com", "password");
        createQualification(collegeToken, studentA.getId(), qualifiedBody("Class 10", "School One", 2016, 2017));

        // Identical qualification with case/whitespace variations conflicts.
        String sameVariation = "{\"qualificationType\":\"CLASS_10\",\"degreeTitle\":\"  class  10 \"," +
                "\"institutionName\":\"school one\",\"boardOrUniversity\":\"CBSE\",\"fieldOfStudy\":\"general\"," +
                "\"startYear\":2016,\"completionYear\":2017,\"status\":\"COMPLETED\",\"percentage\":92.5}";
        mockMvc.perform(post("/api/students/" + studentA.getId() + "/educational-qualifications")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON).content(sameVariation))
                .andExpect(status().isConflict());

        // Different degree title, field or year is legitimate.
        createQualification(collegeToken, studentA.getId(), qualifiedBody("Class 10 Advanced", "School One", 2016, 2017));
        createQualification(collegeToken, studentA.getId(), qualifiedBody("Class 10", "School One", 2016, 2018));

        // Same qualification for a different student is allowed.
        createQualification(login("collegeb@test.com", "password"), studentB.getId(),
                qualifiedBody("Class 10", "School One", 2016, 2017));

        assertEquals(3, qualificationRepository.findByStudentId(studentA.getId()).size());
        assertEquals(1, qualificationRepository.findByStudentId(studentB.getId()).size());
    }

    @Test
    void entityLifecycleNormalizesVerificationMetadataOnInsertAndUpdate() {
        EducationalQualification q = new EducationalQualification();
        q.setStudent(studentA);
        q.setQualificationType(QualificationType.DIPLOMA);
        q.setDegreeTitle("Diploma");
        q.setInstitutionName("Polytechnic");
        q.setStatus(EducationStatus.COMPLETED);
        q.setVerificationStatus(null);
        q.setVerifiedByCollegeId(collegeA.getId());
        q.setVerifiedAt(LocalDateTime.now());
        EducationalQualification saved = qualificationRepository.saveAndFlush(q);

        assertEquals("UNVERIFIED", saved.getVerificationStatus());
        assertNull(saved.getVerifiedByCollegeId());
        assertNull(saved.getVerifiedAt());

        saved.setVerificationStatus("VERIFIED");
        saved.setVerifiedByCollegeId(collegeA.getId());
        saved.setVerifiedAt(LocalDateTime.now());
        EducationalQualification verified = qualificationRepository.saveAndFlush(saved);
        assertEquals("VERIFIED", verified.getVerificationStatus());
        assertEquals(collegeA.getId(), verified.getVerifiedByCollegeId());
        assertNotNull(verified.getVerifiedAt());

        verified.setVerificationStatus("REJECTED");
        EducationalQualification rejected = qualificationRepository.saveAndFlush(verified);
        assertEquals("REJECTED", rejected.getVerificationStatus());
        assertNull(rejected.getVerifiedByCollegeId());
        assertNull(rejected.getVerifiedAt());
        assertNull(rejected.getCgpa());
        assertNull(rejected.getPercentage());
        assertNotNull(rejected.getCreatedAt());
        assertNotNull(rejected.getUpdatedAt());
    }

    @Test
    void profileUrlValidationAllowsFragmentsQueriesAndRejectsUnsafeValues() throws Exception {
        String studentToken = login("alice@test.com", "password");

        mockMvc.perform(put("/api/students/" + studentA.getId() + "/profile")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"linkedinProfile\":\"https://linkedin.com/in/alice?view=public#experience\"," +
                                "\"githubProfile\":\"http://github.com/alice/repo?tab=readme#top\"," +
                                "\"portfolioUrl\":\"https://alice.dev:8443/portfolio?lang=en#projects\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.linkedinProfile").value("https://linkedin.com/in/alice?view=public#experience"))
                .andExpect(jsonPath("$.githubProfile").value("http://github.com/alice/repo?tab=readme#top"))
                .andExpect(jsonPath("$.portfolioUrl").value("https://alice.dev:8443/portfolio?lang=en#projects"));

        String[] unsafe = {
                "https://user:pass@linkedin.com/in/alice",
                "https://user@linkedin.com/in/alice",
                "javascript:alert(1)",
                "data:text/html,<script>alert(1)</script>",
                "file:///etc/passwd",
                "ftp://files.example.com/cv.pdf",
                "http://",
                "https://",
                "http://exa mple.com",
                "linkedin.com/in/alice",
                "/relative/path",
                "mailto:alice@example.com"
        };

        for (String value : unsafe) {
            String body = "{\"portfolioUrl\":\"" + value.replace("\"", "\\\"") + "\"}";
            mockMvc.perform(put("/api/students/" + studentA.getId() + "/profile")
                            .header("Authorization", "Bearer " + studentToken)
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }

        // Existing valid links remain unchanged after rejected updates.
        Student persisted = studentRepository.findById(studentA.getId()).orElseThrow();
        assertEquals("https://alice.dev:8443/portfolio?lang=en#projects", persisted.getPortfolioUrl());
    }

    @Test
    void profilePutClearsOptionalFieldsAndPreservesProtectedDataAndAvailability() throws Exception {
        String studentToken = login("alice@test.com", "password");

        mockMvc.perform(put("/api/students/" + studentA.getId() + "/profile")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"headline\":\"Engineer\",\"preferredWorkMode\":\"REMOTE\"," +
                                "\"preferredEmploymentType\":\"FULL_TIME\"," +
                                "\"placementAvailabilityStart\":\"2000-01-01T00:00:00\"," +
                                "\"preferredWorkSchedule\":\"Evenings\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.headline").value("Engineer"))
                .andExpect(jsonPath("$.placementAvailabilityStart").value("2000-01-01T00:00:00"))
                .andExpect(jsonPath("$.preferredWorkMode").value("REMOTE"));

        // Clear all optional fields with null/blank and include attempts to alter protected fields.
        String clearAndTamper = "{\"fullName\":\"   \",\"headline\":null,\"careerObjective\":\"  \"," +
                "\"contactEmail\":null,\"linkedinProfile\":\"\",\"githubProfile\":null,\"portfolioUrl\":\"  \"," +
                "\"preferredJobRoles\":null,\"preferredLocations\":\"\",\"preferredWorkMode\":null," +
                "\"preferredEmploymentType\":null,\"placementAvailabilityStart\":null,\"preferredWorkSchedule\":null," +
                "\"email\":\"hacked@test.com\",\"password\":\"hacked\",\"collegeId\":999," +
                "\"cgpa\":1.0,\"branch\":\"Hacked\",\"graduationYear\":1999,\"enrollmentNumber\":\"HACK\"," +
                "\"qualifications\":\"Hacked\",\"academicVerificationStatus\":\"REJECTED\"}";
        mockMvc.perform(put("/api/students/" + studentA.getId() + "/profile")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON).content(clearAndTamper))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice"))
                .andExpect(jsonPath("$.headline").value(nullValue()))
                .andExpect(jsonPath("$.careerObjective").value(nullValue()))
                .andExpect(jsonPath("$.contactEmail").value(nullValue()))
                .andExpect(jsonPath("$.linkedinProfile").value(nullValue()))
                .andExpect(jsonPath("$.githubProfile").value(nullValue()))
                .andExpect(jsonPath("$.portfolioUrl").value(nullValue()))
                .andExpect(jsonPath("$.preferredJobRoles").value(nullValue()))
                .andExpect(jsonPath("$.preferredLocations").value(nullValue()))
                .andExpect(jsonPath("$.preferredWorkMode").value(nullValue()))
                .andExpect(jsonPath("$.preferredEmploymentType").value(nullValue()))
                .andExpect(jsonPath("$.placementAvailabilityStart").value(nullValue()))
                .andExpect(jsonPath("$.preferredWorkSchedule").value(nullValue()));

        Student persisted = studentRepository.findById(studentA.getId()).orElseThrow();
        assertEquals("Alice", persisted.getName());
        assertEquals("alice@test.com", persisted.getEmail());
        assertTrue(passwordEncoder.matches("password", persisted.getPassword()));
        assertEquals(collegeA.getId(), persisted.getCollege().getId());
        assertEquals(8.5, persisted.getCgpa());
        assertEquals("CSE", persisted.getBranch());
        assertEquals(2026, persisted.getGraduationYear());
        assertNull(persisted.getEnrollmentNumber());
        assertEquals("BTech", persisted.getQualifications());
        assertEquals("UNVERIFIED", persisted.getAcademicVerificationStatus());
    }

    @Test
    void qualificationResponseIncludesServerGeneratedAuditTimestamps() throws Exception {
        String collegeToken = login("collegea@test.com", "password");
        String json = mockMvc.perform(post("/api/students/" + studentA.getId() + "/educational-qualifications")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(qualifiedBody("Class 10", "School One", 2016, 2017)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificationStatus").value("UNVERIFIED"))
                .andExpect(jsonPath("$.verifiedByCollegeId").value(nullValue()))
                .andExpect(jsonPath("$.verifiedAt").value(nullValue()))
                .andExpect(jsonPath("$.createdAt").value(notNullValue()))
                .andExpect(jsonPath("$.updatedAt").value(notNullValue()))
                .andReturn().getResponse().getContentAsString();
        assertFalse(json.isBlank());
    }
        @Test
    void duplicateQualificationsWithNullableIdentityFieldsAreRejected()
            throws Exception {

        String token = login("collegea@test.com", "password");

        String body = """
                {
                    "qualificationType": "UNDERGRADUATE",
                    "degreeTitle": "BTech",
                    "institutionName": "College A",
                    "status": "IN_PROGRESS"
                }
                """;

        long id = createQualification(token, studentA.getId(), body);

        String fingerprint = qualificationRepository.findById(id)
                .orElseThrow().getQualificationFingerprint();

        assertNotNull(fingerprint);
        assertTrue(fingerprint.matches("[0-9a-f]{64}"));

        mockMvc.perform(post("/api/students/" + studentA.getId()
                        + "/educational-qualifications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict());

        assertEquals(1,
                qualificationRepository.findByStudentId(
                        studentA.getId()).size());
    }

    @Test
    void updateRejectsDuplicatesAndRecalculatesFingerprint()
            throws Exception {

        String token = login("collegea@test.com", "password");

        String firstBody =
                qualifiedBody("Class 10", "School One", 2016, 2017);

        String secondBody =
                qualifiedBody("Class 10 Advanced", "School One", 2016, 2017);

        long firstId =
                createQualification(token, studentA.getId(), firstBody);

        long secondId =
                createQualification(token, studentA.getId(), secondBody);

        String endpoint = "/api/students/" + studentA.getId()
                + "/educational-qualifications/" + secondId;

        String originalFingerprint = qualificationRepository
                .findById(secondId).orElseThrow()
                .getQualificationFingerprint();

        // Updating a record with its own identity must succeed.
        mockMvc.perform(put(endpoint)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(secondBody))
                .andExpect(status().isOk());

        // Updating it to another record's identity must fail.
        mockMvc.perform(put(endpoint)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(firstBody))
                .andExpect(status().isConflict());

        EducationalQualification unchanged =
                qualificationRepository.findById(secondId).orElseThrow();

        assertEquals("Class 10 Advanced", unchanged.getDegreeTitle());
        assertEquals(originalFingerprint,
                unchanged.getQualificationFingerprint());

        // Updating to a new identity must generate a new fingerprint.
        String revisedBody =
                qualifiedBody("Class 10 Revised", "School One", 2016, 2017);

        mockMvc.perform(put(endpoint)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(revisedBody))
                .andExpect(status().isOk());

        EducationalQualification revised =
                qualificationRepository.findById(secondId).orElseThrow();

        assertNotEquals(originalFingerprint,
                revised.getQualificationFingerprint());

        assertEquals(revised.computeFingerprint(),
                revised.getQualificationFingerprint());

        // The previous identity is now available again.
        createQualification(token, studentA.getId(), secondBody);

        assertTrue(qualificationRepository.findById(firstId).isPresent());

        assertEquals(3, qualificationRepository
                .findByStudentId(studentA.getId()).size());
    }

    @Test
    void fingerprintEncodingPreventsDelimiterAmbiguity()
            throws Exception {

        String token = login("collegea@test.com", "password");

        long firstId = createQualification(token, studentA.getId(),
                qualifiedBody("A|B", "C", 2016, 2017));

        long secondId = createQualification(token, studentA.getId(),
                qualifiedBody("A", "B|C", 2016, 2017));

        String firstFingerprint = qualificationRepository
                .findById(firstId).orElseThrow()
                .getQualificationFingerprint();

        String secondFingerprint = qualificationRepository
                .findById(secondId).orElseThrow()
                .getQualificationFingerprint();

        assertNotEquals(firstFingerprint, secondFingerprint);

        assertEquals(2, qualificationRepository
                .findByStudentId(studentA.getId()).size());
    }

    @Test
    void databaseEnforcesStudentScopedFingerprintUniqueness() {

        EducationalQualification first =
                new EducationalQualification();

        first.setStudent(studentA);
        first.setQualificationType(QualificationType.DIPLOMA);
        first.setDegreeTitle("Diploma");
        first.setInstitutionName("Polytechnic");
        first.setStatus(EducationStatus.COMPLETED);
        first.setCompletionYear(2020);

        qualificationRepository.saveAndFlush(first);

        EducationalQualification duplicate =
                new EducationalQualification();

        duplicate.setStudent(studentA);
        duplicate.setQualificationType(QualificationType.DIPLOMA);
        duplicate.setDegreeTitle("  diploma  ");
        duplicate.setInstitutionName("polytechnic");
        duplicate.setStatus(EducationStatus.COMPLETED);
        duplicate.setCompletionYear(2020);

        assertThrows(
                org.springframework.dao.DataIntegrityViolationException.class,
                () -> qualificationRepository.saveAndFlush(duplicate));

        EducationalQualification otherStudent =
                new EducationalQualification();

        otherStudent.setStudent(studentB);
        otherStudent.setQualificationType(QualificationType.DIPLOMA);
        otherStudent.setDegreeTitle("Diploma");
        otherStudent.setInstitutionName("Polytechnic");
        otherStudent.setStatus(EducationStatus.COMPLETED);
        otherStudent.setCompletionYear(2020);

        EducationalQualification saved =
                qualificationRepository.saveAndFlush(otherStudent);

        assertNotNull(saved.getId());

        assertEquals(first.getQualificationFingerprint(),
                saved.getQualificationFingerprint());

        assertEquals(1, qualificationRepository
                .findByStudentId(studentA.getId()).size());

        assertEquals(1, qualificationRepository
                .findByStudentId(studentB.getId()).size());
    }

    @Test
    void qualificationTimelineEnforcesStatusSpecificRules()
            throws Exception {

        String token = login("collegea@test.com", "password");

        int currentYear = java.time.LocalDate.now().getYear();

        String base = """
                {
                    "qualificationType": "UNDERGRADUATE",
                    "degreeTitle": "BTech",
                    "institutionName": "College A",
                """;

        String[] invalidBodies = {
                base + "\"status\":\"COMPLETED\"}",

                base + "\"status\":\"COMPLETED\",\"completionYear\":"
                        + (currentYear + 1) + "}",

                base + "\"status\":\"IN_PROGRESS\",\"startYear\":"
                        + (currentYear + 1) + "}",

                base + "\"status\":\"DISCONTINUED\",\"completionYear\":"
                        + (currentYear + 1) + "}"
        };

        String endpoint = "/api/students/" + studentA.getId()
                + "/educational-qualifications";

        for (String body : invalidBodies) {
            mockMvc.perform(post(endpoint)
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest());
        }

        assertTrue(qualificationRepository
                .findByStudentId(studentA.getId()).isEmpty());

        String ongoing = base
                + "\"status\":\"IN_PROGRESS\",\"startYear\":"
                + currentYear + ",\"completionYear\":"
                + (currentYear + 4) + "}";

        createQualification(token, studentA.getId(), ongoing);

        String discontinued =
                base + "\"status\":\"DISCONTINUED\"}";

        createQualification(token, studentA.getId(), discontinued);

        assertEquals(2, qualificationRepository
                .findByStudentId(studentA.getId()).size());
    }

    @Test
    void rawNumericValidationRejectsOverflowBeforeRounding()
            throws Exception {

        String token = login("collegea@test.com", "password");

        String base = """
                {
                    "qualificationType": "UNDERGRADUATE",
                    "degreeTitle": "BTech",
                    "institutionName": "College A",
                    "status": "COMPLETED",
                    "completionYear": 2024,
                """;

        String[] invalidBodies = {
                base + "\"cgpa\":1000,\"maxCgpa\":1000}",
                base + "\"cgpa\":8,\"maxCgpa\":1000}",
                base + "\"cgpa\":8.004,\"maxCgpa\":8.001}",
                base + "\"cgpa\":10.004}",
                base + "\"cgpa\":-0.001}",
                base + "\"percentage\":100.001}",
                base + "\"percentage\":-0.001}",
                base + "\"maxCgpa\":0.001}",
                base + "\"maxCgpa\":999.991}"
        };

        String endpoint = "/api/students/" + studentA.getId()
                + "/educational-qualifications";

        for (String body : invalidBodies) {
            mockMvc.perform(post(endpoint)
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest());
        }

        assertTrue(qualificationRepository
                .findByStudentId(studentA.getId()).isEmpty());

        mockMvc.perform(post(endpoint)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(base + "\"cgpa\":8.756,\"maxCgpa\":10}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cgpa").value(8.76));

        assertEquals(1, qualificationRepository
                .findByStudentId(studentA.getId()).size());
    }



    private String login(String email, String password) throws Exception {
        String body = "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String marker = "\"token\":\"";
        int start = response.indexOf(marker) + marker.length();
        int end = response.indexOf('"', start);
        return response.substring(start, end);
    }

    private long extractId(String json) {
        String marker = "\"id\":";
        int start = json.indexOf(marker) + marker.length();
        int end = start;
        while (end < json.length() && Character.isDigit(json.charAt(end))) end++;
        return Long.parseLong(json.substring(start, end));
    }

    private College saveCollege(String name, String email) {
        College c = new College();
        c.setName(name);
        c.setEmail(email);
        c.setPassword(passwordEncoder.encode("password"));
        c.setStatus(ApprovalStatus.APPROVED);
        return collegeRepository.save(c);
    }

    private Company saveCompany(String name, String email) {
        Company c = new Company();
        c.setName(name);
        c.setEmail(email);
        c.setPassword(passwordEncoder.encode("password"));
        c.setStatus(ApprovalStatus.APPROVED);
        return companyRepository.save(c);
    }

    private Student saveStudent(String name, String email, College college, Double cgpa) {
        Student s = new Student();
        s.setName(name);
        s.setEmail(email);
        s.setPassword(passwordEncoder.encode("password"));
        s.setCollege(college);
        s.setCgpa(cgpa);
        s.setSkills("Java");
        s.setBranch("CSE");
        s.setGraduationYear(2026);
        s.setActiveBacklogs(0);
        s.setQualifications("BTech");
        return studentRepository.save(s);
    }
}
