package com.gitpulse.analytics.dto;

public record WeeklyStatResponse(
    String week,
    long commits,
    long pullRequests,
    long issuesResolved
) {
}
