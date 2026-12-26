package com.campusdrive.portal.repository;

import com.campusdrive.portal.entity.EducationalQualification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EducationalQualificationRepository
        extends JpaRepository<EducationalQualification, Long> {

    List<EducationalQualification> findByStudentId(Long studentId);

    Optional<EducationalQualification> findByIdAndStudentId(
            Long id, Long studentId);

    boolean existsByStudentIdAndQualificationFingerprint(
            Long studentId, String qualificationFingerprint);

    boolean existsByStudentIdAndQualificationFingerprintAndIdNot(
            Long studentId, String qualificationFingerprint, Long id);
}
