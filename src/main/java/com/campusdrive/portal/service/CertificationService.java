package com.campusdrive.portal.service;

import com.campusdrive.portal.dto.CertificationRequest;
import com.campusdrive.portal.dto.CertificationResponse;
import com.campusdrive.portal.entity.Certification;
import com.campusdrive.portal.entity.Student;
import com.campusdrive.portal.repository.CertificationRepository;
import com.campusdrive.portal.repository.StudentRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class CertificationService {

    private final CertificationRepository certificationRepository;
    private final StudentRepository studentRepository;
    private final AuthorizationService authorizationService;

    public CertificationService(CertificationRepository certificationRepository,
                                StudentRepository studentRepository,
                                AuthorizationService authorizationService) {
        this.certificationRepository = certificationRepository;
        this.studentRepository = studentRepository;
        this.authorizationService = authorizationService;
    }

    public List<CertificationResponse> listCertificationsForStudent(Long studentId, Long requesterId, String role) {
        Student student = authorizationService.requireStudent(studentId);
        requireStudentAccess(student, requesterId, role);
        return certificationRepository.findByStudentId(studentId).stream()
                .map(CertificationResponse::new)
                .toList();
    }

    @Transactional
    public CertificationResponse addCertification(Long studentId, Long requesterId, String role,
                                                  CertificationRequest req) {
        Student student = authorizationService.requireStudent(studentId);
        requireStudentOwns(student, requesterId, role);

        Certification cert = new Certification();
        cert.setStudent(student);
        cert.setTitle(req.getTitle());
        cert.setIssuingOrganization(req.getIssuingOrganization());
        cert.setIssueDate(req.getIssueDate());
        cert.setExpirationDate(req.getExpirationDate());
        cert.setCredentialId(req.getCredentialId());
        cert.setVerificationUrl(req.getVerificationUrl());
        cert.setDescription(req.getDescription());
        return new CertificationResponse(certificationRepository.save(cert));
    }

    @Transactional
    public CertificationResponse updateCertification(Long certId, Long studentId, Long requesterId, String role,
                                                     CertificationRequest req) {
        Certification cert = certificationRepository.findById(certId)
                .orElseThrow(() -> new IllegalArgumentException("Certification not found"));
        if (!cert.getStudent().getId().equals(studentId)) {
            throw new IllegalArgumentException("Certification does not belong to this student");
        }
        Student student = authorizationService.requireStudent(studentId);
        requireStudentOwns(student, requesterId, role);

        cert.setTitle(req.getTitle());
        cert.setIssuingOrganization(req.getIssuingOrganization());
        cert.setIssueDate(req.getIssueDate());
        cert.setExpirationDate(req.getExpirationDate());
        cert.setCredentialId(req.getCredentialId());
        cert.setVerificationUrl(req.getVerificationUrl());
        cert.setDescription(req.getDescription());
        return new CertificationResponse(certificationRepository.save(cert));
    }

    @Transactional
    public void deleteCertification(Long certId, Long studentId, Long requesterId, String role) {
        Certification cert = certificationRepository.findById(certId)
                .orElseThrow(() -> new IllegalArgumentException("Certification not found"));
        if (!cert.getStudent().getId().equals(studentId)) {
            throw new IllegalArgumentException("Certification does not belong to this student");
        }
        Student student = authorizationService.requireStudent(studentId);
        requireStudentOwns(student, requesterId, role);
        certificationRepository.delete(cert);
    }

    private void requireStudentAccess(Student student, Long requesterId, String role) {
        if ("STUDENT".equals(role)) {
            if (!student.getId().equals(requesterId)) {
                throw new AccessDeniedException("Access denied");
            }
        } else if ("COLLEGE".equals(role)) {
            if (student.getCollege() == null || !student.getCollege().getId().equals(requesterId)) {
                throw new AccessDeniedException("Access denied");
            }
        } else {
            throw new AccessDeniedException("Access denied");
        }
    }

    private void requireStudentOwns(Student student, Long requesterId, String role) {
        if (!"STUDENT".equals(role) || !student.getId().equals(requesterId)) {
            throw new AccessDeniedException("Access denied");
        }
    }
}
