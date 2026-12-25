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

        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-profile")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enrollmentNumber\":\"ENR-101\",\"branch\":\"CSE\",\"specialization\":\"AI\"," +
                                "\"graduationYear\":2027,\"currentSemester\":6,\"cgpa\":8.9," +
                                "\"activeBacklogs\":0,\"historicalBacklogs\":2,\"qualifications\":\"BTech\"," +
                                "\"academicVerificationStatus\":\"VERIFIED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enrollmentNumber").value("ENR-101"))
                .andExpect(jsonPath("$.specialization").value("AI"))
                .andExpect(jsonPath("$.currentSemester").value(6))
                .andExpect(jsonPath("$.historicalBacklogs").value(2))
                .andExpect(jsonPath("$.academicVerificationStatus").value("VERIFIED"));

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

        String recordJson = mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-records")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"semester\":3,\"academicYear\":2025,\"qualification\":\"BTech\"," +
                                "\"institution\":\"College A\",\"sgpa\":8.8,\"cgpa\":8.6,\"percentage\":86.0," +
                                "\"backlogs\":0,\"subjectsPassed\":6,\"subjectsTotal\":6," +
                                "\"verificationStatus\":\"VERIFIED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.semester").value(3))
                .andExpect(jsonPath("$.academicYear").value(2025))
                .andExpect(jsonPath("$.institution").value("College A"))
                .andExpect(jsonPath("$.percentage").value(86.0))
                .andExpect(jsonPath("$.verificationStatus").value("VERIFIED"))
                .andReturn().getResponse().getContentAsString();
        long recordId = extractId(recordJson);

        mockMvc.perform(put("/api/students/" + studentA.getId() + "/academic-records")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"semester\":3,\"sgpa\":9.1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(recordId))
                .andExpect(jsonPath("$.sgpa").value(9.1))
                .andExpect(jsonPath("$.institution").value(nullValue()));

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
