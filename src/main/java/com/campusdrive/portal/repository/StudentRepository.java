package com.campusdrive.portal.repository;

import com.campusdrive.portal.entity.Student;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByEmail(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByCollegeIdAndEnrollmentNumberIgnoreCase(Long collegeId, String enrollmentNumber);
    boolean existsByCollegeIdAndEnrollmentNumberIgnoreCaseAndIdNot(Long collegeId, String enrollmentNumber, Long id);

    @Query("select s from Student s join fetch s.college where s.college.id = :collegeId")
    List<Student> findByCollegeId(@Param("collegeId") Long collegeId);

    @Query(value = "select s from Student s join s.college c " +
            "where c.id = :collegeId " +
            "and (:name is null or lower(s.name) like lower(concat('%', :name, '%'))) " +
            "and (:minCgpa is null or s.cgpa >= :minCgpa) " +
            "and (:maxCgpa is null or s.cgpa <= :maxCgpa)",
            countQuery = "select count(s) from Student s join s.college c " +
                    "where c.id = :collegeId " +
                    "and (:name is null or lower(s.name) like lower(concat('%', :name, '%'))) " +
                    "and (:minCgpa is null or s.cgpa >= :minCgpa) " +
                    "and (:maxCgpa is null or s.cgpa <= :maxCgpa)")
    Page<Student> searchForCollege(@Param("collegeId") Long collegeId,
                                   @Param("name") String name,
                                   @Param("minCgpa") Double minCgpa,
                                   @Param("maxCgpa") Double maxCgpa,
                                   Pageable pageable);
}