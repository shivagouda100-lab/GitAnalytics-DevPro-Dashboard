package com.gitpulse.analytics.service;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gitpulse.analytics.dto.DashboardKpiResponse;
import com.gitpulse.analytics.dto.DashboardResponse;
import com.gitpulse.analytics.dto.RecentActivityResponse;
import com.gitpulse.analytics.dto.TrendPointResponse;
import com.gitpulse.analytics.dto.WeeklyStatResponse;
import com.gitpulse.analytics.entity.CommitActivity;
import com.gitpulse.analytics.entity.IssueRecord;
import com.gitpulse.analytics.entity.IssueState;
import com.gitpulse.analytics.entity.PullRequestRecord;
import com.gitpulse.analytics.entity.PullRequestState;
import com.gitpulse.analytics.repository.CommitActivityRepository;
import com.gitpulse.analytics.repository.IssueRecordRepository;
import com.gitpulse.analytics.repository.PullRequestRecordRepository;

@Service
public class DashboardService {

    private final CommitActivityRepository commitActivityRepository;
    private final PullRequestRecordRepository pullRequestRecordRepository;
    private final IssueRecordRepository issueRecordRepository;

    public DashboardService(
        CommitActivityRepository commitActivityRepository,
        PullRequestRecordRepository pullRequestRecordRepository,
        IssueRecordRepository issueRecordRepository
    ) {
        this.commitActivityRepository = commitActivityRepository;
        this.pullRequestRecordRepository = pullRequestRecordRepository;
        this.issueRecordRepository = issueRecordRepository;
    }

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(Long userId) {
        Instant now = Instant.now();
        Instant monthStart = LocalDate.now(ZoneOffset.UTC).withDayOfMonth(1).atStartOfDay().toInstant(ZoneOffset.UTC);

        long commitsThisMonth = commitActivityRepository.countByRepositoryUserIdAndCommitDateBetween(userId, monthStart, now);
        long openPullRequests = pullRequestRecordRepository.countByRepositoryUserIdAndState(userId, PullRequestState.OPEN);
        long closedPullRequests = pullRequestRecordRepository.countByRepositoryUserIdAndStateIn(
            userId,
            EnumSet.of(PullRequestState.CLOSED, PullRequestState.MERGED)
        );
        long issuesResolvedThisMonth = issueRecordRepository
            .countByRepositoryUserIdAndStateAndPullRequestFalseAndClosedAtRemoteBetween(
                userId,
                IssueState.CLOSED,
                monthStart,
                now
            );

        Instant fourWeeksAgo = now.minusSeconds(28L * 24 * 60 * 60);
        long recentCommits = commitActivityRepository.countByRepositoryUserIdAndCommitDateBetween(userId, fourWeeksAgo, now);
        double velocity = Math.round(((recentCommits / 4.0) * 10.0)) / 10.0;

        DashboardKpiResponse kpis = new DashboardKpiResponse(
            commitsThisMonth,
            openPullRequests,
            closedPullRequests,
            issuesResolvedThisMonth,
            velocity
        );

        List<TrendPointResponse> activityOverTime = buildActivityOverTime(userId, now);
        List<WeeklyStatResponse> weeklyStats = buildWeeklyStats(userId, now);
        List<RecentActivityResponse> recent = buildRecentActivity(userId);

        return new DashboardResponse(kpis, activityOverTime, weeklyStats, recent);
    }

    private List<TrendPointResponse> buildActivityOverTime(Long userId, Instant now) {
        LocalDate end = LocalDate.ofInstant(now, ZoneOffset.UTC);
        LocalDate start = end.minusDays(29);

        List<CommitActivity> commits = commitActivityRepository.findByRepositoryUserIdAndCommitDateBetween(
            userId,
            start.atStartOfDay().toInstant(ZoneOffset.UTC),
            end.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC)
        );

        Map<LocalDate, Long> counts = new HashMap<>();
        for (CommitActivity commit : commits) {
            LocalDate day = LocalDate.ofInstant(commit.getCommitDate(), ZoneOffset.UTC);
            counts.merge(day, 1L, Long::sum);
        }

        List<TrendPointResponse> points = new ArrayList<>();
        for (LocalDate cursor = start; !cursor.isAfter(end); cursor = cursor.plusDays(1)) {
            points.add(new TrendPointResponse(cursor.toString(), counts.getOrDefault(cursor, 0L)));
        }

