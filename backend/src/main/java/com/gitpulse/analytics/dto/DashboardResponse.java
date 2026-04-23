package com.gitpulse.analytics.dto;

import java.util.List;

public record DashboardResponse(
    DashboardKpiResponse kpis,
    List<TrendPointResponse> activityOverTime,
    List<WeeklyStatResponse> weeklyStatistics,
    List<RecentActivityResponse> recentActivity
) {
}
