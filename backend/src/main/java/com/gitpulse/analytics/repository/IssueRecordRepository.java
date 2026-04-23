package com.gitpulse.analytics.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gitpulse.analytics.entity.IssueRecord;
import com.gitpulse.analytics.entity.IssueState;
import com.gitpulse.analytics.entity.RepositoryEntity;

public interface IssueRecordRepository extends JpaRepository<IssueRecord, Long> {
    Optional<IssueRecord> findByRepositoryAndGithubIssueId(RepositoryEntity repository, Long githubIssueId);

    long countByRepositoryUserIdAndStateAndPullRequestFalseAndClosedAtRemoteBetween(Long userId, IssueState state, Instant start, Instant end);

    List<IssueRecord> findByRepositoryUserIdAndCreatedAtRemoteBetween(Long userId, Instant start, Instant end);

    List<IssueRecord> findTop15ByRepositoryUserIdAndPullRequestFalseOrderByCreatedAtRemoteDesc(Long userId);

    List<IssueRecord> findByRepositoryId(Long repositoryId);
}
