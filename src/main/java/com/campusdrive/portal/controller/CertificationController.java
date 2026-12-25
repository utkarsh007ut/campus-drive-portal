package com.campusdrive.portal.controller;

import com.campusdrive.portal.dto.CertificationRequest;
import com.campusdrive.portal.dto.CertificationResponse;
import com.campusdrive.portal.service.CertificationService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/students/{studentId}/certifications")
public class CertificationController {

    private final CertificationService certificationService;

    public CertificationController(CertificationService certificationService) {
        this.certificationService = certificationService;
    }

    @GetMapping
    public List<CertificationResponse> listCertifications(@PathVariable Long studentId, Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        return certificationService.listCertificationsForStudent(studentId, requesterId, role);
    }

    @PostMapping
    public CertificationResponse addCertification(@PathVariable Long studentId, @Valid @RequestBody CertificationRequest req,
                                                  Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        return certificationService.addCertification(studentId, requesterId, role, req);
    }

    @PutMapping("/{certId}")
    public CertificationResponse updateCertification(@PathVariable Long studentId, @PathVariable Long certId,
                                                     @Valid @RequestBody CertificationRequest req, Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        return certificationService.updateCertification(certId, studentId, requesterId, role, req);
    }

    @DeleteMapping("/{certId}")
    public void deleteCertification(@PathVariable Long studentId, @PathVariable Long certId, Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        certificationService.deleteCertification(certId, studentId, requesterId, role);
    }
}
