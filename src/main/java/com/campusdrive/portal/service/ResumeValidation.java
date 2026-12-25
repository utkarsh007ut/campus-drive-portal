package com.campusdrive.portal.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

/**
 * Validation for uploaded resume files. Checks size, extension, MIME type and PDF
 * signature (magic bytes). A valid PDF signature is not a malware scan; it only
 * confirms the file begins with the PDF header.
 */
public final class ResumeValidation {

    private static final int MAX_EXTENSION_LENGTH = 10;
    private static final byte[] PDF_SIGNATURE = new byte[] {'%', 'P', 'D', 'F'};

    private ResumeValidation() {}

    public static void validatePdfFile(MultipartFile file, long maxSizeBytes) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Resume file is required");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new IllegalArgumentException("Resume filename is required");
        }

        // Extension check
        String extension = "";
        int dot = originalFilename.lastIndexOf('.');
        if (dot > 0 && dot < originalFilename.length() - 1) {
            extension = originalFilename.substring(dot + 1).toLowerCase();
        }
        if (!"pdf".equals(extension)) {
            throw new IllegalArgumentException("Only PDF files are allowed");
        }
        if (extension.length() > MAX_EXTENSION_LENGTH) {
            throw new IllegalArgumentException("Invalid file extension");
        }

        // Size check
        long size = file.getSize();
        if (size <= 0) {
            throw new IllegalArgumentException("Resume file must not be empty");
        }
        if (size > maxSizeBytes) {
            throw new IllegalArgumentException("Resume file exceeds maximum size of " + maxSizeBytes + " bytes");
        }

        // MIME type check (defensive; clients can lie, so signature check is authoritative)
        String contentType = file.getContentType();
        if (contentType != null && !"application/pdf".equals(contentType)) {
            throw new IllegalArgumentException("Invalid file type: expected application/pdf");
        }

        // PDF signature check - read the first bytes and confirm the PDF header
        try (InputStream stream = file.getInputStream()) {
            byte[] header = new byte[PDF_SIGNATURE.length];
            int read = stream.read(header);
            if (read < PDF_SIGNATURE.length || !matches(header, PDF_SIGNATURE)) {
                throw new IllegalArgumentException("File does not appear to be a valid PDF (bad signature)");
            }
        }
    }

    private static boolean matches(byte[] actual, byte[] expected) {
        for (int i = 0; i < expected.length; i++) {
            if (actual[i] != expected[i]) {
                return false;
            }
        }
        return true;
    }
}
