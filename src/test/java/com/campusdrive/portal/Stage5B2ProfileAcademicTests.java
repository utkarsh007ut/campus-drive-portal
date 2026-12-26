package com.campusdrive.portal;

import com.campusdrive.portal.entity.*;
import com.campusdrive.portal.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class Stage5B2ProfileAcademicTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private CollegeRepository collegeRepository;
    @Autowired private CompanyRepository companyRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private AcademicRecordRepository academicRecordRepository;
    @Autowired private CampusDriveRepository campusDriveRepository;
    @Autowired private JobRepository jobRepository;
    @Autowired private ApplicationRepository applicationRepository;
    @Autowired private AdminRepository adminRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;

    private College collegeA;
    private College collegeB;
    private Company companyA;
    private Student studentA;
    private Student studentB;
    private CampusDrive driveA;

    @BeforeEach
    void setUp() {
        applicationRepository.deleteAll();
        jobRepository.deleteAll();
        campusDriveRepository.deleteAll();
        academicRecordRepository.deleteAll();
        studentRepository.deleteAll();
        collegeRepository.deleteAll();
        companyRepository.deleteAll();
        adminRepository.deleteAll();

        collegeA = saveCollege("College A", "collegea@test.com");
        collegeB = saveCollege("College B", "collegeb@test.com");
        companyA = saveCompany("Company A", "companya@test.com");
        studentA = saveStudent("Alice", "alice@test.com", collegeA, 8.5, "Java", "CSE", 2026, 0, "BTech");
        studentB = saveStudent("Bob", "bob@test.com", collegeB, 7.0, "Java", "ECE", 2026, 0, "BTech");
        driveA = saveDrive(companyA, collegeA, DriveStatus.ACCEPTED);
    }

    @Test
    void studentUpdatesProfessionalProfileWithValidationAndClearing() throws Exception {
        String token = login("alice@test.com", "password");
        String body = "{" +
                "\"fullName\":\"Alice Updated\"," +
                "\"headline\":\"Backend Engineer\"," +
                "\"careerObjective\":\"Build reliable systems\"," +
                "\"contactEmail\":\"alice.work@example.com\"," +
                "\"linkedinProfile\":\"https://linkedin.com/in/alice\"," +
                "\"githubProfile\":\"http://github.com/alice\"," +
                "\"portfolioUrl\":\"https://alice.dev\"," +
                "\"preferredJobRoles\":\"SDE,Backend\"," +
                "\"preferredLocations\":\"Bangalore\"," +
                "\"preferredWorkMode\":\"HYBRID\"," +
                "\"preferredEmploymentType\":\"FULL_TIME\"," +
                "\"placementAvailabilityStart\":\"2030-01-01T00:00:00\"," +
                "\"preferredWorkSchedule\":\"Flexible\"" +
                "}";

        mockMvc.perform(put("/api/students/" + studentA.getId() + "/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice Updated"))
                .andExpect(jsonPath("$.headline").value("Backend Engineer"))
                .andExpect(jsonPath("$.contactEmail").value("alice.work@example.com"))
                .andExpect(jsonPath("$.linkedinProfile").value("https://linkedin.com/in/alice"))
                .andExpect(jsonPath("$.preferredWorkMode").value("HYBRID"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.cgpa").value(8.5));

        Student persisted = studentRepository.findById(studentA.getId()).orElseThrow();
        assertEquals("alice@test.com", persisted.getEmail());
        assertEquals(collegeA.getId(), persisted.getCollege().getId());
        assertEquals("UNVERIFIED", persisted.getAcademicVerificationStatus());

        String clearBody = "{\"headline\":\"\",\"careerObjective\":\"\",\"linkedinProfile\":null,\"githubProfile\":\"  \",\"contactEmail\":null}";
        mockMvc.perform(put("/api/students/" + studentA.getId() + "/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(clearBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.headline").value(nullValue()))
                .andExpect(jsonPath("$.linkedinProfile").value(nullValue()))
                .andExpect(jsonPath("$.githubProfile").value(nullValue()))
                .andExpect(jsonPath("$.contactEmail").value(nullValue()))
                .andExpect(jsonPath("$.careerObjective").value(nullValue()));
    }

    @Test
    void studentCannotUseUnsafeUrlsOrInvalidEmailOrModifyAcademics() throws Exception {
        String token = login("alice@test.com", "password");

        mockMvc.perform(put("/api/students/" + studentA.getId() + "/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"portfolioUrl\":\"javascript:alert(1)\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/students/" + studentA.getId() + "/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"linkedinProfile\":\"ftp://linkedin.com/in/alice\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/students/" + studentA.getId() + "/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contactEmail\":\"not-an-email\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cgpa\":9.9}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-records")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"semester\":1,\"sgpa\":9.0}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void collegeManagesOwnAcademicProfileAndRecordsWithValidation() throws Exception {
        String collegeToken = login("collegea@test.com", "password");
        String otherCollegeToken = login("collegeb@test.com", "password");
        String profileBody = "{\"enrollmentNumber\":\"ENR-101\",\"branch\":\"CSE\",\"specialization\":\"AI\"," +
                "\"graduationYear\":2027,\"currentSemester\":6,\"cgpa\":8.9," +
                "\"activeBacklogs\":0,\"historicalBacklogs\":2,\"qualifications\":\"BTech\"," +
                "\"academicVerificationStatus\":\"VERIFIED\"}";

        // Client-supplied verification status is ignored during ordinary academic edits.
        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-profile")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enrollmentNumber").value("ENR-101"))
                .andExpect(jsonPath("$.specialization").value("AI"))
                .andExpect(jsonPath("$.currentSemester").value(6))
                .andExpect(jsonPath("$.historicalBacklogs").value(2))
                .andExpect(jsonPath("$.academicVerificationStatus").value("UNVERIFIED"));

        // Explicit verification action sets status, verifier and timestamp.
        mockMvc.perform(post("/api/students/" + studentA.getId() + "/academic-profile/verification")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"VERIFIED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.academicVerificationStatus").value("VERIFIED"))
                .andExpect(jsonPath("$.academicVerifiedByCollegeId").value(collegeA.getId().intValue()))
                .andExpect(jsonPath("$.academicVerifiedAt").value(notNullValue()));

        // Unchanged re-save preserves verification.
        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-profile")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.academicVerificationStatus").value("VERIFIED"))
                .andExpect(jsonPath("$.academicVerifiedByCollegeId").value(collegeA.getId().intValue()));

        // Material academic change invalidates verification and clears verifier metadata.
        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-profile")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileBody.replace("8.9", "9.1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cgpa").value(9.1))
                .andExpect(jsonPath("$.academicVerificationStatus").value("UNVERIFIED"))
                .andExpect(jsonPath("$.academicVerifiedByCollegeId").value(nullValue()))
                .andExpect(jsonPath("$.academicVerifiedAt").value(nullValue()));

        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-profile")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cgpa\":11.0}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-profile")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentSemester\":15}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-profile")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activeBacklogs\":-1}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-profile")
                        .header("Authorization", "Bearer " + otherCollegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cgpa\":9.5}"))
                .andExpect(status().isForbidden());

        String recordBody = "{\"semester\":3,\"academicYear\":2025,\"qualification\":\"BTech\"," +
                "\"institution\":\"College A\",\"sgpa\":8.8,\"cgpa\":8.6,\"percentage\":86.0," +
                "\"backlogs\":0,\"subjectsPassed\":6,\"subjectsTotal\":6," +
                "\"verificationStatus\":\"VERIFIED\"}";
        String recordJson = mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-records")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(recordBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.semester").value(3))
                .andExpect(jsonPath("$.academicYear").value(2025))
                .andExpect(jsonPath("$.institution").value("College A"))
                .andExpect(jsonPath("$.percentage").value(86.0))
                .andExpect(jsonPath("$.verificationStatus").value("UNVERIFIED"))
                .andReturn().getResponse().getContentAsString();
        long recordId = extractId(recordJson);

        mockMvc.perform(post("/api/students/" + studentA.getId() + "/academic-records/" + recordId + "/verification")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"VERIFIED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificationStatus").value("VERIFIED"))
                .andExpect(jsonPath("$.verifiedByCollegeId").value(collegeA.getId().intValue()))
                .andExpect(jsonPath("$.verifiedAt").value(notNullValue()));

        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-records")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(recordBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(recordId))
                .andExpect(jsonPath("$.verificationStatus").value("VERIFIED"))
                .andExpect(jsonPath("$.verifiedByCollegeId").value(collegeA.getId().intValue()));

        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-records")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"semester\":3,\"sgpa\":9.1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(recordId))
                .andExpect(jsonPath("$.sgpa").value(9.1))
                .andExpect(jsonPath("$.institution").value(nullValue()))
                .andExpect(jsonPath("$.verificationStatus").value("UNVERIFIED"))
                .andExpect(jsonPath("$.verifiedByCollegeId").value(nullValue()))
                .andExpect(jsonPath("$.verifiedAt").value(nullValue()));

        assertEquals(1, academicRecordRepository.findByStudentIdOrderBySemester(studentA.getId()).size());

        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-records")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"semester\":4,\"subjectsPassed\":8,\"subjectsTotal\":6}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-records")
                        .header("Authorization", "Bearer " + otherCollegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"semester\":4,\"sgpa\":9.0}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/students/" + studentA.getId() + "/academic-records")
                        .header("Authorization", "Bearer " + tokenForStudent()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].semester").value(3));

        mockMvc.perform(delete("/api/students/" + studentA.getId() + "/academic-records/" + recordId)
                        .header("Authorization", "Bearer " + collegeToken))
                .andExpect(status().isOk());
        assertTrue(academicRecordRepository.findById(recordId).isEmpty());
    }

    @Test
    void eligibleOnlyPaginationReportsFullEligibleTotal() throws Exception {
        String studentToken = login("alice@test.com", "password");
        CampusDrive driveB = saveDrive(companyA, collegeA, DriveStatus.ACCEPTED);
        CampusDrive driveC = saveDrive(companyA, collegeA, DriveStatus.ACCEPTED);
        saveJob(driveA, "Eligible Job 1", 6.0);
        saveJob(driveB, "Ineligible Job", 9.9);
        saveJob(driveC, "Eligible Job 2", 6.0);

        mockMvc.perform(get("/api/jobs/search")
                        .param("eligibleOnly", "true")
                        .param("page", "0")
                        .param("size", "1")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items", hasSize(1)));

        mockMvc.perform(get("/api/jobs/search")
                        .param("eligibleOnly", "true")
                        .param("page", "1")
                        .param("size", "1")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items", hasSize(1)));
    }

    @Test
    void studentCannotAccessOrModifyAnotherStudentsProfile() throws Exception {
        String bobToken = login("bob@test.com", "password");

        mockMvc.perform(get("/api/students/" + studentA.getId() + "/profile")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/students/" + studentA.getId() + "/profile")
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"headline\":\"Hacked\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/students/" + studentA.getId() + "/profile/completeness")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/students/" + studentA.getId() + "/academic-records")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void otherCollegeCannotVerifyStudentOrRecord() throws Exception {
        String collegeToken = login("collegea@test.com", "password");
        String otherCollegeToken = login("collegeb@test.com", "password");
        String recordJson = mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-records")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"semester\":1,\"sgpa\":8.0}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long recordId = extractId(recordJson);

        mockMvc.perform(post("/api/students/" + studentA.getId() + "/academic-profile/verification")
                        .header("Authorization", "Bearer " + otherCollegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"VERIFIED\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/students/" + studentA.getId() + "/academic-records/" + recordId + "/verification")
                        .header("Authorization", "Bearer " + otherCollegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"VERIFIED\"}"))
                .andExpect(status().isForbidden());

        assertEquals("UNVERIFIED", studentRepository.findById(studentA.getId()).orElseThrow().getAcademicVerificationStatus());
        assertEquals("UNVERIFIED", academicRecordRepository.findById(recordId).orElseThrow().getVerificationStatus());
        AcademicRecord untouched = academicRecordRepository.findById(recordId).orElseThrow();
        assertNull(untouched.getVerifiedByCollegeId());
        assertNull(untouched.getVerifiedAt());
    }

    @Test
    void studentCollegeAndCompanyCannotPerformVerification() throws Exception {
        String adminToken;
        Admin admin = new Admin();
        admin.setEmail("admin@test.com");
        admin.setPassword(passwordEncoder.encode("password"));
        admin.setName("Admin");
        adminRepository.save(admin);
        adminToken = login("admin@test.com", "password");
        String studentToken = login("alice@test.com", "password");
        String companyToken = login("companya@test.com", "password");

        for (String token : new String[]{studentToken, companyToken, adminToken}) {
            mockMvc.perform(post("/api/students/" + studentA.getId() + "/academic-profile/verification")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":\"VERIFIED\"}"))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void companyAndAdminCannotAccessRestrictedProfileEndpoints() throws Exception {
        Admin admin = new Admin();
        admin.setEmail("admin2@test.com");
        admin.setPassword(passwordEncoder.encode("password"));
        admin.setName("Admin");
        adminRepository.save(admin);
        String adminToken = login("admin2@test.com", "password");
        String companyToken = login("companya@test.com", "password");

        for (String token : new String[]{companyToken, adminToken}) {
            mockMvc.perform(get("/api/students/" + studentA.getId() + "/profile")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/students/" + studentA.getId() + "/profile/completeness")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/students/" + studentA.getId() + "/academic-records")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
            mockMvc.perform(put("/api/students/" + studentA.getId() + "/profile")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"headline\":\"X\"}"))
                    .andExpect(status().isForbidden());
            mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-profile")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"cgpa\":9.0}"))
                    .andExpect(status().isForbidden());
            mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-records")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"semester\":1}"))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void unauthorizedAcademicRecordDeletionIsRejected() throws Exception {
        String collegeToken = login("collegea@test.com", "password");
        String studentToken = login("alice@test.com", "password");
        String otherCollegeToken = login("collegeb@test.com", "password");
        String recordJson = mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-records")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"semester\":2,\"sgpa\":8.0}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long recordId = extractId(recordJson);

        mockMvc.perform(delete("/api/students/" + studentA.getId() + "/academic-records/" + recordId)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/students/" + studentA.getId() + "/academic-records/" + recordId)
                        .header("Authorization", "Bearer " + otherCollegeToken))
                .andExpect(status().isForbidden());
        assertTrue(academicRecordRepository.findById(recordId).isPresent());
    }

    @Test
    void duplicateEnrollmentNumberWithinSameCollegeRejectedIncludingCaseVariations() throws Exception {
        String collegeToken = login("collegea@test.com", "password");

        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-profile")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enrollmentNumber\":\"ENR-202\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enrollmentNumber").value("ENR-202"));

        Student studentC = saveStudent("Carol", "carol@test.com", collegeA, 7.5, "Java", "CSE", 2026, 0, "BTech");

        mockMvc.perform(put("/api/students/" + studentC.getId() + "/academic-profile")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enrollmentNumber\":\" enr-202 \"}"))
                .andExpect(status().isConflict());

        // Same student can re-save its own enrollment number (excluded from duplicate check).
        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-profile")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enrollmentNumber\":\"enr-202\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enrollmentNumber").value("ENR-202"));
    }

    @Test
    void identicalEnrollmentNumberAcrossDifferentCollegesIsAllowed() throws Exception {
        String collegeAToken = login("collegea@test.com", "password");
        String collegeBToken = login("collegeb@test.com", "password");

        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-profile")
                        .header("Authorization", "Bearer " + collegeAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enrollmentNumber\":\"ENR-303\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/students/" + studentB.getId() + "/academic-profile")
                        .header("Authorization", "Bearer " + collegeBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enrollmentNumber\":\"ENR-303\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enrollmentNumber").value("ENR-303"));
    }

    @Test
    void nullEnrollmentNumberRemainsSupported() throws Exception {
        String collegeToken = login("collegea@test.com", "password");

        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-profile")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enrollmentNumber\":null,\"cgpa\":8.4}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enrollmentNumber").value(nullValue()))
                .andExpect(jsonPath("$.cgpa").value(8.4));
        assertNull(studentRepository.findById(studentA.getId()).orElseThrow().getEnrollmentNumber());
    }

    @Test
    void unknownBacklogsRemainNullAndConfirmedZeroRemainsZero() throws Exception {
        String collegeToken = login("collegea@test.com", "password");

        // Record without backlogs -> unknown (null), not fabricated zero.
        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-records")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"semester\":1,\"sgpa\":8.0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.backlogs").value(nullValue()));
        AcademicRecord recordOne = academicRecordRepository.findByStudentIdAndSemester(studentA.getId(), 1).orElseThrow();
        assertNull(recordOne.getBacklogs());

        // Explicit backlogs: 0 -> confirmed zero.
        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-records")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"semester\":2,\"backlogs\":0,\"sgpa\":8.2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.backlogs").value(0));
        AcademicRecord recordTwo = academicRecordRepository.findByStudentIdAndSemester(studentA.getId(), 2).orElseThrow();
        assertEquals(0, recordTwo.getBacklogs());

        // Positive backlogs preserved.
        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-records")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"semester\":3,\"backlogs\":2,\"sgpa\":7.9}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.backlogs").value(2));

        // Negative rejected.
        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-records")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"semester\":4,\"backlogs\":-1}"))
                .andExpect(status().isBadRequest());
        assertTrue(academicRecordRepository.findByStudentIdAndSemester(studentA.getId(), 4).isEmpty());

        // Profile backlogs: null stays null, 0 stays 0.
        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-profile")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activeBacklogs\":0,\"historicalBacklogs\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeBacklogs").value(0))
                .andExpect(jsonPath("$.historicalBacklogs").value(nullValue()));
        Student persisted = studentRepository.findById(studentA.getId()).orElseThrow();
        assertEquals(0, persisted.getActiveBacklogs());
        assertNull(persisted.getHistoricalBacklogs());
    }

    @Test
    void invalidUpdatesDoNotPartiallyPersistChanges() throws Exception {
        String collegeToken = login("collegea@test.com", "password");
        Double originalCgpa = studentRepository.findById(studentA.getId()).orElseThrow().getCgpa();

        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-profile")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enrollmentNumber\":\"SHOULD-NOT-STICK\",\"specialization\":\"AI\",\"cgpa\":11.0}"))
                .andExpect(status().isBadRequest());
        Student afterInvalidProfile = studentRepository.findById(studentA.getId()).orElseThrow();
        assertNull(afterInvalidProfile.getEnrollmentNumber());
        assertNull(afterInvalidProfile.getSpecialization());
        assertEquals(originalCgpa, afterInvalidProfile.getCgpa());

        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-records")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"semester\":5,\"institution\":\"Should Not Stick\",\"subjectsPassed\":8,\"subjectsTotal\":6}"))
                .andExpect(status().isBadRequest());
        assertTrue(academicRecordRepository.findByStudentIdAndSemester(studentA.getId(), 5).isEmpty());
    }

    @Test
    void cgpaAndSgpaOfExactlyTenPersist() throws Exception {
        String collegeToken = login("collegea@test.com", "password");

        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-profile")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cgpa\":10.00}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cgpa").value(10.0));

        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-records")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"semester\":8,\"cgpa\":10.00,\"sgpa\":10.00}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cgpa").value(10.0))
                .andExpect(jsonPath("$.sgpa").value(10.0));
        AcademicRecord saved = academicRecordRepository.findByStudentIdAndSemester(studentA.getId(), 8).orElseThrow();
        assertEquals(0, new BigDecimal("10.00").compareTo(saved.getCgpa()));
        assertEquals(0, new BigDecimal("10.00").compareTo(saved.getSgpa()));
    }

    @Test
    void legacyLowercaseEnrollmentNumberDoesNotInvalidateVerificationOnNoOpSave() throws Exception {
        String collegeToken = login("collegea@test.com", "password");
        Student legacy = studentRepository.findById(studentA.getId()).orElseThrow();
        // Simulate a row persisted before normalization existed (lowercase enrollment, already VERIFIED).
        jdbcTemplate.update("update students set enrollment_number = ? where id = ?", "enr-101", legacy.getId());
        jdbcTemplate.update("update students set academic_verification_status = ?, academic_verified_by_college_id = ?, academic_verified_at = ? where id = ?",
                "VERIFIED", collegeA.getId(), LocalDateTime.now(), legacy.getId());

        // Full no-op re-save: same academic values, enrollment only differs in legacy lowercase storage.
        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-profile")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enrollmentNumber\":\"enr-101\",\"branch\":\"CSE\",\"graduationYear\":2026," +
                                "\"cgpa\":8.5,\"activeBacklogs\":0,\"qualifications\":\"BTech\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enrollmentNumber").value("ENR-101"))
                .andExpect(jsonPath("$.academicVerificationStatus").value("VERIFIED"))
                .andExpect(jsonPath("$.academicVerifiedByCollegeId").value(collegeA.getId().intValue()));
    }

    @Test
    void rejectedVerificationDoesNotRecordVerifierMetadataAndClearsStaleMetadata() throws Exception {
        String collegeToken = login("collegea@test.com", "password");

        mockMvc.perform(post("/api/students/" + studentA.getId() + "/academic-profile/verification")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"VERIFIED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.academicVerifiedByCollegeId").value(collegeA.getId().intValue()));

        mockMvc.perform(post("/api/students/" + studentA.getId() + "/academic-profile/verification")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REJECTED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.academicVerificationStatus").value("REJECTED"))
                .andExpect(jsonPath("$.academicVerifiedByCollegeId").value(nullValue()))
                .andExpect(jsonPath("$.academicVerifiedAt").value(nullValue()));

        String recordJson = mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-records")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"semester\":6,\"sgpa\":8.0}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long recordId = extractId(recordJson);

        mockMvc.perform(post("/api/students/" + studentA.getId() + "/academic-records/" + recordId + "/verification")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"VERIFIED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verifiedByCollegeId").value(collegeA.getId().intValue()));

        mockMvc.perform(post("/api/students/" + studentA.getId() + "/academic-records/" + recordId + "/verification")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REJECTED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificationStatus").value("REJECTED"))
                .andExpect(jsonPath("$.verifiedByCollegeId").value(nullValue()))
                .andExpect(jsonPath("$.verifiedAt").value(nullValue()));
    }

    @Test
    void academicRecordLifecycleDefaultsNullStatusAndClearsNonVerifiedMetadata() {
        AcademicRecord record = new AcademicRecord();
        record.setStudent(studentA);
        record.setSemester(9);
        record.setVerificationStatus(null);
        record.setVerifiedByCollegeId(collegeA.getId());
        record.setVerifiedAt(LocalDateTime.now());
        AcademicRecord saved = academicRecordRepository.saveAndFlush(record);

        assertEquals("UNVERIFIED", saved.getVerificationStatus());
        assertNull(saved.getVerifiedByCollegeId());
        assertNull(saved.getVerifiedAt());

        // VERIFIED metadata survives update while status remains VERIFIED.
        saved.setVerificationStatus("VERIFIED");
        saved.setVerifiedByCollegeId(collegeA.getId());
        saved.setVerifiedAt(LocalDateTime.now());
        AcademicRecord verified = academicRecordRepository.saveAndFlush(saved);
        assertEquals("VERIFIED", verified.getVerificationStatus());
        assertEquals(collegeA.getId(), verified.getVerifiedByCollegeId());
        assertNotNull(verified.getVerifiedAt());

        // Changing status to REJECTED on update clears metadata (same rule as insert).
        verified.setVerificationStatus("REJECTED");
        AcademicRecord rejected = academicRecordRepository.saveAndFlush(verified);
        assertEquals("REJECTED", rejected.getVerificationStatus());
        assertNull(rejected.getVerifiedByCollegeId());
        assertNull(rejected.getVerifiedAt());
    }

    @Test
    void studentLifecycleNormalizesEnrollmentAndClearsMetadataOnInsertAndUpdate() {
        Student fresh = new Student();
        fresh.setName("Enroll");
        fresh.setEmail("enroll@test.com");
        fresh.setPassword(passwordEncoder.encode("password"));
        fresh.setCollege(collegeA);
        fresh.setEnrollmentNumber("  enr-900  ");
        fresh.setAcademicVerificationStatus(null);
        fresh.setAcademicVerifiedByCollegeId(collegeA.getId());
        fresh.setAcademicVerifiedAt(LocalDateTime.now());
        Student saved = studentRepository.saveAndFlush(fresh);

        assertEquals("ENR-900", saved.getEnrollmentNumber());
        assertEquals("UNVERIFIED", saved.getAcademicVerificationStatus());
        assertNull(saved.getAcademicVerifiedByCollegeId());
        assertNull(saved.getAcademicVerifiedAt());

        // Normalization and metadata clearing also apply on update path.
        studentRepository.findById(studentA.getId()).orElseThrow();
        Student legacy = studentRepository.findById(studentA.getId()).orElseThrow();
        legacy.setEnrollmentNumber("  enr-901  ");
        legacy.setAcademicVerificationStatus("UNVERIFIED");
        legacy.setAcademicVerifiedByCollegeId(collegeA.getId());
        legacy.setAcademicVerifiedAt(LocalDateTime.now());
        Student updated = studentRepository.saveAndFlush(legacy);
        assertEquals("ENR-901", updated.getEnrollmentNumber());
        assertNull(updated.getAcademicVerifiedByCollegeId());
        assertNull(updated.getAcademicVerifiedAt());
    }

    private String tokenForStudent() throws Exception {
        return login("alice@test.com", "password");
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
        c.setName(name); c.setEmail(email); c.setPassword(passwordEncoder.encode("password")); c.setStatus(ApprovalStatus.APPROVED);
        return collegeRepository.save(c);
    }
    private Company saveCompany(String name, String email) {
        Company c = new Company();
        c.setName(name); c.setEmail(email); c.setPassword(passwordEncoder.encode("password")); c.setStatus(ApprovalStatus.APPROVED);
        return companyRepository.save(c);
    }
    private Student saveStudent(String name, String email, College college, Double cgpa, String skills, String branch, Integer gradYear, Integer backlogs, String quals) {
        Student s = new Student();
        s.setName(name); s.setEmail(email); s.setPassword(passwordEncoder.encode("password")); s.setCollege(college);
        s.setCgpa(cgpa); s.setSkills(skills); s.setBranch(branch); s.setGraduationYear(gradYear); s.setActiveBacklogs(backlogs); s.setQualifications(quals);
        return studentRepository.save(s);
    }
    private CampusDrive saveDrive(Company company, College college, DriveStatus status) {
        CampusDrive d = new CampusDrive();
        d.setCompany(company); d.setCollege(college); d.setProposedRequirements("Reqs"); d.setStatus(status);
        return campusDriveRepository.save(d);
    }
    private Job saveJob(CampusDrive drive, String title, Double minCgpa) {
        Job j = new Job();
        j.setCampusDrive(drive); j.setTitle(title); j.setDescription("desc"); j.setRequirements("req"); j.setMinCgpa(minCgpa);
        j.setStatus(JobStatus.PUBLISHED);
        j.setPublishedAt(LocalDateTime.now());
        j.setCreatedAt(LocalDateTime.now());
        j.setUpdatedAt(LocalDateTime.now());
        return jobRepository.save(j);
    }
}
