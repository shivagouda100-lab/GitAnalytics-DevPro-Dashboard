package com.gitpulse.analytics.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gitpulse.analytics.entity.CommitActivity;
import com.gitpulse.analytics.entity.RepositoryEntity;

public interface CommitActivityRepository extends JpaRepository<CommitActivity, Long> {
    Optional<CommitActivity> findByRepositoryAndSha(RepositoryEntity repository, String sha);

    long countByRepositoryUserIdAndCommitDateBetween(Long userId, Instant start, Instant end);

    List<CommitActivity> findByRepositoryUserIdAndCommitDateBetween(Long userId, Instant start, Instant end);

    List<CommitActivity> findTop15ByRepositoryUserIdOrderByCommitDateDesc(Long userId);

    List<CommitActivity> findByRepositoryIdAndCommitDateBetween(Long repositoryId, Instant start, Instant end);
}
