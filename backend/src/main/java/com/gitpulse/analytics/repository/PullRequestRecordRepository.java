package com.gitpulse.analytics.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gitpulse.analytics.entity.PullRequestRecord;
import com.gitpulse.analytics.entity.PullRequestState;
import com.gitpulse.analytics.entity.RepositoryEntity;

public interface PullRequestRecordRepository extends JpaRepository<PullRequestRecord, Long> {
    Optional<PullRequestRecord> findByRepositoryAndGithubPrId(RepositoryEntity repository, Long githubPrId);

    long countByRepositoryUserIdAndState(Long userId, PullRequestState state);

    long countByRepositoryUserIdAndStateIn(Long userId, Collection<PullRequestState> states);

    long countByRepositoryIdAndState(Long repositoryId, PullRequestState state);

    List<PullRequestRecord> findByRepositoryUserIdAndCreatedAtRemoteBetween(Long userId, Instant start, Instant end);

    List<PullRequestRecord> findTop15ByRepositoryUserIdOrderByCreatedAtRemoteDesc(Long userId);

    List<PullRequestRecord> findByRepositoryId(Long repositoryId);
}
