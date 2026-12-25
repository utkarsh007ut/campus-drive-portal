package com.campusdrive.portal.dto;

import java.util.List;

public record JobRecommendationResponse(JobResponse job, String matchStatus, List<String> reasons) {
}
