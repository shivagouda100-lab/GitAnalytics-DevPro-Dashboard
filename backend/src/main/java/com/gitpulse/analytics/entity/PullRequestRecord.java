package com.gitpulse.analytics.entity;

import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "pull_requests")
public class PullRequestRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "repository_id", nullable = false)
    private RepositoryEntity repository;

    @Column(name = "github_pr_id", nullable = false)
    private Long githubPrId;

    @Column(nullable = false, length = 512)
    private String title;

    @Column(name = "author_login", length = 120)
    private String authorLogin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PullRequestState state;

    @Column(name = "created_at_remote", nullable = false)
    private Instant createdAtRemote;

    @Column(name = "closed_at_remote")
    private Instant closedAtRemote;

    @Column(name = "merged_at_remote")
    private Instant mergedAtRemote;

    @Column(name = "review_time_hours")
    private Double reviewTimeHours;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
