package com.campusdrive.portal.service;

import com.campusdrive.portal.dto.EducationalQualificationRequest;
import com.campusdrive.portal.dto.EducationalQualificationResponse;
import com.campusdrive.portal.entity.EducationStatus;
import com.campusdrive.portal.entity.EducationalQualification;
import com.campusdrive.portal.entity.Student;
import com.campusdrive.portal.repository.EducationalQualificationRepository;
import com.campusdrive.portal.repository.StudentRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;

@Service
@Transactional(readOnly = true)
public class EducationalQualificationService {

    private static final int MIN_YEAR = 1950;

    private static final BigDecimal MAX_DECIMAL =
            new BigDecimal("999.99");

    private static final BigDecimal MAX_PERCENTAGE =
            new BigDecimal("100");

    private static final String DUPLICATE_MESSAGE =
            "An identical educational qualification already exists for this student";

    private static final String FINGERPRINT_CONSTRAINT =
            "uq_educational_qualification_fingerprint";

    private final EducationalQualificationRepository qualificationRepository;
    private final StudentRepository studentRepository;

    public EducationalQualificationService(
            EducationalQualificationRepository qualificationRepository,
            StudentRepository studentRepository) {

        this.qualificationRepository = qualificationRepository;
        this.studentRepository = studentRepository;
    }

