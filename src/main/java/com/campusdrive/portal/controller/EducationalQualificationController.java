package com.campusdrive.portal.controller;

import com.campusdrive.portal.dto.AcademicVerificationRequest;
import com.campusdrive.portal.dto.EducationalQualificationRequest;
import com.campusdrive.portal.dto.EducationalQualificationResponse;
import com.campusdrive.portal.service.EducationalQualificationService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/students/{studentId}/educational-qualifications")
public class EducationalQualificationController {

    private final EducationalQualificationService qualificationService;

    public EducationalQualificationController(EducationalQualificationService qualificationService) {
        this.qualificationService = qualificationService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('STUDENT', 'COLLEGE')")
    public List<EducationalQualificationResponse> list(@PathVariable Long studentId, Authentication authentication) {
        return qualificationService.getQualifications(studentId, requesterId(authentication), role(authentication));
    }

    @PostMapping
    @PreAuthorize("hasRole('COLLEGE')")
    public EducationalQualificationResponse create(@PathVariable Long studentId,
                                                   @Valid @RequestBody EducationalQualificationRequest req,
                                                   Authentication authentication) {
        return qualificationService.createQualification(studentId, requesterId(authentication), role(authentication), req);
    }

    @PutMapping("/{qualificationId}")
    @PreAuthorize("hasRole('COLLEGE')")
    public EducationalQualificationResponse update(@PathVariable Long studentId,
                                                   @PathVariable Long qualificationId,
                                                   @Valid @RequestBody EducationalQualificationRequest req,
                                                   Authentication authentication) {
        return qualificationService.updateQualification(studentId, qualificationId,
                requesterId(authentication), role(authentication), req);
    }

    @DeleteMapping("/{qualificationId}")
    @PreAuthorize("hasRole('COLLEGE')")
    public void delete(@PathVariable Long studentId,
                       @PathVariable Long qualificationId,
                       Authentication authentication) {
        qualificationService.deleteQualification(studentId, qualificationId,
                requesterId(authentication), role(authentication));
    }

    @PostMapping("/{qualificationId}/verification")
    @PreAuthorize("hasRole('COLLEGE')")
    public EducationalQualificationResponse verify(@PathVariable Long studentId,
                                                   @PathVariable Long qualificationId,
                                                   @Valid @RequestBody AcademicVerificationRequest req,
                                                   Authentication authentication) {
        return qualificationService.verifyQualification(studentId, qualificationId,
                requesterId(authentication), role(authentication), req.getStatus());
    }

    private Long requesterId(Authentication authentication) {
        return (Long) authentication.getPrincipal();
    }

    private String role(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
    }
}
