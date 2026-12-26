package com.campusdrive.portal.dto;

import lombok.Getter;

import java.util.List;

@Getter
public class CategoryBreakdown {

    private final String category;
    private final String label;
    private final int earnedPoints;
    private final int maxPoints;
    private final List<String> missingCriteria;

    public CategoryBreakdown(
            String category,
            String label,
            int earnedPoints,
            int maxPoints,
            List<String> missingCriteria) {

        this.category = category;
        this.label = label;
        this.earnedPoints = earnedPoints;
        this.maxPoints = maxPoints;
        this.missingCriteria = List.copyOf(missingCriteria);
    }
}