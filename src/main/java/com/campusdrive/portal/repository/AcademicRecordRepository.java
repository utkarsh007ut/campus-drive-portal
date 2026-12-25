package com.campusdrive.portal.repository;

import com.campusdrive.portal.entity.AcademicRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AcademicRecordRepository extends JpaRepository<AcademicRecord, Long> {

    List<AcademicRecord> findByStudentIdOrderBySemester(Long studentId);

    Optional<AcademicRecord> findByStudentIdAndSemester(Long studentId, Integer semester);

    Optional<AcademicRecord> findByIdAndStudentId(Long id, Long studentId);
}
