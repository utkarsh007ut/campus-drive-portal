package com.campusdrive.portal.service;

import com.campusdrive.portal.dto.AddStudentRequest;
import com.campusdrive.portal.dto.AcademicProfileUpdateRequest;
import com.campusdrive.portal.dto.AcademicRecordRequest;
import com.campusdrive.portal.dto.AcademicRecordResponse;
import com.campusdrive.portal.dto.PageRequestUtil;
import com.campusdrive.portal.dto.PageResponse;
import com.campusdrive.portal.dto.ProfileCompletenessResponse;
import com.campusdrive.portal.dto.StudentProfileUpdateRequest;
import com.campusdrive.portal.dto.StudentProfileResponse;
import com.campusdrive.portal.dto.StudentResponse;
import com.campusdrive.portal.entity.AcademicRecord;
import com.campusdrive.portal.entity.College;
import com.campusdrive.portal.entity.Student;
import com.campusdrive.portal.repository.AcademicRecordRepository;
import com.campusdrive.portal.repository.CollegeRepository;
import com.campusdrive.portal.repository.EducationalQualificationRepository;
import com.campusdrive.portal.repository.StudentRepository;
import com.campusdrive.portal.repository.StudentSkillRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class StudentService {

    private static final Map<String, String> STUDENT_SORTS = Map.of(
            "name", "name",
            "cgpa", "cgpa",
            "id", "id"
    );

    private final StudentRepository studentRepository;
    private final CollegeRepository collegeRepository;
    private final AcademicRecordRepository academicRecordRepository;
    private final EducationalQualificationRepository educationalQualificationRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final PasswordEncoder passwordEncoder;
    private final ProfileCompletenessService profileCompletenessService;

    public StudentService(StudentRepository studentRepository, CollegeRepository collegeRepository,
                          AcademicRecordRepository academicRecordRepository,
                          EducationalQualificationRepository educationalQualificationRepository,
                          StudentSkillRepository studentSkillRepository,
                          PasswordEncoder passwordEncoder,
                          ProfileCompletenessService profileCompletenessService) {
        this.studentRepository = studentRepository;
        this.collegeRepository = collegeRepository;
        this.academicRecordRepository = academicRecordRepository;
        this.educationalQualificationRepository = educationalQualificationRepository;
        this.studentSkillRepository = studentSkillRepository;
        this.passwordEncoder = passwordEncoder;
        this.profileCompletenessService = profileCompletenessService;
    }

    @Transactional
    public StudentResponse addStudent(Long collegeId, AddStudentRequest req) {
        College college = collegeRepository.findById(collegeId)
                .orElseThrow(() -> new IllegalArgumentException("College not found"));

        if (studentRepository.findByEmail(req.getEmail()).isPresent()) {
            throw new IllegalArgumentException("A student with this email already exists");
        }

        Student student = new Student();
        student.setName(req.getName());
        student.setEmail(req.getEmail());
        student.setPassword(passwordEncoder.encode(req.getPassword()));
        student.setCgpa(req.getCgpa());
        student.setSkills(req.getSkills());
        student.setCollege(college);

        Student saved = studentRepository.save(student);
        return new StudentResponse(saved);
    }

    public List<StudentResponse> getStudentsForCollege(Long collegeId) {
        return studentRepository.findByCollegeId(collegeId)
                .stream()
                .map(StudentResponse::new)
                .toList();
    }

    public PageResponse<StudentResponse> searchStudentsForCollege(Long collegeId, String name, Double minCgpa, Double maxCgpa,
                                                                  int page, int size, String sortBy, String sortDir) {
        if (minCgpa != null && (minCgpa.isNaN() || minCgpa.isInfinite() || minCgpa < 0 || minCgpa > 10)) {
            throw new IllegalArgumentException("minCgpa must be between 0 and 10");
        }
        if (maxCgpa != null && (maxCgpa.isNaN() || maxCgpa.isInfinite() || maxCgpa < 0 || maxCgpa > 10)) {
            throw new IllegalArgumentException("maxCgpa must be between 0 and 10");
        }
        if (minCgpa != null && maxCgpa != null && minCgpa > maxCgpa) {
            throw new IllegalArgumentException("minCgpa cannot be greater than maxCgpa");
        }
        Pageable pageable = PageRequestUtil.build(page, size, sortBy, sortDir, STUDENT_SORTS, "name");
        Page<Student> result = studentRepository.searchForCollege(collegeId, blankToNull(name), minCgpa, maxCgpa, pageable);
        String resolvedSortBy = PageRequestUtil.normalizeSortBy(sortBy, STUDENT_SORTS, "name");
        String resolvedSortDir = PageRequestUtil.normalizeSortDir(sortDir);
        List<StudentResponse> items = result.getContent().stream().map(StudentResponse::new).toList();
        return new PageResponse<>(items, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages(), resolvedSortBy, resolvedSortDir);
    }

    /* ---------- profile management ---------- */

    public StudentProfileResponse getProfile(Long studentId, Long requesterId, String role) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        requireProfileAccess(student, requesterId, role);
        return new StudentProfileResponse(student);
    }

    @Transactional
    public StudentProfileResponse updateProfile(Long studentId, Long requesterId, String role,
                                                StudentProfileUpdateRequest req) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        requireProfileOwns(student, requesterId, role);

        String fullName = ProfileValidation.cleanOptionalText(req.getFullName(), "fullName", 150);
        if (fullName != null) {
            student.setName(fullName);
        }
        student.setHeadline(ProfileValidation.cleanOptionalText(req.getHeadline(), "headline", 255));
        student.setCareerObjective(ProfileValidation.cleanOptionalText(req.getCareerObjective(), "careerObjective", 4000));
        student.setContactEmail(ProfileValidation.cleanEmail(req.getContactEmail()));
        student.setLinkedinProfile(ProfileValidation.cleanHttpUrl(req.getLinkedinProfile(), "linkedinProfile"));
        student.setGithubProfile(ProfileValidation.cleanHttpUrl(req.getGithubProfile(), "githubProfile"));
        student.setPortfolioUrl(ProfileValidation.cleanHttpUrl(req.getPortfolioUrl(), "portfolioUrl"));
        student.setPreferredJobRoles(ProfileValidation.cleanOptionalText(req.getPreferredJobRoles(), "preferredJobRoles", 500));
        student.setPreferredLocations(ProfileValidation.cleanOptionalText(req.getPreferredLocations(), "preferredLocations", 500));
        student.setPreferredWorkMode(req.getPreferredWorkMode());
        student.setPreferredEmploymentType(req.getPreferredEmploymentType());
        student.setPlacementAvailabilityStart(ProfileValidation.cleanAvailability(req.getPlacementAvailabilityStart()));
        student.setPreferredWorkSchedule(ProfileValidation.cleanOptionalText(req.getPreferredWorkSchedule(), "preferredWorkSchedule", 100));
        student.setUpdatedAt(LocalDateTime.now());

        Student saved = studentRepository.save(student);
        return new StudentProfileResponse(saved);
    }

    /* ---------- academic profile & records (college-controlled) ---------- */

    @Transactional
    public StudentProfileResponse updateAcademicProfile(Long studentId, Long requesterId, String role,
                                                        AcademicProfileUpdateRequest req) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        requireAcademicModify(student, requesterId, role);

        String enrollmentNumber = ProfileValidation.normalizeEnrollmentNumber(req.getEnrollmentNumber());
        Long collegeId = student.getCollege().getId();
        if (enrollmentNumber != null && studentRepository
                .existsByCollegeIdAndEnrollmentNumberIgnoreCaseAndIdNot(collegeId, enrollmentNumber, studentId)) {
            throw new IllegalStateException("Enrollment number already in use for this college");
        }
        String branch = ProfileValidation.cleanOptionalText(req.getBranch(), "branch", 100);
        String specialization = ProfileValidation.cleanOptionalText(req.getSpecialization(), "specialization", 100);
        Integer graduationYear = ProfileValidation.validateGraduationYear(req.getGraduationYear());
        Integer currentSemester = ProfileValidation.validateSemester(req.getCurrentSemester());
        ProfileValidation.validateCgpa(req.getCgpa());
        Double cgpa = req.getCgpa();
        Integer activeBacklogs = ProfileValidation.validateNonNegative(req.getActiveBacklogs(), "activeBacklogs");
        Integer historicalBacklogs = ProfileValidation.validateNonNegative(req.getHistoricalBacklogs(), "historicalBacklogs");
        String qualifications = ProfileValidation.cleanOptionalText(req.getQualifications(), "qualifications", 1000);

        String storedEnrollment = ProfileValidation.normalizeEnrollmentNumber(student.getEnrollmentNumber());
        boolean materialChange = !Objects.equals(storedEnrollment, enrollmentNumber)
                || !Objects.equals(student.getBranch(), branch)
                || !Objects.equals(student.getSpecialization(), specialization)
                || !Objects.equals(student.getGraduationYear(), graduationYear)
                || !Objects.equals(student.getCurrentSemester(), currentSemester)
                || !Objects.equals(student.getCgpa(), cgpa)
                || !Objects.equals(student.getActiveBacklogs(), activeBacklogs)
                || !Objects.equals(student.getHistoricalBacklogs(), historicalBacklogs)
                || !Objects.equals(student.getQualifications(), qualifications);

        if (materialChange) {
            invalidateAcademicVerification(student);
        }

        student.setEnrollmentNumber(enrollmentNumber);
        student.setBranch(branch);
        student.setSpecialization(specialization);
        student.setGraduationYear(graduationYear);
        student.setCurrentSemester(currentSemester);
        student.setCgpa(cgpa);
        student.setActiveBacklogs(activeBacklogs);
        student.setHistoricalBacklogs(historicalBacklogs);
        student.setQualifications(qualifications);
        student.setUpdatedAt(LocalDateTime.now());

        return new StudentProfileResponse(studentRepository.save(student));
    }

    @Transactional
    public StudentProfileResponse verifyAcademicProfile(Long studentId, Long requesterId, String role, String status) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        requireAcademicModify(student, requesterId, role);
        String normalized = ProfileValidation.normalizeVerificationStatus(status);
        if (normalized == null) {
            throw new IllegalArgumentException("status is required");
        }
        student.setAcademicVerificationStatus(normalized);
        if ("VERIFIED".equals(normalized)) {
            student.setAcademicVerifiedByCollegeId(requesterId);
            student.setAcademicVerifiedAt(LocalDateTime.now());
        } else {
            student.setAcademicVerifiedByCollegeId(null);
            student.setAcademicVerifiedAt(null);
        }
        student.setUpdatedAt(LocalDateTime.now());
        return new StudentProfileResponse(studentRepository.save(student));
    }

    private void invalidateAcademicVerification(Student student) {
        student.setAcademicVerificationStatus("UNVERIFIED");
        student.setAcademicVerifiedByCollegeId(null);
        student.setAcademicVerifiedAt(null);
    }

    public List<AcademicRecordResponse> getAcademicRecords(Long studentId, Long requesterId, String role) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        requireAcademicAccess(student, requesterId, role);
        return academicRecordRepository.findByStudentIdOrderBySemester(studentId).stream()
                .map(AcademicRecordResponse::new)
                .toList();
    }

    @Transactional
    public AcademicRecordResponse upsertAcademicRecord(Long studentId, Long requesterId, String role,
                                                       AcademicRecordRequest req) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        requireAcademicModify(student, requesterId, role); // only college can modify

        Integer semester = ProfileValidation.validateSemester(req.getSemester());
        if (semester == null) {
            throw new IllegalArgumentException("semester is required");
        }
        Integer academicYear = ProfileValidation.validateGraduationYear(req.getAcademicYear());
        Integer backlogs = ProfileValidation.validateNonNegative(req.getBacklogs(), "backlogs");
        Integer subjectsPassed = ProfileValidation.validateNonNegative(req.getSubjectsPassed(), "subjectsPassed");
        Integer subjectsTotal = ProfileValidation.validateNonNegative(req.getSubjectsTotal(), "subjectsTotal");
        if (subjectsPassed != null && subjectsTotal != null && subjectsPassed > subjectsTotal) {
            throw new IllegalArgumentException("subjectsPassed cannot exceed subjectsTotal");
        }
        BigDecimal cgpa = ProfileValidation.validateGrade(req.getCgpa(), "cgpa");
        BigDecimal sgpa = ProfileValidation.validateGrade(req.getSgpa(), "sgpa");
        BigDecimal percentage = req.getPercentage();
        if (percentage != null && (percentage.compareTo(BigDecimal.ZERO) < 0 || percentage.compareTo(BigDecimal.valueOf(100)) > 0)) {
            throw new IllegalArgumentException("percentage must be between 0 and 100");
        }
        if (percentage != null) {
            percentage = percentage.setScale(2, java.math.RoundingMode.HALF_UP);
        }
        String qualification = ProfileValidation.cleanOptionalText(req.getQualification(), "qualification", 100);
        String institution = ProfileValidation.cleanOptionalText(req.getInstitution(), "institution", 255);

        AcademicRecord record = academicRecordRepository.findByStudentIdAndSemester(studentId, semester)
                .orElseGet(() -> {
                    AcademicRecord r = new AcademicRecord();
                    r.setStudent(student);
                    r.setSemester(semester);
                    return r;
                });

        boolean materialChange = record.getId() == null
                || !Objects.equals(record.getAcademicYear(), academicYear)
                || !Objects.equals(record.getQualification(), qualification)
                || !Objects.equals(record.getInstitution(), institution)
                || !Objects.equals(record.getCgpa(), cgpa)
                || !Objects.equals(record.getSgpa(), sgpa)
                || !Objects.equals(record.getPercentage(), percentage)
                || !Objects.equals(record.getBacklogs(), backlogs)
                || !Objects.equals(record.getSubjectsPassed(), subjectsPassed)
                || !Objects.equals(record.getSubjectsTotal(), subjectsTotal);

        record.setAcademicYear(academicYear);
        record.setQualification(qualification);
        record.setInstitution(institution);
        record.setCgpa(cgpa);
        record.setSgpa(sgpa);
        record.setPercentage(percentage);
        record.setBacklogs(backlogs);
        record.setSubjectsPassed(subjectsPassed);
        record.setSubjectsTotal(subjectsTotal);

        if (materialChange) {
            record.setVerificationStatus("UNVERIFIED");
            record.setVerifiedByCollegeId(null);
            record.setVerifiedAt(null);
        }

        AcademicRecord saved = academicRecordRepository.save(record);
        return new AcademicRecordResponse(saved);
    }

    @Transactional
    public AcademicRecordResponse verifyAcademicRecord(Long studentId, Long recordId, Long requesterId, String role,
                                                       String status) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        requireAcademicModify(student, requesterId, role);
        AcademicRecord record = academicRecordRepository.findByIdAndStudentId(recordId, studentId)
                .orElseThrow(() -> new NoSuchElementException("Academic record not found"));
        String normalized = ProfileValidation.normalizeVerificationStatus(status);
        if (normalized == null) {
            throw new IllegalArgumentException("status is required");
        }
        record.setVerificationStatus(normalized);
        if ("VERIFIED".equals(normalized)) {
            record.setVerifiedByCollegeId(requesterId);
            record.setVerifiedAt(LocalDateTime.now());
        } else {
            record.setVerifiedByCollegeId(null);
            record.setVerifiedAt(null);
        }
        return new AcademicRecordResponse(academicRecordRepository.save(record));
    }

    @Transactional
    public void deleteAcademicRecord(Long studentId, Long recordId, Long requesterId, String role) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        requireAcademicModify(student, requesterId, role);
        AcademicRecord record = academicRecordRepository.findByIdAndStudentId(recordId, studentId)
                .orElseThrow(() -> new NoSuchElementException("Academic record not found"));
        academicRecordRepository.delete(record);
    }

    /* ---------- profile completeness ---------- */

    public ProfileCompletenessResponse getProfileCompleteness(
        Long studentId, Long requesterId, String role) {

    Student student = studentRepository.findById(studentId)
            .orElseThrow(() -> new java.util.NoSuchElementException(
                    "Student not found"));

    requireProfileAccess(student, requesterId, role);

    return profileCompletenessService.assess(student, role);
}

    /* ---------- authorization ---------- */

    private void requireProfileAccess(Student student, Long requesterId, String role) {
        switch (role) {
            case "STUDENT" -> {
                if (!student.getId().equals(requesterId)) {
                    throw new AccessDeniedException("Access denied");
                }
            }
            case "COLLEGE" -> {
                if (student.getCollege() == null || !student.getCollege().getId().equals(requesterId)) {
                    throw new AccessDeniedException("Access denied");
                }
            }
            default -> throw new AccessDeniedException("Access denied");
        }
    }

    private void requireProfileOwns(Student student, Long requesterId, String role) {
        if (!"STUDENT".equals(role) || !student.getId().equals(requesterId)) {
            throw new AccessDeniedException("Access denied");
        }
    }

    private void requireAcademicAccess(Student student, Long requesterId, String role) {
        switch (role) {
            case "STUDENT" -> {
                if (!student.getId().equals(requesterId)) {
                    throw new AccessDeniedException("Access denied");
                }
            }
            case "COLLEGE" -> {
                if (student.getCollege() == null || !student.getCollege().getId().equals(requesterId)) {
                    throw new AccessDeniedException("Access denied");
                }
            }
            default -> throw new AccessDeniedException("Access denied");
        }
    }

    /**
     * Academic records (CGPA, backlogs, branch, graduation year) are authoritative
     * eligibility criteria. Only the college may create or modify them; students
     * may only read their own.
     */
    private void requireAcademicModify(Student student, Long requesterId, String role) {
        if (!"COLLEGE".equals(role)
                || student.getCollege() == null
                || !student.getCollege().getId().equals(requesterId)) {
            throw new AccessDeniedException("Access denied: only the college may modify academic records");
        }
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private static boolean isBlank(String v) { return v == null || v.isBlank(); }
}
