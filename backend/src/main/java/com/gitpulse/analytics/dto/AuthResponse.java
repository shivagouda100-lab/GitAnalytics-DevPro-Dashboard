package com.gitpulse.analytics.dto;

public record AuthResponse(
    String accessToken,
    UserProfileResponse user
) {
}
