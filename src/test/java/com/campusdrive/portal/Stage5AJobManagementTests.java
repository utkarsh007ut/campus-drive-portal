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
class Stage5AJobManagementTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private CollegeRepository collegeRepository;
    @Autowired private CompanyRepository companyRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private JobRepository jobRepository;
    @Autowired private CampusDriveRepository campusDriveRepository;
    @Autowired private ApplicationRepository applicationRepository;
    @Autowired private AdminRepository adminRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private College collegeA;
    private College collegeB;
    private Company companyA;
    private Student studentA;
    private CampusDrive driveA;

    @BeforeEach
    void setUp() {
        applicationRepository.deleteAll();
        jobRepository.deleteAll();
        campusDriveRepository.deleteAll();
        studentRepository.deleteAll();
        collegeRepository.deleteAll();
        companyRepository.deleteAll();
        adminRepository.deleteAll();

        collegeA = saveCollege("College A", "collegea@test.com");
        collegeB = saveCollege("College B", "collegeb@test.com");
        companyA = saveCompany("Company A", "companya@test.com");
        studentA = saveStudent("Alice", "alice@test.com", collegeA, 8.5, "Java,SQL", "CSE", 2026, 0, "BTech");
        saveStudent("Bob", "bob@test.com", collegeB, 7.0, "Java", "ECE", 2026, 0, "BTech");
        driveA = saveDrive(companyA, collegeA, DriveStatus.ACCEPTED);
    }

    @Test
    void draftLifecyclePublishCloseReopenAndInvalidTransitions() throws Exception {
        String collegeToken = login("collegea@test.com", "password");
        String draftBody = "{" +
                "\"title\":\"SDE Intern\"," +
                "\"description\":\"Build systems\"," +
                "\"responsibilities\":\"Code\"," +
                "\"requirements\":\"Java\"," +
                "\"requiredSkills\":\"Java,SQL\"," +
                "\"location\":\"Bangalore\"," +
                "\"workMode\":\"HYBRID\"," +
                "\"employmentType\":\"INTERNSHIP\"," +
                "\"minSalary\":500000," +
                "\"maxSalary\":800000," +
                "\"salaryCurrency\":\"INR\"," +
                "\"compensationPeriod\":\"YEARLY\"," +
                "\"numberOfVacancies\":2," +
                "\"applicationDeadline\":\"2030-01-01T10:00:00\"," +
                "\"minCgpa\":7.0," +
                "\"eligibleBranches\":\"CSE,IT\"," +
                "\"eligibleGraduationYearMin\":2025," +
                "\"eligibleGraduationYearMax\":2027," +
                "\"maxActiveBacklogs\":0" +
                "}";

        String created = mockMvc.perform(post("/api/jobs/drive/{driveId}/draft", driveA.getId())
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON).content(draftBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.location").value("Bangalore"))
                .andReturn().getResponse().getContentAsString();
        long jobId = extractId(created);

        // invalid: close draft
        mockMvc.perform(post("/api/jobs/{id}/close", jobId).header("Authorization", "Bearer " + collegeToken))
                .andExpect(status().isConflict());

        // publish draft
        mockMvc.perform(post("/api/jobs/{id}/publish", jobId).header("Authorization", "Bearer " + collegeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.publishedAt").exists());

        // close then reopen
        mockMvc.perform(post("/api/jobs/{id}/close", jobId).header("Authorization", "Bearer " + collegeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
        mockMvc.perform(post("/api/jobs/{id}/reopen", jobId).header("Authorization", "Bearer " + collegeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));

        // invalid: publish already published
        mockMvc.perform(post("/api/jobs/{id}/publish", jobId).header("Authorization", "Bearer " + collegeToken))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidSalaryRangeAndDeadlineRejected() throws Exception {
        String collegeToken = login("collegea@test.com", "password");
        String badSalary = "{\"title\":\"Bad\",\"minSalary\":900000,\"maxSalary\":100000,\"salaryCurrency\":\"INR\",\"applicationDeadline\":\"2030-01-01T10:00:00\"}";
        mockMvc.perform(post("/api/jobs/drive/{driveId}/draft", driveA.getId())
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON).content(badSalary))
                .andExpect(status().isBadRequest());

        String pastDeadline = "{\"title\":\"Bad\",\"applicationDeadline\":\"2000-01-01T10:00:00\"}";
        mockMvc.perform(post("/api/jobs/drive/{driveId}/draft", driveA.getId())
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON).content(pastDeadline))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unauthorizedJobManagementAndCrossCollegeAccessPrevented() throws Exception {
        Job job = saveJob(driveA, "Role", JobStatus.PUBLISHED);
        String otherCollege = login("collegeb@test.com", "password");
        mockMvc.perform(post("/api/jobs/{id}/close", job.getId()).header("Authorization", "Bearer " + otherCollege))
                .andExpect(status().isForbidden());

        String studentB = login("bob@test.com", "password");
        mockMvc.perform(get("/api/jobs/{id}", job.getId()).header("Authorization", "Bearer " + studentB))
                .andExpect(status().isForbidden());
    }

    @Test
    void eligibilityEvaluationAndIncompleteProfileHandled() throws Exception {
        Job job = saveJob(driveA, "Role", JobStatus.PUBLISHED);
        job.setMinCgpa(7.0);
        job.setRequiredSkills("Java,SQL");
        job.setEligibleBranches("CSE");
        job.setMaxActiveBacklogs(0);
        job.setApplicationDeadline(LocalDateTime.now().plusDays(5));
        jobRepository.save(job);

        String studentToken = login("alice@test.com", "password");
        mockMvc.perform(get("/api/jobs/{id}/eligibility", job.getId()).header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overallStatus").value("ELIGIBLE"))
                .andExpect(jsonPath("$.criteria", not(empty())));

        // incomplete profile student
        Student incomplete = saveStudent("NoProfile", "nop@test.com", collegeA, null, null, null, null, null, null);
        String incompleteToken = login("nop@test.com", "password");
        mockMvc.perform(get("/api/jobs/{id}/eligibility", job.getId()).header("Authorization", "Bearer " + incompleteToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overallStatus").value("INCOMPLETE_PROFILE"));
    }

    @Test
    void applicationRejectedForClosedOrExpiredJobsAndDeadlineEnforced() throws Exception {
        Job closed = saveJob(driveA, "Closed", JobStatus.CLOSED);
        closed.setApplicationDeadline(LocalDateTime.now().plusDays(1));
        jobRepository.save(closed);
        String studentToken = login("alice@test.com", "password");
        mockMvc.perform(post("/api/applications/job/{jobId}", closed.getId()).header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isConflict());

        CampusDrive driveA2 = saveDrive(companyA, collegeA, DriveStatus.ACCEPTED);
        Job expired = saveJob(driveA2, "Expired", JobStatus.PUBLISHED);
        expired.setApplicationDeadline(LocalDateTime.now().minusMinutes(1));
        jobRepository.save(expired);
        mockMvc.perform(post("/api/applications/job/{jobId}", expired.getId()).header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isConflict());
        assertEquals(0, applicationRepository.count());
    }

    @Test
    void advancedFiltersRecommendationsAndStatsWork() throws Exception {
        Job job = saveJob(driveA, "Backend Engineer", JobStatus.PUBLISHED);
        job.setLocation("Bangalore");
        job.setWorkMode(WorkMode.HYBRID);
        job.setEmploymentType(EmploymentType.FULL_TIME);
        job.setMinSalary(1000000L);
        job.setMaxSalary(1500000L);
        job.setSalaryCurrency("INR");
        job.setCompensationPeriod(CompensationPeriod.YEARLY);
        job.setRequiredSkills("Java");
        job.setNumberOfVacancies(2);
        job.setApplicationDeadline(LocalDateTime.now().plusDays(10));
        jobRepository.save(job);

        String studentToken = login("alice@test.com", "password");
        mockMvc.perform(get("/api/jobs/search")
                        .param("location", "Bangalore")
                        .param("workMode", "HYBRID")
                        .param("employmentType", "FULL_TIME")
                        .param("minSalary", "900000")
                        .param("maxSalary", "1600000")
                        .param("skill", "Java")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].title").value("Backend Engineer"));

        mockMvc.perform(get("/api/jobs/recommendations").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].matchStatus").value("ELIGIBLE"))
                .andExpect(jsonPath("$[0].reasons", not(empty())));

        // apply then stats
        mockMvc.perform(post("/api/applications/job/{jobId}", job.getId()).header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk());
        String collegeToken = login("collegea@test.com", "password");
        mockMvc.perform(get("/api/jobs/{id}/stats", job.getId()).header("Authorization", "Bearer " + collegeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalApplications").value(1))
                .andExpect(jsonPath("$.totalVacancies").value(2))
                .andExpect(jsonPath("$.remainingVacancies").value(2));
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
    private Job saveJob(CampusDrive drive, String title, JobStatus status) {
        Job j = new Job();
        j.setCampusDrive(drive); j.setTitle(title); j.setDescription("desc"); j.setRequirements("req"); j.setMinCgpa(6.0);
        j.setStatus(status);
        j.setPublishedAt(status == JobStatus.PUBLISHED ? LocalDateTime.now() : null);
        j.setCreatedAt(LocalDateTime.now());
        j.setUpdatedAt(LocalDateTime.now());
        return jobRepository.save(j);
    }
}
