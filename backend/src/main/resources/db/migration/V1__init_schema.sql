CREATE TABLE app_users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(180) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    github_token TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE repositories (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    github_repo_id BIGINT NOT NULL,
    name VARCHAR(160) NOT NULL,
    full_name VARCHAR(220) NOT NULL,
    owner_login VARCHAR(120) NOT NULL,
    html_url VARCHAR(500) NOT NULL,
    default_branch VARCHAR(120) NOT NULL,
    private_repo BOOLEAN NOT NULL DEFAULT FALSE,
    last_synced_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_repository_user FOREIGN KEY (user_id) REFERENCES app_users(id) ON DELETE CASCADE,
    CONSTRAINT uk_user_repo UNIQUE (user_id, github_repo_id)
);

CREATE TABLE commit_activities (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    repository_id BIGINT NOT NULL,
    sha VARCHAR(64) NOT NULL,
    author_login VARCHAR(120) NULL,
    message VARCHAR(512) NOT NULL,
    commit_date TIMESTAMP NOT NULL,
    additions INT NOT NULL DEFAULT 0,
    deletions INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_commit_repository FOREIGN KEY (repository_id) REFERENCES repositories(id) ON DELETE CASCADE,
    CONSTRAINT uk_repo_sha UNIQUE (repository_id, sha)
);

CREATE TABLE pull_requests (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    repository_id BIGINT NOT NULL,
    github_pr_id BIGINT NOT NULL,
    title VARCHAR(512) NOT NULL,
    author_login VARCHAR(120) NULL,
    state VARCHAR(20) NOT NULL,
    created_at_remote TIMESTAMP NOT NULL,
    closed_at_remote TIMESTAMP NULL,
    merged_at_remote TIMESTAMP NULL,
    review_time_hours DOUBLE NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_pr_repository FOREIGN KEY (repository_id) REFERENCES repositories(id) ON DELETE CASCADE,
    CONSTRAINT uk_repo_pr UNIQUE (repository_id, github_pr_id)
);

CREATE TABLE issues (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    repository_id BIGINT NOT NULL,
    github_issue_id BIGINT NOT NULL,
    title VARCHAR(512) NOT NULL,
    state VARCHAR(20) NOT NULL,
    is_pull_request BOOLEAN NOT NULL DEFAULT FALSE,
    created_at_remote TIMESTAMP NOT NULL,
    closed_at_remote TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_issue_repository FOREIGN KEY (repository_id) REFERENCES repositories(id) ON DELETE CASCADE,
    CONSTRAINT uk_repo_issue UNIQUE (repository_id, github_issue_id)
);

CREATE INDEX idx_commit_date ON commit_activities (commit_date);
CREATE INDEX idx_commit_author ON commit_activities (author_login);
CREATE INDEX idx_pr_state ON pull_requests (state);
CREATE INDEX idx_issue_closed ON issues (closed_at_remote);
CREATE INDEX idx_repository_user ON repositories (user_id);