        return points;
    }

    private List<WeeklyStatResponse> buildWeeklyStats(Long userId, Instant now) {
        LocalDate thisMonday = LocalDate.ofInstant(now, ZoneOffset.UTC)
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate startMonday = thisMonday.minusWeeks(7);

        Instant windowStart = startMonday.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant windowEnd = thisMonday.plusWeeks(1).atStartOfDay().toInstant(ZoneOffset.UTC);

        List<CommitActivity> commits = commitActivityRepository.findByRepositoryUserIdAndCommitDateBetween(userId, windowStart, windowEnd);
        List<PullRequestRecord> pullRequests = pullRequestRecordRepository.findByRepositoryUserIdAndCreatedAtRemoteBetween(userId, windowStart, windowEnd);
        List<IssueRecord> issues = issueRecordRepository.findByRepositoryUserIdAndCreatedAtRemoteBetween(userId, windowStart, windowEnd);

        List<WeeklyStatResponse> weekly = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            LocalDate weekStart = startMonday.plusWeeks(i);
            LocalDate weekEnd = weekStart.plusWeeks(1);
            Instant weekStartInstant = weekStart.atStartOfDay().toInstant(ZoneOffset.UTC);
            Instant weekEndInstant = weekEnd.atStartOfDay().toInstant(ZoneOffset.UTC);

            long commitCount = commits.stream()
                .filter(commit -> !commit.getCommitDate().isBefore(weekStartInstant) && commit.getCommitDate().isBefore(weekEndInstant))
                .count();

            long prCount = pullRequests.stream()
                .filter(pr -> !pr.getCreatedAtRemote().isBefore(weekStartInstant) && pr.getCreatedAtRemote().isBefore(weekEndInstant))
                .count();

            long issueResolved = issues.stream()
                .filter(issue -> !issue.isPullRequest())
                .filter(issue -> issue.getClosedAtRemote() != null)
                .filter(issue -> !issue.getClosedAtRemote().isBefore(weekStartInstant) && issue.getClosedAtRemote().isBefore(weekEndInstant))
                .count();

            weekly.add(new WeeklyStatResponse(weekStart.toString(), commitCount, prCount, issueResolved));
        }

        return weekly;
    }

    private List<RecentActivityResponse> buildRecentActivity(Long userId) {
        List<RecentActivityEnvelope> activities = new ArrayList<>();

        for (CommitActivity commit : commitActivityRepository.findTop15ByRepositoryUserIdOrderByCommitDateDesc(userId)) {
            activities.add(new RecentActivityEnvelope(
                commit.getCommitDate(),
                new RecentActivityResponse(
                    "COMMIT",
                    commit.getMessage(),
                    commit.getRepository().getFullName(),
                    commit.getAuthorLogin(),
                    "PUSHED",
                    commit.getCommitDate().toString(),
                    commit.getRepository().getHtmlUrl() + "/commit/" + commit.getSha()
                )
            ));
        }

        for (PullRequestRecord pullRequest : pullRequestRecordRepository.findTop15ByRepositoryUserIdOrderByCreatedAtRemoteDesc(userId)) {
            activities.add(new RecentActivityEnvelope(
                pullRequest.getCreatedAtRemote(),
                new RecentActivityResponse(
                    "PULL_REQUEST",
                    pullRequest.getTitle(),
                    pullRequest.getRepository().getFullName(),
                    pullRequest.getAuthorLogin(),
                    pullRequest.getState().name(),
                    pullRequest.getCreatedAtRemote().toString(),
                    pullRequest.getRepository().getHtmlUrl() + "/pulls"
                )
            ));
        }

        for (IssueRecord issue : issueRecordRepository.findTop15ByRepositoryUserIdAndPullRequestFalseOrderByCreatedAtRemoteDesc(userId)) {
            activities.add(new RecentActivityEnvelope(
                issue.getCreatedAtRemote(),
                new RecentActivityResponse(
                    "ISSUE",
                    issue.getTitle(),
                    issue.getRepository().getFullName(),
                    "issue-bot",
                    issue.getState().name(),
                    issue.getCreatedAtRemote().toString(),
                    issue.getRepository().getHtmlUrl() + "/issues"
                )
            ));
        }

        return activities.stream()
            .sorted(Comparator.comparing(RecentActivityEnvelope::timestamp).reversed())
            .limit(15)
            .map(RecentActivityEnvelope::payload)
            .toList();
    }

    private record RecentActivityEnvelope(Instant timestamp, RecentActivityResponse payload) {
    }
}
