package com.gitpulse.analytics.dto;

import java.util.Map;

public record ErrorResponse(
    String message,
    Map<String, String> validationErrors
) {
}
