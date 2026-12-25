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

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AuthorizationSecurityTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CollegeRepository collegeRepository;
    @Autowired
    private CompanyRepository companyRepository;
    @Autowired
    private StudentRepository studentRepository;
    @Autowired
    private JobRepository jobRepository;
    @Autowired
    private CampusDriveRepository campusDriveRepository;
    @Autowired
    private ApplicationRepository applicationRepository;
    @Autowired
    private AdminRepository adminRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private College collegeA;
    private College collegeB;
    private Company companyA;
    private Company companyB;
    private Student studentA;
    private Student studentB;
    private Job jobA;
    private Job jobB;
    private CampusDrive driveA;
    private CampusDrive driveB;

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
        companyB = saveCompany("Company B", "companyb@test.com");

        studentA = saveStudent("Student A", "studenta@test.com", collegeA, 8.0);
        studentB = saveStudent("Student B", "studentb@test.com", collegeB, 7.5);

        driveA = saveDrive(companyA, collegeA, DriveStatus.ACCEPTED);
        driveB = saveDrive(companyB, collegeB, DriveStatus.ACCEPTED);

        jobA = saveJob(driveA, "Job A", 7.0);
        jobB = saveJob(driveB, "Job B", 6.0);
    }

    @Test
    void authorizedCollegeCanAccessOwnJobApplications() throws Exception {
        applicationRepository.save(newApplication(jobA, studentA, ApplicationStatus.APPLIED));

        String token = loginAndGetToken("collegea@test.com", "password");

        mockMvc.perform(get("/api/applications/job/{jobId}", jobA.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].studentName").value("Student A"));
    }

    @Test
    void unauthorizedCollegeCannotAccessAnotherCollegesApplications() throws Exception {
        applicationRepository.save(newApplication(jobA, studentA, ApplicationStatus.APPLIED));

        String token = loginAndGetToken("collegeb@test.com", "password");

        mockMvc.perform(get("/api/applications/job/{jobId}", jobA.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void authorizedStudentCanApplyForEligibleJob() throws Exception {
        String token = loginAndGetToken("studenta@test.com", "password");

        mockMvc.perform(post("/api/applications/job/{jobId}", jobA.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobId").value(jobA.getId()))
                .andExpect(jsonPath("$.status").value("APPLIED"));

        assertEquals(1, applicationRepository.count());
    }

    @Test
    void unauthorizedStudentCannotApplyCrossCollege() throws Exception {
        String token = loginAndGetToken("studentb@test.com", "password");

        mockMvc.perform(post("/api/applications/job/{jobId}", jobA.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        assertEquals(0, applicationRepository.count());
    }

    @Test
    void studentJobVisibilityRestrictedToAuthorizedJobs() throws Exception {
        String token = loginAndGetToken("studenta@test.com", "password");

        mockMvc.perform(get("/api/jobs")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(jobA.getId()))
                .andExpect(jsonPath("$[0].collegeName").value("College A"));
    }

    @Test
    void companyCannotAccessAnotherCompanysApplications() throws Exception {
        Application app = applicationRepository.save(newApplication(jobA, studentA, ApplicationStatus.FORWARDED_TO_COMPANY));

        String token = loginAndGetToken("companyb@test.com", "password");

        mockMvc.perform(get("/api/applications/job/{jobId}", jobA.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        // also cannot decide
        mockMvc.perform(post("/api/applications/{id}/company-decision", app.getId())
                        .param("select", "true")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        Application unchanged = applicationRepository.findById(app.getId()).orElseThrow();
        assertEquals(ApplicationStatus.FORWARDED_TO_COMPANY, unchanged.getStatus());
    }

    @Test
    void unauthenticatedAccessRejected() throws Exception {
        mockMvc.perform(get("/api/applications/job/{jobId}", jobA.getId()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Unauthorized"));

        mockMvc.perform(get("/api/jobs"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/applications/job/{jobId}", jobA.getId()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unauthorizedStatusChangeRejectedWithoutDbModification() throws Exception {
        Application app = applicationRepository.save(newApplication(jobA, studentA, ApplicationStatus.APPLIED));

        // college B tries to shortlist college A's student's application
        String tokenCollegeB = loginAndGetToken("collegeb@test.com", "password");
        mockMvc.perform(post("/api/applications/{id}/shortlist", app.getId())
                        .header("Authorization", "Bearer " + tokenCollegeB))
                .andExpect(status().isForbidden());

        Application unchanged = applicationRepository.findById(app.getId()).orElseThrow();
        assertEquals(ApplicationStatus.APPLIED, unchanged.getStatus());
        assertNull(unchanged.getDecidedAt());
    }

    @Test
    void existingLegitimateApplicationWorkflowPreserved() throws Exception {
        // student applies
        String studentToken = loginAndGetToken("studenta@test.com", "password");
        mockMvc.perform(post("/api/applications/job/{jobId}", jobA.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPLIED"));

        Application app = applicationRepository.findAll().get(0);

        // college shortlists
        String collegeToken = loginAndGetToken("collegea@test.com", "password");
        mockMvc.perform(post("/api/applications/{id}/shortlist", app.getId())
                        .header("Authorization", "Bearer " + collegeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FORWARDED_TO_COMPANY"));

        // company sees forwarded application
        String companyToken = loginAndGetToken("companya@test.com", "password");
        mockMvc.perform(get("/api/applications/job/{jobId}", jobA.getId())
                        .header("Authorization", "Bearer " + companyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status").value("FORWARDED_TO_COMPANY"));

        // company selects
        mockMvc.perform(post("/api/applications/{id}/company-decision", app.getId())
                        .param("select", "true")
                        .header("Authorization", "Bearer " + companyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SELECTED"));

        Application selected = applicationRepository.findById(app.getId()).orElseThrow();
        assertEquals(ApplicationStatus.SELECTED, selected.getStatus());
        assertNotNull(selected.getDecidedAt());
    }

    @Test
    void companyCannotSeeUnforwardedApplicationsForOwnJob() throws Exception {
        applicationRepository.save(newApplication(jobA, studentA, ApplicationStatus.APPLIED));

        String token = loginAndGetToken("companya@test.com", "password");

        mockMvc.perform(get("/api/applications/job/{jobId}", jobA.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        String body = "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String marker = "\"token\":\"";
        int start = response.indexOf(marker);
        if (start < 0) {
            throw new IllegalStateException("Token not found in response: " + response);
        }
        start += marker.length();
        int end = response.indexOf('"', start);
        return response.substring(start, end);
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

    private Student saveStudent(String name, String email, College college, double cgpa) {
        Student s = new Student();
        s.setName(name);
        s.setEmail(email);
        s.setPassword(passwordEncoder.encode("password"));
        s.setCollege(college);
        s.setCgpa(cgpa);
        return studentRepository.save(s);
    }

    private CampusDrive saveDrive(Company company, College college, DriveStatus status) {
        CampusDrive d = new CampusDrive();
        d.setCompany(company);
        d.setCollege(college);
        d.setProposedRequirements("Reqs");
        d.setStatus(status);
        return campusDriveRepository.save(d);
    }

    private Job saveJob(CampusDrive drive, String title, Double minCgpa) {
        Job j = new Job();
        j.setCampusDrive(drive);
        j.setTitle(title);
        j.setDescription("desc");
        j.setRequirements("req");
        j.setMinCgpa(minCgpa);
        return jobRepository.save(j);
    }

    private Application newApplication(Job job, Student student, ApplicationStatus status) {
        Application a = new Application();
        a.setJob(job);
        a.setStudent(student);
        a.setStatus(status);
        return a;
    }
}
