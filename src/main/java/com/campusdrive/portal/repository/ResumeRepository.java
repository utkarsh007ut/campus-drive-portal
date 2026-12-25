package com.campusdrive.portal.repository;

import com.campusdrive.portal.entity.Resume;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ResumeRepository extends JpaRepository<Resume, Long> {

    List<Resume> findByStudentIdAndDeletedFalse(Long studentId);

    Optional<Resume> findByIdAndDeletedFalse(Long id);

    @Query("select r from Resume r where r.student.id = :studentId and r.deleted = false and r.isActive = true")
    Optional<Resume> findActiveByStudentId(@Param("studentId") Long studentId);

    List<Resume> findByStudentIdAndDeletedFalseOrderByUploadTimestampDesc(Long studentId);

    @Query("update Resume r set r.isActive = false where r.student.id = :studentId and r.deleted = false")
    void deactivateAllForStudent(@Param("studentId") Long studentId);
}
