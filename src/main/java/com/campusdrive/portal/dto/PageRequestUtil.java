package com.campusdrive.portal.dto;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Map;
import java.util.Set;

public final class PageRequestUtil {
    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 10;
    public static final int MAX_SIZE = 50;

    private PageRequestUtil() {}

    public static Pageable build(int page, int size, String sortBy, String sortDir,
                                 Map<String, String> allowedSorts, String defaultSortKey) {
        if (page < 0) {
            throw new IllegalArgumentException("page must be >= 0");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new IllegalArgumentException("size must be between 1 and " + MAX_SIZE);
        }
        String key = (sortBy == null || sortBy.isBlank()) ? defaultSortKey : sortBy;
        String mapped = allowedSorts.get(key);
        if (mapped == null) {
            throw new IllegalArgumentException("Invalid sortBy value");
        }
        String dir = (sortDir == null || sortDir.isBlank()) ? "desc" : sortDir.toLowerCase();
        if (!dir.equals("asc") && !dir.equals("desc")) {
            throw new IllegalArgumentException("sortDir must be asc or desc");
        }
        Sort sort = dir.equals("asc") ? Sort.by(mapped).ascending() : Sort.by(mapped).descending();
        // stable tie-breaker
        sort = sort.and(Sort.by(Sort.Direction.DESC, "id"));
        return PageRequest.of(page, size, sort);
    }

    public static String normalizeSortBy(String sortBy, Map<String, String> allowedSorts, String defaultSortKey) {
        String key = (sortBy == null || sortBy.isBlank()) ? defaultSortKey : sortBy;
        if (!allowedSorts.containsKey(key)) {
            throw new IllegalArgumentException("Invalid sortBy value");
        }
        return key;
    }

    public static String normalizeSortDir(String sortDir) {
        String dir = (sortDir == null || sortDir.isBlank()) ? "desc" : sortDir.toLowerCase();
        if (!dir.equals("asc") && !dir.equals("desc")) {
            throw new IllegalArgumentException("sortDir must be asc or desc");
        }
        return dir;
    }
}
