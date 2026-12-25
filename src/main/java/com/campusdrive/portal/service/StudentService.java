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
import com.campusdrive.portal.repository.StudentRepository;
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
    private final PasswordEncoder passwordEncoder;

    public StudentService(StudentRepository studentRepository, CollegeRepository collegeRepository,
                          AcademicRecordRepository academicRecordRepository,
                          PasswordEncoder passwordEncoder) {
        this.studentRepository = studentRepository;
        this.collegeRepository = collegeRepository;
        this.academicRecordRepository = academicRecordRepository;
        this.passwordEncoder = passwordEncoder;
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

        String enrollmentNumber = ProfileValidation.cleanOptionalText(req.getEnrollmentNumber(), "enrollmentNumber", 100);
        if (enrollmentNumber != null && studentRepository.existsByEnrollmentNumberIgnoreCaseAndIdNot(enrollmentNumber, studentId)) {
            throw new IllegalStateException("Enrollment number already in use");
        }
        student.setEnrollmentNumber(enrollmentNumber);
        student.setBranch(ProfileValidation.cleanOptionalText(req.getBranch(), "branch", 100));
        student.setSpecialization(ProfileValidation.cleanOptionalText(req.getSpecialization(), "specialization", 100));
        student.setGraduationYear(ProfileValidation.validateGraduationYear(req.getGraduationYear()));
        student.setCurrentSemester(ProfileValidation.validateSemester(req.getCurrentSemester()));
        ProfileValidation.validateCgpa(req.getCgpa());
        student.setCgpa(req.getCgpa());
        student.setActiveBacklogs(ProfileValidation.validateNonNegative(req.getActiveBacklogs(), "activeBacklogs"));
        student.setHistoricalBacklogs(ProfileValidation.validateNonNegative(req.getHistoricalBacklogs(), "historicalBacklogs"));
        student.setQualifications(ProfileValidation.cleanOptionalText(req.getQualifications(), "qualifications", 1000));
        String status = ProfileValidation.normalizeVerificationStatus(req.getAcademicVerificationStatus());
        if (status != null) {
            student.setAcademicVerificationStatus(status);
        }
        student.setUpdatedAt(LocalDateTime.now());

        return new StudentProfileResponse(studentRepository.save(student));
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
        String verificationStatus = ProfileValidation.normalizeVerificationStatus(req.getVerificationStatus());

        AcademicRecord record = academicRecordRepository.findByStudentIdAndSemester(studentId, semester)
                .orElseGet(() -> {
                    AcademicRecord r = new AcademicRecord();
                    r.setStudent(student);
                    r.setSemester(semester);
                    return r;
                });

        record.setAcademicYear(academicYear);
        record.setQualification(ProfileValidation.cleanOptionalText(req.getQualification(), "qualification", 100));
        record.setInstitution(ProfileValidation.cleanOptionalText(req.getInstitution(), "institution", 255));
        record.setCgpa(cgpa);
        record.setSgpa(sgpa);
        record.setPercentage(percentage);
        record.setBacklogs(backlogs != null ? backlogs : 0);
        record.setSubjectsPassed(subjectsPassed);
        record.setSubjectsTotal(subjectsTotal);
        if (verificationStatus != null) {
            record.setVerificationStatus(verificationStatus);
        }

        AcademicRecord saved = academicRecordRepository.save(record);
        return new AcademicRecordResponse(saved);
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

    public ProfileCompletenessResponse getProfileCompleteness(Long studentId, Long requesterId, String role) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        requireProfileAccess(student, requesterId, role);

        int score = 0;
        List<String> missing = new ArrayList<>();
        List<String> suggestions = new ArrayList<>();

        // Core identity (20 points)
        if (!isBlank(student.getName())) score += 10; else missing.add("name");
        if (!isBlank(student.getEmail())) score += 10; else missing.add("email");

        // Academic info (30 points) - authoritative values
        if (student.getBranch() != null && !student.getBranch().isBlank()) score += 8; else missing.add("branch");
        if (student.getGraduationYear() != null) score += 7; else missing.add("graduationYear");
        if (student.getCgpa() != null) score += 8; else missing.add("cgpa");
        if (student.getEnrollmentNumber() != null && !student.getEnrollmentNumber().isBlank()) score += 7; else missing.add("enrollmentNumber");

        // Profile details (25 points)
        if (!isBlank(student.getHeadline())) score += 8; else missing.add("headline");
        if (!isBlank(student.getCareerObjective())) score += 8; else missing.add("careerObjective");
        if (!isBlank(student.getContactEmail())) score += 9; else missing.add("contactEmail");

        // Links & preferences (25 points)
        if (!isBlank(student.getLinkedinProfile())) score += 8; else missing.add("linkedinProfile");
        if (!isBlank(student.getGithubProfile())) score += 8; else missing.add("githubProfile");
        if (!isBlank(student.getPreferredJobRoles())) score += 9; else missing.add("preferredJobRoles");

        if (score < 100) {
            suggestions.add("Complete missing profile sections to improve visibility to employers.");
            if (student.getCgpa() == null) suggestions.add("Add your CGPA - it is used for eligibility checks.");
            if (isBlank(student.getBranch())) suggestions.add("Add your branch - it is used for eligibility checks.");
        }

        return new ProfileCompletenessResponse(score, missing, suggestions);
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