    public List<EducationalQualificationResponse> getQualifications(
            Long studentId, Long requesterId, String role) {

        Student student = loadStudent(studentId);
        requireAccess(student, requesterId, role);

        return qualificationRepository.findByStudentId(studentId)
                .stream()
                .sorted(Comparator.comparing(
                                EducationalQualification::getStartYear,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(
                                EducationalQualification::getCompletionYear,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(
                                EducationalQualification::getId,
                                Comparator.nullsLast(Comparator.naturalOrder())))
                .map(EducationalQualificationResponse::new)
                .toList();
    }

    @Transactional
    public EducationalQualificationResponse createQualification(
            Long studentId, Long requesterId, String role,
            EducationalQualificationRequest req) {

        Student student = loadStudent(studentId);
        requireModify(student, requesterId, role);

        EducationalQualification qualification =
                new EducationalQualification();

        qualification.setStudent(student);

        applyRequest(qualification, req);

        String fingerprint = qualification.computeFingerprint();

        if (qualificationRepository
                .existsByStudentIdAndQualificationFingerprint(
                        studentId, fingerprint)) {

            throw new IllegalStateException(DUPLICATE_MESSAGE);
        }

        return saveQualification(qualification);
    }

    @Transactional
    public EducationalQualificationResponse updateQualification(
            Long studentId, Long qualificationId,
            Long requesterId, String role,
            EducationalQualificationRequest req) {

        Student student = loadStudent(studentId);
        requireModify(student, requesterId, role);

        EducationalQualification qualification =
                qualificationRepository
                        .findByIdAndStudentId(qualificationId, studentId)
                        .orElseThrow(() -> new NoSuchElementException(
                                "Educational qualification not found"));

        List<Object> beforeFields = materialFields(qualification);

        // Validate the proposed values without changing the managed entity.
        EducationalQualification candidate =
                new EducationalQualification();

        applyRequest(candidate, req);

        String fingerprint = candidate.computeFingerprint();

        if (qualificationRepository
                .existsByStudentIdAndQualificationFingerprintAndIdNot(
                        studentId, fingerprint, qualificationId)) {

            throw new IllegalStateException(DUPLICATE_MESSAGE);
        }

        applyRequest(qualification, req);

        if (!beforeFields.equals(materialFields(qualification))) {
            qualification.setVerificationStatus("UNVERIFIED");
            qualification.setVerifiedByCollegeId(null);
            qualification.setVerifiedAt(null);
        }

        return saveQualification(qualification);
    }

    @Transactional
    public void deleteQualification(
            Long studentId, Long qualificationId,
            Long requesterId, String role) {

        Student student = loadStudent(studentId);
        requireModify(student, requesterId, role);

        EducationalQualification qualification =
                qualificationRepository
                        .findByIdAndStudentId(qualificationId, studentId)
                        .orElseThrow(() -> new NoSuchElementException(
                                "Educational qualification not found"));

        qualificationRepository.delete(qualification);
    }

    @Transactional
    public EducationalQualificationResponse verifyQualification(
            Long studentId, Long qualificationId,
            Long requesterId, String role, String status) {

        Student student = loadStudent(studentId);
        requireModify(student, requesterId, role);

        EducationalQualification qualification =
                qualificationRepository
                        .findByIdAndStudentId(qualificationId, studentId)
                        .orElseThrow(() -> new NoSuchElementException(
                                "Educational qualification not found"));

        String normalized =
                ProfileValidation.normalizeVerificationStatus(status);

        if (normalized == null) {
            throw new IllegalArgumentException("status is required");
        }

        qualification.setVerificationStatus(normalized);

        if ("VERIFIED".equals(normalized)) {
            qualification.setVerifiedByCollegeId(requesterId);
            qualification.setVerifiedAt(LocalDateTime.now());
        } else {
            qualification.setVerifiedByCollegeId(null);
            qualification.setVerifiedAt(null);
        }

        return saveQualification(qualification);
    }

    private void applyRequest(
            EducationalQualification qualification,
            EducationalQualificationRequest req) {

        if (req.getQualificationType() == null) {
            throw new IllegalArgumentException(
                    "qualificationType is required");
        }

        if (req.getStatus() == null) {
            throw new IllegalArgumentException("status is required");
        }

        qualification.setQualificationType(req.getQualificationType());

        qualification.setDegreeTitle(
                ProfileValidation.cleanRequiredText(
                        req.getDegreeTitle(), "degreeTitle", 200));

        qualification.setInstitutionName(
                ProfileValidation.cleanRequiredText(
                        req.getInstitutionName(), "institutionName", 255));

        qualification.setBoardOrUniversity(
                ProfileValidation.cleanOptionalText(
                        req.getBoardOrUniversity(),
                        "boardOrUniversity", 255));

        qualification.setFieldOfStudy(
                ProfileValidation.cleanOptionalText(
                        req.getFieldOfStudy(), "fieldOfStudy", 150));

        qualification.setDescription(
                ProfileValidation.cleanOptionalText(
                        req.getDescription(), "description", 4000));

        qualification.setStatus(req.getStatus());

        int currentYear = LocalDate.now().getYear();

        Integer startYear = validateYear(
                req.getStartYear(), "startYear", currentYear);

        Integer completionYear = validateYear(
                req.getCompletionYear(), "completionYear",
                currentYear + 10);

        if (startYear != null && completionYear != null
                && completionYear < startYear) {

            throw new IllegalArgumentException(
                    "completionYear cannot be before startYear");
        }

        if (req.getStatus() == EducationStatus.COMPLETED) {

            if (completionYear == null) {
                throw new IllegalArgumentException(
                        "completionYear is required for completed qualifications");
            }

            if (completionYear > currentYear) {
                throw new IllegalArgumentException(
                        "Completed qualifications cannot have a future completionYear");
            }
        }

        if (req.getStatus() == EducationStatus.DISCONTINUED
                && completionYear != null
                && completionYear > currentYear) {

            throw new IllegalArgumentException(
                    "Discontinued qualifications cannot have a future completionYear");
        }

        qualification.setStartYear(startYear);
        qualification.setCompletionYear(completionYear);

        // Validate raw values before rounding.
        BigDecimal percentage = req.getPercentage();
        BigDecimal cgpa = req.getCgpa();
        BigDecimal maxCgpa = req.getMaxCgpa();

        validateDecimal(percentage, "percentage", MAX_PERCENTAGE);
        validateDecimal(cgpa, "cgpa", MAX_DECIMAL);
        validateDecimal(maxCgpa, "maxCgpa", MAX_DECIMAL);

        if (maxCgpa != null
                && maxCgpa.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "maxCgpa must be greater than 0");
        }

        if (cgpa != null) {

            BigDecimal effectiveMax = maxCgpa == null
                    ? BigDecimal.TEN : maxCgpa;

            if (cgpa.compareTo(effectiveMax) > 0) {
                throw new IllegalArgumentException(
                        "cgpa cannot exceed maxCgpa");
            }
        }

        BigDecimal roundedMaxCgpa = roundDecimal(maxCgpa);

        if (roundedMaxCgpa != null
                && roundedMaxCgpa.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "maxCgpa must remain greater than 0 at two decimal places");
        }

        qualification.setPercentage(roundDecimal(percentage));
        qualification.setCgpa(roundDecimal(cgpa));
        qualification.setMaxCgpa(roundedMaxCgpa);
    }

