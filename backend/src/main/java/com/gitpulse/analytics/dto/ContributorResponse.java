package com.gitpulse.analytics.dto;

public record ContributorResponse(
    String contributor,
    long commits
) {
}
