package com.campusdrive.portal.dto;

import lombok.Getter;

import java.util.List;

@Getter
public class ProfileCompletenessResponse {
    private final int score;
    private final List<String> missingSections;
    private final List<String> suggestions;

    public ProfileCompletenessResponse(int score, List<String> missingSections, List<String> suggestions) {
        this.score = score;
        this.missingSections = missingSections;
        this.suggestions = suggestions;
    }
}
