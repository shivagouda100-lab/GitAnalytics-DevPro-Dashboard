package com.gitpulse.analytics.dto;

public record SyncResultResponse(
    int repositoriesSynced,
    int commitsSynced,
    int pullRequestsSynced,
    int issuesSynced,
    String syncedAt
) {
}
