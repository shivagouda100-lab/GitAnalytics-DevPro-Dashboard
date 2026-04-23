package com.gitpulse.analytics.service;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gitpulse.analytics.dto.ContributorResponse;
import com.gitpulse.analytics.dto.PullRequestStatsResponse;
import com.gitpulse.analytics.dto.RepositoryAnalyticsResponse;
import com.gitpulse.analytics.dto.RepositoryOptionResponse;
import com.gitpulse.analytics.dto.TrendPointResponse;
import com.gitpulse.analytics.entity.CommitActivity;
import com.gitpulse.analytics.entity.PullRequestRecord;
import com.gitpulse.analytics.entity.PullRequestState;
import com.gitpulse.analytics.entity.RepositoryEntity;
import com.gitpulse.analytics.exception.ResourceNotFoundException;
import com.gitpulse.analytics.repository.CommitActivityRepository;
import com.gitpulse.analytics.repository.PullRequestRecordRepository;
import com.gitpulse.analytics.repository.RepositoryEntityRepository;

@Service
public class AnalyticsService {

    private final RepositoryEntityRepository repositoryEntityRepository;
    private final CommitActivityRepository commitActivityRepository;
    private final PullRequestRecordRepository pullRequestRecordRepository;

    public AnalyticsService(
        RepositoryEntityRepository repositoryEntityRepository,
        CommitActivityRepository commitActivityRepository,
        PullRequestRecordRepository pullRequestRecordRepository
    ) {
        this.repositoryEntityRepository = repositoryEntityRepository;
        this.commitActivityRepository = commitActivityRepository;
        this.pullRequestRecordRepository = pullRequestRecordRepository;
    }

    @Transactional(readOnly = true)
    public List<RepositoryOptionResponse> getRepositories(Long userId) {
        return repositoryEntityRepository.findByUserIdOrderByUpdatedAtDesc(userId).stream()
            .map(this::mapRepositoryOption)
            .toList();
    }

    @Transactional(readOnly = true)
    public RepositoryAnalyticsResponse getRepositoryAnalytics(Long userId, Long repositoryId) {
        RepositoryEntity repository = repositoryEntityRepository.findByUserIdAndId(userId, repositoryId)
            .orElseThrow(() -> new ResourceNotFoundException("Repository not found"));

        Instant now = Instant.now();
        LocalDate thisMonday = LocalDate.ofInstant(now, ZoneOffset.UTC)
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate startWeek = thisMonday.minusWeeks(11);

        Instant trendStart = startWeek.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant trendEnd = thisMonday.plusWeeks(1).atStartOfDay().toInstant(ZoneOffset.UTC);

        List<CommitActivity> commits = commitActivityRepository.findByRepositoryIdAndCommitDateBetween(
            repositoryId,
            trendStart,
            trendEnd
        );

        List<TrendPointResponse> commitTrends = buildCommitTrends(commits, startWeek);
        List<ContributorResponse> topContributors = buildTopContributors(commits);
        PullRequestStatsResponse pullRequestStats = buildPullRequestStats(repositoryId);

        return new RepositoryAnalyticsResponse(
            mapRepositoryOption(repository),
            commitTrends,
            topContributors,
            pullRequestStats
        );
    }

    private List<TrendPointResponse> buildCommitTrends(List<CommitActivity> commits, LocalDate startWeek) {
        List<TrendPointResponse> trends = new ArrayList<>();

        for (int i = 0; i < 12; i++) {
            LocalDate weekStart = startWeek.plusWeeks(i);
            LocalDate weekEnd = weekStart.plusWeeks(1);
            Instant startInstant = weekStart.atStartOfDay().toInstant(ZoneOffset.UTC);
            Instant endInstant = weekEnd.atStartOfDay().toInstant(ZoneOffset.UTC);

            long total = commits.stream()
                .filter(commit -> !commit.getCommitDate().isBefore(startInstant) && commit.getCommitDate().isBefore(endInstant))
                .count();

            trends.add(new TrendPointResponse(weekStart.toString(), total));
        }

        return trends;
    }

    private List<ContributorResponse> buildTopContributors(List<CommitActivity> commits) {
        Map<String, Long> counts = new HashMap<>();
        for (CommitActivity commit : commits) {
            String contributor = (commit.getAuthorLogin() == null || commit.getAuthorLogin().isBlank())
                ? "unknown"
                : commit.getAuthorLogin();
            counts.merge(contributor, 1L, Long::sum);
        }

        return counts.entrySet().stream()
            .map(entry -> new ContributorResponse(entry.getKey(), entry.getValue()))
            .sorted(Comparator.comparing(ContributorResponse::commits).reversed())
            .limit(10)
            .toList();
    }

    private PullRequestStatsResponse buildPullRequestStats(Long repositoryId) {
        List<PullRequestRecord> pullRequests = pullRequestRecordRepository.findByRepositoryId(repositoryId);

        long open = pullRequests.stream().filter(pr -> pr.getState() == PullRequestState.OPEN).count();
        long merged = pullRequests.stream().filter(pr -> pr.getState() == PullRequestState.MERGED).count();
        long closed = pullRequests.stream().filter(pr -> pr.getState() == PullRequestState.CLOSED).count();

        double averageReviewTime = pullRequests.stream()
            .map(PullRequestRecord::getReviewTimeHours)
            .filter(value -> value != null && value >= 0)
            .mapToDouble(Double::doubleValue)
            .average()
            .orElse(0.0);

        averageReviewTime = Math.round(averageReviewTime * 10.0) / 10.0;

        return new PullRequestStatsResponse(open, merged, closed, averageReviewTime);
    }

    private RepositoryOptionResponse mapRepositoryOption(RepositoryEntity repository) {
        return new RepositoryOptionResponse(
            repository.getId(),
            repository.getName(),
            repository.getFullName(),
            repository.getOwnerLogin(),
            repository.getLastSyncedAt() == null ? null : repository.getLastSyncedAt().toString(),
            repository.getHtmlUrl()
        );
    }
}
