package com.campusdrive.portal.dto;

import lombok.Getter;

import java.util.List;

@Getter
public class StudentImportResult {
    private final int successful;
    private final int failed;
    private final int skipped;
    private final List<RowError> errors;

    public StudentImportResult(int successful, int failed, int skipped, List<RowError> errors) {
        this.successful = successful;
        this.failed = failed;
        this.skipped = skipped;
        this.errors = errors;
    }

    @Getter
    public static class RowError {
        private final int rowNumber;
        private final String field;
        private final String message;

        public RowError(int rowNumber, String field, String message) {
            this.rowNumber = rowNumber;
            this.field = field;
            this.message = message;
        }
    }
}
