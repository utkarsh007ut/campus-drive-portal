package com.campusdrive.portal.dto;

import lombok.Getter;

import java.util.List;

@Getter
public class ProfileCompletenessResponse {
    private final int score;
    private final List<String> missingSections;
    private final List<String> suggestions;
    private final int maxScore;
    private final int scoringVersion;
    private final List<CategoryBreakdown> categories;
    private final List<Recommendation> recommendations;
    private final AcademicVerificationSummary academicVerification;

    public ProfileCompletenessResponse(int score, List<String> missingSections, List<String> suggestions,
                                       int maxScore, int scoringVersion,
                                       List<CategoryBreakdown> categories,
                                       List<Recommendation> recommendations,
                                       AcademicVerificationSummary academicVerification) {
        this.score = score;
        this.missingSections = missingSections;
        this.suggestions = suggestions;
        this.maxScore = maxScore;
        this.scoringVersion = scoringVersion;
        this.categories = categories;
        this.recommendations = recommendations;
        this.academicVerification = academicVerification;
    }
}