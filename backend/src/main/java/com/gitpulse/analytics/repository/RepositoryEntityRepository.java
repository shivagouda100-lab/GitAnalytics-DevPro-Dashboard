package com.gitpulse.analytics.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gitpulse.analytics.entity.RepositoryEntity;

public interface RepositoryEntityRepository extends JpaRepository<RepositoryEntity, Long> {
    List<RepositoryEntity> findByUserIdOrderByUpdatedAtDesc(Long userId);

    Optional<RepositoryEntity> findByUserIdAndId(Long userId, Long id);

    Optional<RepositoryEntity> findByUserIdAndGithubRepoId(Long userId, Long githubRepoId);
}
