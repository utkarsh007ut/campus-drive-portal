package com.campusdrive.portal.controller;

import com.campusdrive.portal.dto.StudentImportResult;
import com.campusdrive.portal.service.StudentImportService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/students/import")
public class StudentImportController {

    private final StudentImportService studentImportService;

    public StudentImportController(StudentImportService studentImportService) {
        this.studentImportService = studentImportService;
    }

    @PostMapping("/{collegeId}")
    public ResponseEntity<StudentImportResult> importStudents(@PathVariable Long collegeId,
                                                              @RequestParam("file") MultipartFile file,
                                                              Authentication authentication) throws java.io.IOException {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        StudentImportResult result = studentImportService.importStudents(collegeId, requesterId, role, file);
        return ResponseEntity.ok(result);
    }
}
