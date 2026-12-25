package com.campusdrive.portal.repository;

import com.campusdrive.portal.entity.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface JobRepository extends JpaRepository<Job, Long> {

    Optional<Job> findByCampusDriveId(Long campusDriveId);

    @Query("select j from Job j join fetch j.campusDrive cd join fetch cd.company join fetch cd.college")
    List<Job> findAllWithDrive();

    @Query("select j from Job j join fetch j.campusDrive cd join fetch cd.company join fetch cd.college where cd.company.id = :companyId")
    List<Job> findByCampusDriveCompanyId(@Param("companyId") Long companyId);

    @Query("select j from Job j join fetch j.campusDrive cd join fetch cd.company join fetch cd.college where cd.college.id = :collegeId")
    List<Job> findByCampusDriveCollegeId(@Param("collegeId") Long collegeId);

    @EntityGraph(attributePaths = {"campusDrive", "campusDrive.company", "campusDrive.college"})
    @Query(value = "select j from Job j join j.campusDrive cd join cd.company co join cd.college col " +
            "where cd.college.id = :collegeId " +
            "and (:title is null or lower(j.title) like lower(concat('%', :title, '%'))) " +
            "and (:company is null or lower(co.name) like lower(concat('%', :company, '%'))) " +
            "and (:location is null or lower(j.location) like lower(concat('%', :location, '%'))) " +
            "and (:employmentType is null or j.employmentType = :employmentType) " +
            "and (:workMode is null or j.workMode = :workMode) " +
            "and (:status is null or j.status = :status) " +
            "and (:minSalary is null or j.maxSalary is null or j.maxSalary >= :minSalary) " +
            "and (:maxSalary is null or j.minSalary is null or j.minSalary <= :maxSalary) " +
            "and (:skill is null or lower(j.requiredSkills) like lower(concat('%', :skill, '%'))) " +
            "and (:deadlineBefore is null or j.applicationDeadline <= :deadlineBefore) " +
            "and (:deadlineAfter is null or j.applicationDeadline >= :deadlineAfter)",
            countQuery = "select count(j) from Job j join j.campusDrive cd join cd.company co join cd.college col " +
                    "where cd.college.id = :collegeId " +
                    "and (:title is null or lower(j.title) like lower(concat('%', :title, '%'))) " +
                    "and (:company is null or lower(co.name) like lower(concat('%', :company, '%'))) " +
                    "and (:location is null or lower(j.location) like lower(concat('%', :location, '%'))) " +
                    "and (:employmentType is null or j.employmentType = :employmentType) " +
                    "and (:workMode is null or j.workMode = :workMode) " +
                    "and (:status is null or j.status = :status) " +
                    "and (:minSalary is null or j.maxSalary is null or j.maxSalary >= :minSalary) " +
                    "and (:maxSalary is null or j.minSalary is null or j.minSalary <= :maxSalary) " +
                    "and (:skill is null or lower(j.requiredSkills) like lower(concat('%', :skill, '%'))) " +
                    "and (:deadlineBefore is null or j.applicationDeadline <= :deadlineBefore) " +
                    "and (:deadlineAfter is null or j.applicationDeadline >= :deadlineAfter)")
    Page<Job> searchForCollege(@Param("collegeId") Long collegeId,
                               @Param("title") String title,
                               @Param("company") String company,
                               @Param("location") String location,
                               @Param("employmentType") EmploymentType employmentType,
                               @Param("workMode") WorkMode workMode,
                               @Param("status") JobStatus status,
                               @Param("minSalary") Long minSalary,
                               @Param("maxSalary") Long maxSalary,
                               @Param("skill") String skill,
                               @Param("deadlineBefore") LocalDateTime deadlineBefore,
                               @Param("deadlineAfter") LocalDateTime deadlineAfter,
                               Pageable pageable);

    @EntityGraph(attributePaths = {"campusDrive", "campusDrive.company", "campusDrive.college"})
    @Query("select j from Job j join j.campusDrive cd join cd.company co join cd.college col " +
            "where cd.college.id = :collegeId " +
            "and (:title is null or lower(j.title) like lower(concat('%', :title, '%'))) " +
            "and (:company is null or lower(co.name) like lower(concat('%', :company, '%'))) " +
            "and (:location is null or lower(j.location) like lower(concat('%', :location, '%'))) " +
            "and (:employmentType is null or j.employmentType = :employmentType) " +
            "and (:workMode is null or j.workMode = :workMode) " +
            "and (:status is null or j.status = :status) " +
            "and (:minSalary is null or j.maxSalary is null or j.maxSalary >= :minSalary) " +
            "and (:maxSalary is null or j.minSalary is null or j.minSalary <= :maxSalary) " +
            "and (:skill is null or lower(j.requiredSkills) like lower(concat('%', :skill, '%'))) " +
            "and (:deadlineBefore is null or j.applicationDeadline <= :deadlineBefore) " +
            "and (:deadlineAfter is null or j.applicationDeadline >= :deadlineAfter)")
    List<Job> searchAllForCollege(@Param("collegeId") Long collegeId,
                                  @Param("title") String title,
                                  @Param("company") String company,
                                  @Param("location") String location,
                                  @Param("employmentType") EmploymentType employmentType,
                                  @Param("workMode") WorkMode workMode,
                                  @Param("status") JobStatus status,
                                  @Param("minSalary") Long minSalary,
                                  @Param("maxSalary") Long maxSalary,
                                  @Param("skill") String skill,
                                  @Param("deadlineBefore") LocalDateTime deadlineBefore,
                                  @Param("deadlineAfter") LocalDateTime deadlineAfter);

    @EntityGraph(attributePaths = {"campusDrive", "campusDrive.company", "campusDrive.college"})
    @Query(value = "select j from Job j join j.campusDrive cd join cd.company co join cd.college col " +
            "where cd.company.id = :companyId " +
            "and (:title is null or lower(j.title) like lower(concat('%', :title, '%'))) " +
            "and (:company is null or lower(co.name) like lower(concat('%', :company, '%'))) " +
            "and (:location is null or lower(j.location) like lower(concat('%', :location, '%'))) " +
            "and (:employmentType is null or j.employmentType = :employmentType) " +
            "and (:workMode is null or j.workMode = :workMode) " +
            "and (:status is null or j.status = :status) " +
            "and (:minSalary is null or j.maxSalary is null or j.maxSalary >= :minSalary) " +
            "and (:maxSalary is null or j.minSalary is null or j.minSalary <= :maxSalary) " +
            "and (:skill is null or lower(j.requiredSkills) like lower(concat('%', :skill, '%'))) " +
            "and (:deadlineBefore is null or j.applicationDeadline <= :deadlineBefore) " +
            "and (:deadlineAfter is null or j.applicationDeadline >= :deadlineAfter)",
            countQuery = "select count(j) from Job j join j.campusDrive cd join cd.company co join cd.college col " +
                    "where cd.company.id = :companyId " +
                    "and (:title is null or lower(j.title) like lower(concat('%', :title, '%'))) " +
                    "and (:company is null or lower(co.name) like lower(concat('%', :company, '%'))) " +
                    "and (:location is null or lower(j.location) like lower(concat('%', :location, '%'))) " +
                    "and (:employmentType is null or j.employmentType = :employmentType) " +
                    "and (:workMode is null or j.workMode = :workMode) " +
                    "and (:status is null or j.status = :status) " +
                    "and (:minSalary is null or j.maxSalary is null or j.maxSalary >= :minSalary) " +
                    "and (:maxSalary is null or j.minSalary is null or j.minSalary <= :maxSalary) " +
                    "and (:skill is null or lower(j.requiredSkills) like lower(concat('%', :skill, '%'))) " +
                    "and (:deadlineBefore is null or j.applicationDeadline <= :deadlineBefore) " +
                    "and (:deadlineAfter is null or j.applicationDeadline >= :deadlineAfter)")
    Page<Job> searchForCompany(@Param("companyId") Long companyId,
                               @Param("title") String title,
                               @Param("company") String company,
                               @Param("location") String location,
                               @Param("employmentType") EmploymentType employmentType,
                               @Param("workMode") WorkMode workMode,
                               @Param("status") JobStatus status,
                               @Param("minSalary") Long minSalary,
                               @Param("maxSalary") Long maxSalary,
                               @Param("skill") String skill,
                               @Param("deadlineBefore") LocalDateTime deadlineBefore,
                               @Param("deadlineAfter") LocalDateTime deadlineAfter,
                               Pageable pageable);

    @Query("select j from Job j join fetch j.campusDrive cd join fetch cd.company join fetch cd.college " +
            "where cd.college.id = :collegeId and j.status = com.campusdrive.portal.entity.JobStatus.PUBLISHED")
    List<Job> findPublishedForCollege(@Param("collegeId") Long collegeId);

    List<Job> findByStatusAndApplicationDeadlineBefore(JobStatus status, LocalDateTime now);
}
