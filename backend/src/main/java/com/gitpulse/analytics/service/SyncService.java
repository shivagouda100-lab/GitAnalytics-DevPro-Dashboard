package com.gitpulse.analytics.service;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.gitpulse.analytics.dto.SyncResultResponse;
import com.gitpulse.analytics.entity.CommitActivity;
import com.gitpulse.analytics.entity.IssueRecord;
import com.gitpulse.analytics.entity.IssueState;
import com.gitpulse.analytics.entity.PullRequestRecord;
import com.gitpulse.analytics.entity.PullRequestState;
import com.gitpulse.analytics.entity.RepositoryEntity;
import com.gitpulse.analytics.entity.UserAccount;
import com.gitpulse.analytics.exception.BadRequestException;
import com.gitpulse.analytics.repository.CommitActivityRepository;
import com.gitpulse.analytics.repository.IssueRecordRepository;
import com.gitpulse.analytics.repository.PullRequestRecordRepository;
import com.gitpulse.analytics.repository.RepositoryEntityRepository;
import com.gitpulse.analytics.repository.UserRepository;

@Service
public class SyncService {

    private final GithubApiService githubApiService;
    private final RepositoryEntityRepository repositoryEntityRepository;
    private final CommitActivityRepository commitActivityRepository;
    private final PullRequestRecordRepository pullRequestRecordRepository;
    private final IssueRecordRepository issueRecordRepository;
    private final UserRepository userRepository;

