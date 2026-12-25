package com.campusdrive.portal.dto;

public record JobStatsResponse(
        Long jobId,
        Integer totalVacancies,
        long totalApplications,
        long shortlistedCandidates,
        long forwardedCandidates,
        long selectedCandidates,
        Integer remainingVacancies
) {
}
