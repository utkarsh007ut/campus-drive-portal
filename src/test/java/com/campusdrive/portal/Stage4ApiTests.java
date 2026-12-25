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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class Stage4ApiTests {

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
    private Company companyB;
    private Student studentA;
    private Student studentB;
    private Job jobA1;
    private Job jobA2;
    private Job jobB1;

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

        studentA = saveStudent("Alice", "alice@test.com", collegeA, 8.5);
        studentB = saveStudent("Bob", "bob@test.com", collegeB, 7.0);

        CampusDrive driveA1 = saveDrive(companyA, collegeA, DriveStatus.ACCEPTED);
        CampusDrive driveA2 = saveDrive(companyB, collegeA, DriveStatus.ACCEPTED);
        CampusDrive driveB1 = saveDrive(companyA, collegeB, DriveStatus.ACCEPTED);

        jobA1 = saveJob(driveA1, "Backend Engineer", 7.0);
        jobA2 = saveJob(driveA2, "Data Analyst", 6.0);
        jobB1 = saveJob(driveB1, "Frontend Engineer", 6.0);
    }

    @Test
    void jobSearchReturnsPaginatedMetadataAndFilters() throws Exception {
        String token = login("alice@test.com", "password");
        mockMvc.perform(get("/api/jobs/search")
                        .param("title", "Backend")
                        .param("page", "0")
                        .param("size", "1")
                        .param("sortBy", "title")
                        .param("sortDir", "asc")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].title").value("Backend Engineer"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.sortBy").value("title"))
                .andExpect(jsonPath("$.sortDir").value("asc"));
    }

    @Test
    void jobSearchIsRoleScoped() throws Exception {
        String token = login("alice@test.com", "password"); // college A
        mockMvc.perform(get("/api/jobs/search")
                        .param("page", "0").param("size", "10")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items[*].collegeName", everyItem(is("College A"))));
    }

    @Test
    void invalidPaginationAndSortRejected() throws Exception {
        String token = login("alice@test.com", "password");
        mockMvc.perform(get("/api/jobs/search").param("page", "-1")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        mockMvc.perform(get("/api/jobs/search").param("size", "999")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/jobs/search").param("sortBy", "hacker")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void studentSearchSupportsFiltersAndPagination() throws Exception {
        saveStudent("Charlie", "charlie@test.com", collegeA, 6.0);
        String token = login("collegea@test.com", "password");
        mockMvc.perform(get("/api/students/search")
                        .param("minCgpa", "8.0")
                        .param("page", "0").param("size", "10")
                        .param("sortBy", "cgpa").param("sortDir", "desc")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].name").value("Alice"));
    }

    @Test
    void applicationSearchIsRoleScopedAndPaged() throws Exception {
        applicationRepository.save(newApplication(jobA1, studentA, ApplicationStatus.APPLIED));
        applicationRepository.save(newApplication(jobA1, saveStudent("A2", "a2@test.com", collegeA, 9.0), ApplicationStatus.FORWARDED_TO_COMPANY));

        String collegeToken = login("collegea@test.com", "password");
        mockMvc.perform(get("/api/applications/job/{jobId}/search", jobA1.getId())
                        .param("status", "APPLIED")
                        .param("page", "0").param("size", "10")
                        .header("Authorization", "Bearer " + collegeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].status").value("APPLIED"));

        String companyToken = login("companya@test.com", "password");
        mockMvc.perform(get("/api/applications/job/{jobId}/search", jobA1.getId())
                        .param("page", "0").param("size", "10")
                        .header("Authorization", "Bearer " + companyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].status").value("FORWARDED_TO_COMPANY"));
    }

    @Test
    void unauthorizedPaginatedAccessRejected() throws Exception {
        String token = login("collegeb@test.com", "password");
        mockMvc.perform(get("/api/applications/job/{jobId}/search", jobA1.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Access denied"));
    }

    @Test
    void unauthenticatedPaginatedAccessReturns401() throws Exception {
        mockMvc.perform(get("/api/jobs/search"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    @Test
    void invalidFilterParamReturnsStructuredError() throws Exception {
        String token = login("collegea@test.com", "password");
        mockMvc.perform(get("/api/applications/job/{jobId}/search", jobA1.getId())
                        .param("status", "NOT_A_STATUS")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid request"));
    }

    @Test
    void existingWorkflowStillWorks() throws Exception {
        String studentToken = login("alice@test.com", "password");
        mockMvc.perform(post("/api/applications/job/{jobId}", jobA1.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPLIED"));

        // duplicate prevented
        mockMvc.perform(post("/api/applications/job/{jobId}", jobA1.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isConflict());
        assertEquals(1, applicationRepository.count());
    }

    private String login(String email, String password) throws Exception {
        String body = "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String marker = "\"token\":\"";
        int start = response.indexOf(marker) + marker.length();
        int end = response.indexOf('"', start);
        return response.substring(start, end);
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
    private Student saveStudent(String name, String email, College college, double cgpa) {
        Student s = new Student();
        s.setName(name); s.setEmail(email); s.setPassword(passwordEncoder.encode("password")); s.setCollege(college); s.setCgpa(cgpa);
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
        return jobRepository.save(j);
    }
    private Application newApplication(Job job, Student student, ApplicationStatus status) {
        Application a = new Application();
        a.setJob(job); a.setStudent(student); a.setStatus(status);
        return a;
    }
}
