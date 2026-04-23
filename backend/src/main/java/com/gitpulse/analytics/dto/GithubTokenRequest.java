package com.gitpulse.analytics.dto;

import jakarta.validation.constraints.NotBlank;

public record GithubTokenRequest(
    @NotBlank String githubToken
) {
}
