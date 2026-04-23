package com.gitpulse.analytics.dto;

public record DashboardKpiResponse(
    long totalCommitsThisMonth,
    long pullRequestsOpen,
    long pullRequestsClosed,
    long issuesResolvedThisMonth,
    double velocityCommitsPerWeek
) {
}
