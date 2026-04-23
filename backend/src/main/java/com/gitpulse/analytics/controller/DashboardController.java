package com.gitpulse.analytics.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gitpulse.analytics.dto.DashboardResponse;
import com.gitpulse.analytics.service.CurrentUserService;
import com.gitpulse.analytics.service.DashboardService;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;
    private final CurrentUserService currentUserService;

    public DashboardController(DashboardService dashboardService, CurrentUserService currentUserService) {
        this.dashboardService = dashboardService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public DashboardResponse dashboard() {
        return dashboardService.getDashboard(currentUserService.requireCurrentUser().getId());
    }
}
