package com.campusdrive.portal.service;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;

final class ProfileValidation {

    private static final int MIN_GRADUATION_YEAR = 1950;
    private static final int MAX_GRADUATION_YEAR = LocalDate.now().getYear() + 10;
    private static final int MAX_SEMESTER = 12;

    private ProfileValidation() {}

    static String cleanOptionalText(String value, String field, int maxLength) {
        if (value == null) return null;
        String trimmed = value.trim();
        if (trimmed.isEmpty()) return null;
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(field + " must not exceed " + maxLength + " characters");
        }
        return trimmed;
    }

    static String cleanRequiredText(String value, String field, int maxLength) {
        String cleaned = cleanOptionalText(value, field, maxLength);
        if (cleaned == null) {
            throw new IllegalArgumentException(field + " is required");
        }
        return cleaned;
    }

    static String cleanEmail(String value) {
        String cleaned = cleanOptionalText(value, "contactEmail", 255);
        if (cleaned == null) return null;
        if (!cleaned.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("contactEmail must be a valid email address");
        }
        return cleaned;
    }

    static String cleanHttpUrl(String value, String field) {
        String cleaned = cleanOptionalText(value, field, 500);
        if (cleaned == null) return null;
        try {
            URI uri = new URI(cleaned);
            String scheme = uri.getScheme();
            boolean httpOrHttps = "http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme);
            if (scheme == null || !httpOrHttps || uri.isOpaque()
                    || uri.getHost() == null || uri.getHost().isBlank()
                    || uri.getRawUserInfo() != null) {
                throw new IllegalArgumentException(field + " must be a valid HTTP or HTTPS URL");
            }
            return cleaned;
        } catch (URISyntaxException ex) {
            throw new IllegalArgumentException(field + " must be a valid HTTP or HTTPS URL");
        }
    }

    static LocalDateTime cleanAvailability(LocalDateTime value) {
        return value;
    }

    static void validateCgpa(Double cgpa) {
        if (cgpa == null) return;
        if (cgpa.isNaN() || cgpa.isInfinite() || cgpa < 0 || cgpa > 10) {
            throw new IllegalArgumentException("CGPA must be between 0 and 10");
        }
    }

    static BigDecimal validateGrade(BigDecimal value, String field) {
        if (value == null) return null;
        if (value.compareTo(BigDecimal.ZERO) < 0 || value.compareTo(BigDecimal.TEN) > 0) {
            throw new IllegalArgumentException(field + " must be between 0 and 10");
        }
        return value.setScale(2, java.math.RoundingMode.HALF_UP);
    }

    static Integer validateSemester(Integer semester) {
        if (semester == null) return null;
        if (semester < 1 || semester > MAX_SEMESTER) {
            throw new IllegalArgumentException("semester must be between 1 and " + MAX_SEMESTER);
        }
        return semester;
    }

    static Integer validateGraduationYear(Integer year) {
        return validateYear(year, "graduationYear");
    }

    static Integer validateYear(Integer year, String field) {
        if (year == null) return null;
        if (year < MIN_GRADUATION_YEAR || year > MAX_GRADUATION_YEAR) {
            throw new IllegalArgumentException(field + " must be between " + MIN_GRADUATION_YEAR + " and " + MAX_GRADUATION_YEAR);
        }
        return year;
    }

    static BigDecimal validatePercentage(BigDecimal value) {
        if (value == null) return null;
        if (value.compareTo(BigDecimal.ZERO) < 0 || value.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("percentage must be between 0 and 100");
        }
        return value.setScale(2, java.math.RoundingMode.HALF_UP);
    }

    static Integer validateNonNegative(Integer value, String field) {
        if (value == null) return null;
        if (value < 0) {
            throw new IllegalArgumentException(field + " must be non-negative");
        }
        return value;
    }

    static String normalizeEnrollmentNumber(String value) {
        String cleaned = cleanOptionalText(value, "enrollmentNumber", 100);
        return cleaned == null ? null : cleaned.toUpperCase(Locale.ROOT);
    }

    static String normalizeVerificationStatus(String status) {
        if (status == null) return null;
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        if (!"UNVERIFIED".equals(normalized) && !"VERIFIED".equals(normalized) && !"REJECTED".equals(normalized)) {
            throw new IllegalArgumentException("academicVerificationStatus must be UNVERIFIED, VERIFIED, or REJECTED");
        }
        return normalized;
    }
}
