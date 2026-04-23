package com.gitpulse.analytics.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gitpulse.analytics.dto.GithubConnectionResponse;
import com.gitpulse.analytics.dto.GithubTokenRequest;
import com.gitpulse.analytics.dto.RepositoryOptionResponse;
import com.gitpulse.analytics.dto.SyncResultResponse;
import com.gitpulse.analytics.entity.RepositoryEntity;
import com.gitpulse.analytics.entity.UserAccount;
import com.gitpulse.analytics.repository.RepositoryEntityRepository;
import com.gitpulse.analytics.repository.UserRepository;

@Service
public class SettingsService {

    private final UserRepository userRepository;
    private final GithubApiService githubApiService;
    private final RepositoryEntityRepository repositoryEntityRepository;
    private final SyncService syncService;

    public SettingsService(
        UserRepository userRepository,
        GithubApiService githubApiService,
        RepositoryEntityRepository repositoryEntityRepository,
        SyncService syncService
    ) {
        this.userRepository = userRepository;
        this.githubApiService = githubApiService;
        this.repositoryEntityRepository = repositoryEntityRepository;
        this.syncService = syncService;
    }

    @Transactional
    public GithubConnectionResponse saveGithubToken(UserAccount user, GithubTokenRequest request) {
        String token = request.githubToken().trim();

        // Validate token by fetching repositories before persisting.
        githubApiService.fetchRepositories(token);

        user.setGithubToken(token);
        userRepository.save(user);

        return new GithubConnectionResponse(true, "GitHub token connected successfully");
    }

    @Transactional(readOnly = true)
    public List<RepositoryOptionResponse> getSyncedRepositories(Long userId) {
        return repositoryEntityRepository.findByUserIdOrderByUpdatedAtDesc(userId).stream()
            .limit(10)
            .map(this::map)
            .toList();
    }

    @Transactional
    public SyncResultResponse triggerSync(UserAccount user) {
        return syncService.syncForUser(user);
    }

    private RepositoryOptionResponse map(RepositoryEntity repository) {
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
