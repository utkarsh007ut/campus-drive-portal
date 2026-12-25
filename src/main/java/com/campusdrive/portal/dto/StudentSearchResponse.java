package com.campusdrive.portal.dto;

import lombok.Getter;

import java.util.List;

@Getter
public class StudentSearchResponse {
    private final List<StudentProfileResponse> items;
    private final int page;
    private final int size;
    private final long totalItems;
    private final int totalPages;
    private final String sortBy;
    private final String sortDir;

    public StudentSearchResponse(List<StudentProfileResponse> items, int page, int size,
                                 long totalItems, int totalPages, String sortBy, String sortDir) {
        this.items = items;
        this.page = page;
        this.size = size;
        this.totalItems = totalItems;
        this.totalPages = totalPages;
        this.sortBy = sortBy;
        this.sortDir = sortDir;
    }
}
