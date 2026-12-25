package com.campusdrive.portal.dto;

import java.util.List;

public record EligibilityResult(String overallStatus, List<EligibilityCriterionResult> criteria) {
}
