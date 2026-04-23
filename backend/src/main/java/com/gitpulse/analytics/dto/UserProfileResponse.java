package com.gitpulse.analytics.dto;

public record UserProfileResponse(
    Long id,
    String fullName,
    String email,
    String role,
    boolean githubConnected
) {
}
