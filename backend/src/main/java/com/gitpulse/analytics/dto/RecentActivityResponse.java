package com.gitpulse.analytics.dto;

public record RecentActivityResponse(
    String type,
    String title,
    String repository,
    String actor,
    String status,
    String timestamp,
    String url
) {
}
