package com.gitpulse.analytics.dto;

import java.util.List;

public record RepositoryAnalyticsResponse(
    RepositoryOptionResponse repository,
    List<TrendPointResponse> commitTrends,
    List<ContributorResponse> topContributors,
    PullRequestStatsResponse pullRequestStats
) {
}