    private Integer validateYear(
            Integer year, String field, int maximumYear) {

        if (year == null) {
            return null;
        }

        if (year < MIN_YEAR || year > maximumYear) {
            throw new IllegalArgumentException(
                    field + " must be between "
                            + MIN_YEAR + " and " + maximumYear);
        }

        return year;
    }

    private void validateDecimal(
            BigDecimal value, String field, BigDecimal maximum) {

        if (value == null) {
            return;
        }

        if (value.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    field + " must be non-negative");
        }

        if (value.compareTo(maximum) > 0) {
            throw new IllegalArgumentException(
                    field + " cannot exceed " + maximum.toPlainString());
        }
    }

    private BigDecimal roundDecimal(BigDecimal value) {
        return value == null
                ? null
                : value.setScale(2, RoundingMode.HALF_UP);
    }

    private EducationalQualificationResponse saveQualification(
            EducationalQualification qualification) {

        try {
            return new EducationalQualificationResponse(
                    qualificationRepository.saveAndFlush(qualification));

        } catch (DataIntegrityViolationException ex) {

            if (isFingerprintConstraintViolation(ex)) {
                throw new IllegalStateException(
                        DUPLICATE_MESSAGE, ex);
            }

            // Do not misclassify unrelated database errors as duplicates.
            throw ex;
        }
    }

    private boolean isFingerprintConstraintViolation(Throwable error) {

        Throwable current = error;

        while (current != null) {

            if (current instanceof
                    org.hibernate.exception.ConstraintViolationException violation) {

                String constraintName = violation.getConstraintName();

                if (constraintName != null
                        && constraintName.toLowerCase(Locale.ROOT)
                                .contains(FINGERPRINT_CONSTRAINT)) {

                    return true;
                }
            }

            if (current.getCause() == current) {
                break;
            }

            current = current.getCause();
        }

        return false;
    }

    private Student loadStudent(Long studentId) {

        return studentRepository.findById(studentId)
                .orElseThrow(() ->
                        new NoSuchElementException("Student not found"));
    }

    private void requireModify(
            Student student, Long requesterId, String role) {

        if (!"COLLEGE".equals(role)
                || student.getCollege() == null
                || !student.getCollege().getId().equals(requesterId)) {

            throw new AccessDeniedException(
                    "Access denied: only the owning college may modify educational qualifications");
        }
    }

    private void requireAccess(
            Student student, Long requesterId, String role) {

        switch (role) {

            case "STUDENT" -> {
                if (!student.getId().equals(requesterId)) {
                    throw new AccessDeniedException("Access denied");
                }
            }

            case "COLLEGE" -> {
                if (student.getCollege() == null
                        || !student.getCollege().getId().equals(requesterId)) {

                    throw new AccessDeniedException("Access denied");
                }
            }

            default -> throw new AccessDeniedException("Access denied");
        }
    }

    private List<Object> materialFields(EducationalQualification q) {

        return Arrays.asList(
                q.getQualificationType(),
                q.getDegreeTitle(),
                q.getInstitutionName(),
                q.getBoardOrUniversity(),
                q.getFieldOfStudy(),
                q.getStartYear(),
                q.getCompletionYear(),
                q.getStatus(),
                q.getPercentage(),
                q.getCgpa(),
                q.getMaxCgpa(),
                q.getDescription());
    }
}
