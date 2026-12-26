package com.campusdrive.portal.dto;

import lombok.Getter;

@Getter
public class Recommendation {
    private final String code;
    private final String category;
    private final String responsibleRole;
    private final String message;
    private final int pointsAvailable;

    public Recommendation(String code, String category, String responsibleRole, String message, int pointsAvailable) {
        this.code = code;
        this.category = category;
        this.responsibleRole = responsibleRole;
        this.message = message;
        this.pointsAvailable = pointsAvailable;
    }
}
