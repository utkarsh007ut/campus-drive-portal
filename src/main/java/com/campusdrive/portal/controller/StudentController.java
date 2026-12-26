package com.campusdrive.portal.controller;

import com.campusdrive.portal.dto.AddStudentRequest;
import com.campusdrive.portal.dto.AcademicProfileUpdateRequest;
import com.campusdrive.portal.dto.AcademicRecordRequest;
import com.campusdrive.portal.dto.AcademicRecordResponse;
import com.campusdrive.portal.dto.AcademicVerificationRequest;
import com.campusdrive.portal.dto.PageResponse;
import com.campusdrive.portal.dto.ProfileCompletenessResponse;
import com.campusdrive.portal.dto.StudentProfileResponse;
import com.campusdrive.portal.dto.StudentProfileUpdateRequest;
import com.campusdrive.portal.dto.StudentResponse;
import com.campusdrive.portal.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    /* ---------- college-only student management ---------- */

    @PostMapping
    @PreAuthorize("hasRole('COLLEGE')")
    public StudentResponse addStudent(@Valid @RequestBody AddStudentRequest req, Authentication authentication) {
        Long collegeId = (Long) authentication.getPrincipal();
        return studentService.addStudent(collegeId, req);
    }

    @GetMapping
    @PreAuthorize("hasRole('COLLEGE')")
    public List<StudentResponse> listStudents(Authentication authentication) {
        Long collegeId = (Long) authentication.getPrincipal();
        return studentService.getStudentsForCollege(collegeId);
    }

    @GetMapping("/search")
    @PreAuthorize("hasRole('COLLEGE')")
    public PageResponse<StudentResponse> searchStudents(Authentication authentication,
                                                        @RequestParam(required = false) String name,
                                                        @RequestParam(required = false) Double minCgpa,
                                                        @RequestParam(required = false) Double maxCgpa,
                                                        @RequestParam(defaultValue = "0") int page,
                                                        @RequestParam(defaultValue = "10") int size,
                                                        @RequestParam(required = false) String sortBy,
                                                        @RequestParam(required = false, defaultValue = "asc") String sortDir) {
        Long collegeId = (Long) authentication.getPrincipal();
        return studentService.searchStudentsForCollege(collegeId, name, minCgpa, maxCgpa, page, size, sortBy, sortDir);
    }

    /* ---------- student profile (student-owned, college-readable) ---------- */

    @GetMapping("/{studentId}/profile")
    @PreAuthorize("hasAnyRole('STUDENT', 'COLLEGE')")
    public StudentProfileResponse getProfile(@PathVariable Long studentId, Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        return studentService.getProfile(studentId, requesterId, role);
    }

    @PutMapping("/{studentId}/profile")
    @PreAuthorize("hasRole('STUDENT')")
    public StudentProfileResponse updateProfile(@PathVariable Long studentId,
                                                @Valid @RequestBody StudentProfileUpdateRequest req,
                                                Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        return studentService.updateProfile(studentId, requesterId, role, req);
    }

    @GetMapping("/{studentId}/profile/completeness")
    @PreAuthorize("hasAnyRole('STUDENT', 'COLLEGE')")
    public ProfileCompletenessResponse getProfileCompleteness(@PathVariable Long studentId,
                                                              Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        return studentService.getProfileCompleteness(studentId, requesterId, role);
    }

    /* ---------- academic records (college-controlled, student-readable) ---------- */

    @PutMapping("/{studentId}/academic-profile")
    @PreAuthorize("hasRole('COLLEGE')")
    public StudentProfileResponse updateAcademicProfile(@PathVariable Long studentId,
                                                        @Valid @RequestBody AcademicProfileUpdateRequest req,
                                                        Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        return studentService.updateAcademicProfile(studentId, requesterId, role, req);
    }

    @GetMapping("/{studentId}/academic-records")
    @PreAuthorize("hasAnyRole('STUDENT', 'COLLEGE')")
    public List<AcademicRecordResponse> getAcademicRecords(@PathVariable Long studentId,
                                                           Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        return studentService.getAcademicRecords(studentId, requesterId, role);
    }

    @PutMapping("/{studentId}/academic-records")
    @PreAuthorize("hasRole('COLLEGE')")
    public AcademicRecordResponse upsertAcademicRecord(@PathVariable Long studentId,
                                                       @Valid @RequestBody AcademicRecordRequest req,
                                                       Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        return studentService.upsertAcademicRecord(studentId, requesterId, role, req);
    }

    @DeleteMapping("/{studentId}/academic-records/{recordId}")
    @PreAuthorize("hasRole('COLLEGE')")
    public void deleteAcademicRecord(@PathVariable Long studentId,
                                     @PathVariable Long recordId,
                                     Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        studentService.deleteAcademicRecord(studentId, recordId, requesterId, role);
    }

    /* ---------- explicit academic verification actions (owning college only) ---------- */

    @PostMapping("/{studentId}/academic-profile/verification")
    @PreAuthorize("hasRole('COLLEGE')")
    public StudentProfileResponse verifyAcademicProfile(@PathVariable Long studentId,
                                                        @Valid @RequestBody AcademicVerificationRequest req,
                                                        Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        return studentService.verifyAcademicProfile(studentId, requesterId, role, req.getStatus());
    }

    @PostMapping("/{studentId}/academic-records/{recordId}/verification")
    @PreAuthorize("hasRole('COLLEGE')")
    public AcademicRecordResponse verifyAcademicRecord(@PathVariable Long studentId,
                                                       @PathVariable Long recordId,
                                                       @Valid @RequestBody AcademicVerificationRequest req,
                                                       Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        return studentService.verifyAcademicRecord(studentId, recordId, requesterId, role, req.getStatus());
    }
}
