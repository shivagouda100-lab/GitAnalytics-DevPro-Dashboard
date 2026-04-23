package com.gitpulse.analytics.dto;

public record RepositoryOptionResponse(
    Long id,
    String name,
    String fullName,
    String owner,
    String lastSyncedAt,
    String htmlUrl
) {
}