    public SyncService(
        GithubApiService githubApiService,
        RepositoryEntityRepository repositoryEntityRepository,
        CommitActivityRepository commitActivityRepository,
        PullRequestRecordRepository pullRequestRecordRepository,
        IssueRecordRepository issueRecordRepository,
        UserRepository userRepository
    ) {
        this.githubApiService = githubApiService;
        this.repositoryEntityRepository = repositoryEntityRepository;
        this.commitActivityRepository = commitActivityRepository;
        this.pullRequestRecordRepository = pullRequestRecordRepository;
        this.issueRecordRepository = issueRecordRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public SyncResultResponse syncForUser(UserAccount user) {
        if (user.getGithubToken() == null || user.getGithubToken().isBlank()) {
            throw new BadRequestException("Add GitHub token in Settings before syncing repositories");
        }

        SyncCounter counter = new SyncCounter();
        List<JsonNode> repositories = githubApiService.fetchRepositories(user.getGithubToken());

        for (JsonNode repoNode : repositories) {
            RepositoryEntity repository = upsertRepository(user, repoNode);
            counter.repositoriesSynced++;

            syncCommits(repository, user.getGithubToken(), counter);
            syncPullRequests(repository, user.getGithubToken(), counter);
            syncIssues(repository, user.getGithubToken(), counter);

            repository.setLastSyncedAt(Instant.now());
            repositoryEntityRepository.save(repository);
        }

        return new SyncResultResponse(
            counter.repositoriesSynced,
            counter.commitsSynced,
            counter.pullRequestsSynced,
            counter.issuesSynced,
            Instant.now().toString()
        );
    }

    @Scheduled(cron = "${app.sync.cron}")
    public void scheduledSync() {
        userRepository.findAll().stream()
            .filter(user -> user.getGithubToken() != null && !user.getGithubToken().isBlank())
            .forEach(user -> {
                try {
                    syncForUser(user);
                } catch (Exception ignored) {
                    // Continue syncing other accounts even if one account fails.
                }
            });
    }

    private RepositoryEntity upsertRepository(UserAccount user, JsonNode repoNode) {
        Long githubRepoId = repoNode.path("id").asLong();
        RepositoryEntity repository = repositoryEntityRepository
            .findByUserIdAndGithubRepoId(user.getId(), githubRepoId)
            .orElseGet(RepositoryEntity::new);

        repository.setUser(user);
        repository.setGithubRepoId(githubRepoId);
        repository.setName(repoNode.path("name").asText(""));
        repository.setFullName(repoNode.path("full_name").asText(""));
        repository.setOwnerLogin(repoNode.path("owner").path("login").asText(""));
        repository.setHtmlUrl(repoNode.path("html_url").asText(""));
        repository.setDefaultBranch(repoNode.path("default_branch").asText("main"));
        repository.setPrivateRepo(repoNode.path("private").asBoolean(false));

        return repositoryEntityRepository.save(repository);
    }

    private void syncCommits(RepositoryEntity repository, String token, SyncCounter counter) {
        Instant since = Instant.now().minus(90, ChronoUnit.DAYS);
        List<JsonNode> commits = githubApiService.fetchCommits(
            repository.getOwnerLogin(),
            repository.getName(),
            token,
            since
        );

        for (JsonNode commitNode : commits) {
            String sha = commitNode.path("sha").asText();
            if (sha.isBlank()) {
                continue;
            }

            Optional<CommitActivity> existing = commitActivityRepository.findByRepositoryAndSha(repository, sha);
            CommitActivity commit = existing.orElseGet(CommitActivity::new);
            boolean isNew = existing.isEmpty();

            commit.setRepository(repository);
            commit.setSha(sha);
            commit.setAuthorLogin(resolveCommitAuthor(commitNode));
            commit.setMessage(truncate(commitNode.path("commit").path("message").asText("No message"), 512));
            commit.setCommitDate(parseInstant(commitNode.path("commit").path("author").path("date").asText()));
            commit.setAdditions(0);
            commit.setDeletions(0);
            commitActivityRepository.save(commit);

            if (isNew) {
                counter.commitsSynced++;
            }
        }
    }

    private void syncPullRequests(RepositoryEntity repository, String token, SyncCounter counter) {
        List<JsonNode> pullRequests = githubApiService.fetchPullRequests(repository.getOwnerLogin(), repository.getName(), token);
        for (JsonNode prNode : pullRequests) {
            Long githubPrId = prNode.path("id").asLong();
            if (githubPrId == 0L) {
                continue;
            }

            Optional<PullRequestRecord> existing = pullRequestRecordRepository.findByRepositoryAndGithubPrId(repository, githubPrId);
            PullRequestRecord pullRequest = existing.orElseGet(PullRequestRecord::new);
            boolean isNew = existing.isEmpty();

            Instant createdAt = parseInstant(prNode.path("created_at").asText());
            Instant closedAt = parseNullableInstant(prNode.path("closed_at").asText(null));
            Instant mergedAt = parseNullableInstant(prNode.path("merged_at").asText(null));
            Instant reviewUntil = mergedAt != null ? mergedAt : closedAt;

            pullRequest.setRepository(repository);
            pullRequest.setGithubPrId(githubPrId);
            pullRequest.setTitle(truncate(prNode.path("title").asText("Untitled pull request"), 512));
            pullRequest.setAuthorLogin(prNode.path("user").path("login").asText("unknown"));
            pullRequest.setCreatedAtRemote(createdAt);
            pullRequest.setClosedAtRemote(closedAt);
            pullRequest.setMergedAtRemote(mergedAt);
            pullRequest.setState(resolvePullRequestState(prNode.path("state").asText(), mergedAt));
            pullRequest.setReviewTimeHours(reviewUntil == null ? null : Duration.between(createdAt, reviewUntil).toMinutes() / 60.0);

            pullRequestRecordRepository.save(pullRequest);
            if (isNew) {
                counter.pullRequestsSynced++;
            }
        }
    }

    private void syncIssues(RepositoryEntity repository, String token, SyncCounter counter) {
        List<JsonNode> issues = githubApiService.fetchIssues(repository.getOwnerLogin(), repository.getName(), token);
        for (JsonNode issueNode : issues) {
            Long githubIssueId = issueNode.path("id").asLong();
            if (githubIssueId == 0L) {
                continue;
            }

            Optional<IssueRecord> existing = issueRecordRepository.findByRepositoryAndGithubIssueId(repository, githubIssueId);
            IssueRecord issue = existing.orElseGet(IssueRecord::new);
            boolean isNew = existing.isEmpty();

            issue.setRepository(repository);
            issue.setGithubIssueId(githubIssueId);
            issue.setTitle(truncate(issueNode.path("title").asText("Untitled issue"), 512));
            issue.setState("closed".equalsIgnoreCase(issueNode.path("state").asText()) ? IssueState.CLOSED : IssueState.OPEN);
            issue.setPullRequest(issueNode.has("pull_request"));
            issue.setCreatedAtRemote(parseInstant(issueNode.path("created_at").asText()));
            issue.setClosedAtRemote(parseNullableInstant(issueNode.path("closed_at").asText(null)));

            issueRecordRepository.save(issue);
            if (isNew) {
                counter.issuesSynced++;
            }
        }
    }

    private PullRequestState resolvePullRequestState(String state, Instant mergedAt) {
        if (mergedAt != null) {
            return PullRequestState.MERGED;
        }
        if ("open".equalsIgnoreCase(state)) {
            return PullRequestState.OPEN;
        }
        return PullRequestState.CLOSED;
    }

    private String resolveCommitAuthor(JsonNode commitNode) {
        String login = commitNode.path("author").path("login").asText("");
        if (!login.isBlank()) {
            return login;
        }
        String name = commitNode.path("commit").path("author").path("name").asText("unknown");
        return name.isBlank() ? "unknown" : name;
    }

    private Instant parseInstant(String raw) {
        if (raw == null || raw.isBlank()) {
            return Instant.now();
        }
        return OffsetDateTime.parse(raw).toInstant();
    }

    private Instant parseNullableInstant(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return OffsetDateTime.parse(raw).toInstant();
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private static class SyncCounter {
        private int repositoriesSynced;
        private int commitsSynced;
        private int pullRequestsSynced;
        private int issuesSynced;
    }
}
