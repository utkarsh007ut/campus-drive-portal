package com.campusdrive.portal.service;

import com.campusdrive.portal.dto.StudentImportResult;
import com.campusdrive.portal.entity.College;
import com.campusdrive.portal.entity.Student;
import com.campusdrive.portal.repository.CollegeRepository;
import com.campusdrive.portal.repository.StudentRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class StudentImportService {

    private static final int MAX_ROWS = 500;
    private static final int MAX_FILE_SIZE_BYTES = 2_000_000; // 2 MB

    private final StudentRepository studentRepository;
    private final CollegeRepository collegeRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthorizationService authorizationService;

    public StudentImportService(StudentRepository studentRepository,
                                CollegeRepository collegeRepository,
                                PasswordEncoder passwordEncoder,
                                AuthorizationService authorizationService) {
        this.studentRepository = studentRepository;
        this.collegeRepository = collegeRepository;
        this.passwordEncoder = passwordEncoder;
        this.authorizationService = authorizationService;
    }

    @Transactional
    public StudentImportResult importStudents(Long collegeId, Long requesterId, String role, MultipartFile file) throws IOException {
        if (!"COLLEGE".equals(role) || collegeId == null
        || !collegeId.equals(requesterId)) {
    throw new org.springframework.security.access.AccessDeniedException(
            "Access denied");
}

College college = collegeRepository.findById(collegeId)
        .orElseThrow(() -> new java.util.NoSuchElementException(
                "College not found"));

        validateFile(file);

        List<String[]> rows = parseCsv(file);
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("CSV file is empty");
        }

        // First row is the header
        String[] header = rows.get(0);
        int nameIdx = findColumn(header, "name");
        int emailIdx = findColumn(header, "email");
        int passwordIdx = findColumn(header, "password");
        int branchIdx = findColumn(header, "branch");
        int graduationYearIdx = findColumn(header, "graduationYear");
        int cgpaIdx = findColumn(header, "cgpa");

        if (nameIdx < 0 || emailIdx < 0) {
            throw new IllegalArgumentException("CSV must contain at least 'name' and 'email' columns");
        }

        List<StudentImportResult.RowError> errors = new ArrayList<>();
        int successful = 0;
        int failed = 0;
        int skipped = 0;

        // Track emails seen within this CSV to detect duplicates within the file
        java.util.Set<String> seenEmails = new java.util.HashSet<>();

        for (int i = 1; i < rows.size(); i++) {
            String[] row = rows.get(i);
            int rowNumber = i + 1; // 1-based, header is row 1

            // Skip fully blank rows
            if (isBlankRow(row)) {
                skipped++;
                continue;
            }

            if (rowNumber > MAX_ROWS) {
                errors.add(new StudentImportResult.RowError(rowNumber, "row", "Row limit of " + MAX_ROWS + " exceeded"));
                failed++;
                continue;
            }

            try {
                String name = safeGet(row, nameIdx);
                String email = safeGet(row, emailIdx);
                String password = safeGet(row, passwordIdx);
                String branch = safeGet(row, branchIdx);
                String graduationYearStr = safeGet(row, graduationYearIdx);
                String cgpaStr = safeGet(row, cgpaIdx);

                // Row-specific validation
                if (name == null || name.isBlank()) {
                    errors.add(new StudentImportResult.RowError(rowNumber, "name", "Name is required"));
                    failed++;
                    continue;
                }
                if (email == null || email.isBlank()) {
                    errors.add(new StudentImportResult.RowError(rowNumber, "email", "Email is required"));
                    failed++;
                    continue;
                }
                if (!isValidEmail(email)) {
                    errors.add(new StudentImportResult.RowError(rowNumber, "email", "Invalid email format"));
                    failed++;
                    continue;
                }

                String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

                // Duplicate detection within the CSV
                if (!seenEmails.add(normalizedEmail)) {
                    errors.add(new StudentImportResult.RowError(rowNumber, "email", "Duplicate email within this CSV file"));
                    failed++;
                    continue;
                }

                // Duplicate detection against the database
                if (studentRepository.existsByEmailIgnoreCase(normalizedEmail)) {
                    errors.add(new StudentImportResult.RowError(rowNumber, "email", "Email already exists in the database"));
                    failed++;
                    continue;
                }

                // Safe account provisioning: no predictable passwords. Generate a random
                // temporary password if none provided; the student must reset on first login.
                String rawPassword = (password == null || password.isBlank())
                        ? UUID.randomUUID().toString() + "Temp" + (int) (Math.random() * 10000)
                        : password;

                Student student = new Student();
                student.setName(name.trim());
                student.setEmail(normalizedEmail);
                student.setPassword(passwordEncoder.encode(rawPassword));
                student.setCollege(college);
                if (branch != null && !branch.isBlank()) student.setBranch(branch.trim());
                if (graduationYearStr != null && !graduationYearStr.isBlank()) {
                    try {
                        student.setGraduationYear(Integer.parseInt(graduationYearStr.trim()));
                    } catch (NumberFormatException e) {
                        errors.add(new StudentImportResult.RowError(rowNumber, "graduationYear", "Invalid graduation year"));
                        failed++;
                        continue;
                    }
                }
                if (cgpaStr != null && !cgpaStr.isBlank()) {
                    try {
                        student.setCgpa(Double.parseDouble(cgpaStr.trim()));
                    } catch (NumberFormatException e) {
                        errors.add(new StudentImportResult.RowError(rowNumber, "cgpa", "Invalid CGPA"));
                        failed++;
                        continue;
                    }
                }

                studentRepository.save(student);
                successful++;
            } catch (Exception e) {
                errors.add(new StudentImportResult.RowError(rowNumber, "row", e.getMessage()));
                failed++;
            }
        }

        return new StudentImportResult(successful, failed, skipped, errors);
    }

    /* ---------- helpers ---------- */
    private int findColumn(String[] header, String columnName) {
    for (int i = 0; i < header.length; i++) {
        String value = header[i];

        if (value != null) {
            value = value.replace("\uFEFF", "").trim();

            if (value.equalsIgnoreCase(columnName)) {
                return i;
            }
        }
    }

    return -1;
}

    private void validateFile(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File is required");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new IllegalArgumentException("File exceeds maximum size of " + MAX_FILE_SIZE_BYTES + " bytes");
        }
        String name = file.getOriginalFilename();
        if (name == null || !name.toLowerCase(Locale.ROOT).endsWith(".csv")) {
            throw new IllegalArgumentException("Only .csv files are allowed");
        }
    }

    private List<String[]> parseCsv(MultipartFile file) throws IOException {
        List<String[]> rows = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                rows.add(parseCsvLine(line));
            }
        }
        return rows;
    }

    /**
     * Parse a single CSV line handling quoted fields with embedded commas, escaped
     * quotes (""), and leading/trailing whitespace outside quotes.
     */
    private String[] parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++; // skip escaped quote
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else {
                if (c == '"') {
                    inQuotes = true;
                } else if (c == ',') {
                    fields.add(current.toString().trim());
                    current.setLength(0);
                } else {
                    current.append(c);
                }
            }
        }
        fields.add(current.toString().trim());
        return fields.toArray(new String[0]);
    }

    private String safeGet(String[] row, int idx) {
        if (idx < 0 || idx >= row.length) return null;
        return row[idx];
    }

    private boolean isBlankRow(String[] row) {
        for (String cell : row) {
            if (cell != null && !cell.isBlank()) return false;
        }
        return true;
    }

    private boolean isValidEmail(String email) {
        return email.contains("@") && email.indexOf('@') > 0 && email.lastIndexOf('.') > email.indexOf('@');
    }
}
