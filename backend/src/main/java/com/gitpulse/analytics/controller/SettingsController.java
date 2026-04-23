package com.gitpulse.analytics.controller;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gitpulse.analytics.dto.GithubConnectionResponse;
import com.gitpulse.analytics.dto.GithubTokenRequest;
import com.gitpulse.analytics.dto.RepositoryOptionResponse;
import com.gitpulse.analytics.dto.SyncResultResponse;
import com.gitpulse.analytics.service.CurrentUserService;
import com.gitpulse.analytics.service.SettingsService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/settings")
public class SettingsController {

    private final SettingsService settingsService;
    private final CurrentUserService currentUserService;

    public SettingsController(SettingsService settingsService, CurrentUserService currentUserService) {
        this.settingsService = settingsService;
        this.currentUserService = currentUserService;
    }

    @PostMapping("/github-token")
    public GithubConnectionResponse saveToken(@Valid @RequestBody GithubTokenRequest request) {
        return settingsService.saveGithubToken(currentUserService.requireCurrentUser(), request);
    }

    @PostMapping("/sync")
    public SyncResultResponse syncNow() {
        return settingsService.triggerSync(currentUserService.requireCurrentUser());
    }

    @GetMapping("/synced-repositories")
    public List<RepositoryOptionResponse> syncedRepositories() {
        return settingsService.getSyncedRepositories(currentUserService.requireCurrentUser().getId());
    }

    @GetMapping("/what-happens-next")
    public Map<String, String> whatHappensNext() {
        return Map.of(
            "repositorySync", "Connected repositories are synced on-demand and every 30 minutes by scheduler.",
            "dataCollection", "Commits, pull requests, and issues are collected and normalized into MySQL.",
            "realTimeAnalysing", "Dashboard KPIs and trends are computed from the freshest synced data."
        );
    }
}
