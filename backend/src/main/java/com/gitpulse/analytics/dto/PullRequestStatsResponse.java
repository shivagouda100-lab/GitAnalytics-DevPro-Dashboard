package com.gitpulse.analytics.dto;

public record PullRequestStatsResponse(
    long open,
    long merged,
    long closed,
    double averageReviewTimeHours
) {
}
