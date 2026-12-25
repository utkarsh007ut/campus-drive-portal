package com.campusdrive.portal.repository;

import com.campusdrive.portal.entity.Application;
import com.campusdrive.portal.entity.ApplicationStatus;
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

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    @Query("select a from Application a join fetch a.job j join fetch j.campusDrive cd join fetch cd.company join fetch cd.college join fetch a.student s join fetch s.college where j.id = :jobId")
    List<Application> findByJobId(@Param("jobId") Long jobId);

    @Query("select a from Application a join fetch a.job j join fetch j.campusDrive cd join fetch cd.company join fetch cd.college join fetch a.student s join fetch s.college where s.id = :studentId")
    List<Application> findByStudentId(@Param("studentId") Long studentId);

    Optional<Application> findByJobIdAndStudentId(Long jobId, Long studentId);

    @EntityGraph(attributePaths = {"job", "job.campusDrive", "job.campusDrive.company", "job.campusDrive.college", "student", "student.college"})
    @Query(value = "select a from Application a join a.job j join j.campusDrive cd join cd.company co join a.student s join s.college scol " +
            "where j.id = :jobId " +
            "and (:status is null or a.status = :status) " +
            "and (:studentName is null or lower(s.name) like lower(concat('%', :studentName, '%'))) " +
            "and (:fromDate is null or a.appliedAt >= :fromDate) " +
            "and (:toDate is null or a.appliedAt <= :toDate)",
            countQuery = "select count(a) from Application a join a.job j join a.student s " +
                    "where j.id = :jobId " +
                    "and (:status is null or a.status = :status) " +
                    "and (:studentName is null or lower(s.name) like lower(concat('%', :studentName, '%'))) " +
                    "and (:fromDate is null or a.appliedAt >= :fromDate) " +
                    "and (:toDate is null or a.appliedAt <= :toDate)")
    Page<Application> searchForJob(@Param("jobId") Long jobId,
                                   @Param("status") ApplicationStatus status,
                                   @Param("studentName") String studentName,
                                   @Param("fromDate") LocalDateTime fromDate,
                                   @Param("toDate") LocalDateTime toDate,
                                   Pageable pageable);

    @EntityGraph(attributePaths = {"job", "job.campusDrive", "job.campusDrive.company", "job.campusDrive.college", "student", "student.college"})
    @Query(value = "select a from Application a join a.job j join j.campusDrive cd join cd.company co join a.student s join s.college scol " +
            "where j.id = :jobId " +
            "and a.status in :statuses " +
            "and (:status is null or a.status = :status) " +
            "and (:studentName is null or lower(s.name) like lower(concat('%', :studentName, '%'))) " +
            "and (:fromDate is null or a.appliedAt >= :fromDate) " +
            "and (:toDate is null or a.appliedAt <= :toDate)",
            countQuery = "select count(a) from Application a join a.job j join a.student s " +
                    "where j.id = :jobId " +
                    "and a.status in :statuses " +
                    "and (:status is null or a.status = :status) " +
                    "and (:studentName is null or lower(s.name) like lower(concat('%', :studentName, '%'))) " +
                    "and (:fromDate is null or a.appliedAt >= :fromDate) " +
                    "and (:toDate is null or a.appliedAt <= :toDate)")
    Page<Application> searchForJobAndStatuses(@Param("jobId") Long jobId,
                                              @Param("statuses") Collection<ApplicationStatus> statuses,
                                              @Param("status") ApplicationStatus status,
                                              @Param("studentName") String studentName,
                                              @Param("fromDate") LocalDateTime fromDate,
                                              @Param("toDate") LocalDateTime toDate,
                                              Pageable pageable);

    @EntityGraph(attributePaths = {"job", "job.campusDrive", "job.campusDrive.company", "job.campusDrive.college", "student", "student.college"})
    @Query(value = "select a from Application a join a.job j join j.campusDrive cd join cd.company co join a.student s join s.college scol " +
            "where s.id = :studentId " +
            "and (:status is null or a.status = :status) " +
            "and (:company is null or lower(co.name) like lower(concat('%', :company, '%'))) " +
            "and (:fromDate is null or a.appliedAt >= :fromDate) " +
            "and (:toDate is null or a.appliedAt <= :toDate)",
            countQuery = "select count(a) from Application a join a.job j join j.campusDrive cd join cd.company co join a.student s " +
                    "where s.id = :studentId " +
                    "and (:status is null or a.status = :status) " +
                    "and (:company is null or lower(co.name) like lower(concat('%', :company, '%'))) " +
                    "and (:fromDate is null or a.appliedAt >= :fromDate) " +
                    "and (:toDate is null or a.appliedAt <= :toDate)")
    Page<Application> searchForStudent(@Param("studentId") Long studentId,
                                       @Param("status") ApplicationStatus status,
                                       @Param("company") String company,
                                       @Param("fromDate") LocalDateTime fromDate,
                                       @Param("toDate") LocalDateTime toDate,
                                       Pageable pageable);

    long countByJobId(Long jobId);
    long countByJobIdAndStatus(Long jobId, ApplicationStatus status);

    boolean existsByStudentId(Long studentId);

    @Query("select count(a) > 0 from Application a join a.job j join j.campusDrive cd join a.student s where s.id = :studentId and cd.company.id = :companyId and a.status in :statuses")
    boolean existsByStudentIdAndJob_CampusDrive_CompanyIdAndStatusIn(@Param("studentId") Long studentId,
                                                                     @Param("companyId") Long companyId,
                                                                     @Param("statuses") List<ApplicationStatus> statuses);
}