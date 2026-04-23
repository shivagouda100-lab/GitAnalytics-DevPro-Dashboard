package com.gitpulse.analytics.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gitpulse.analytics.dto.RepositoryAnalyticsResponse;
import com.gitpulse.analytics.dto.RepositoryOptionResponse;
import com.gitpulse.analytics.service.AnalyticsService;
import com.gitpulse.analytics.service.CurrentUserService;

@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final CurrentUserService currentUserService;

    public AnalyticsController(AnalyticsService analyticsService, CurrentUserService currentUserService) {
        this.analyticsService = analyticsService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/repositories")
    public List<RepositoryOptionResponse> repositories() {
        return analyticsService.getRepositories(currentUserService.requireCurrentUser().getId());
    }

    @GetMapping("/repositories/{repositoryId}")
    public RepositoryAnalyticsResponse repositoryAnalytics(@PathVariable Long repositoryId) {
        return analyticsService.getRepositoryAnalytics(currentUserService.requireCurrentUser().getId(), repositoryId);
    }
}
