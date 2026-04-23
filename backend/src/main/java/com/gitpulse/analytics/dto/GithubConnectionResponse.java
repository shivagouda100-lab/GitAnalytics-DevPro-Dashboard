package com.gitpulse.analytics.dto;

public record GithubConnectionResponse(
    boolean connected,
    String message
) {
}
