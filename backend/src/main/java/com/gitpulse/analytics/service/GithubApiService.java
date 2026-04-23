package com.gitpulse.analytics.service;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import com.fasterxml.jackson.databind.JsonNode;
import com.gitpulse.analytics.exception.BadRequestException;
import com.gitpulse.analytics.exception.UnauthorizedException;

@Service
public class GithubApiService {

    private static final DateTimeFormatter ISO_FORMATTER = DateTimeFormatter.ISO_INSTANT;

    private final WebClient webClient;

    public GithubApiService(WebClient.Builder webClientBuilder, @Value("${app.github.api-url}") String githubApiUrl) {
        this.webClient = webClientBuilder.baseUrl(githubApiUrl).build();
    }

    public List<JsonNode> fetchRepositories(String githubToken) {
        return fetchPagedArray("/user/repos?sort=updated", githubToken);
    }

    public List<JsonNode> fetchCommits(String owner, String repo, String githubToken, Instant since) {
        String query = String.format(
            "/repos/%s/%s/commits?since=%s",
            owner,
            repo,
            ISO_FORMATTER.format(since)
        );
        return fetchPagedArray(query, githubToken);
    }

    public List<JsonNode> fetchPullRequests(String owner, String repo, String githubToken) {
        String query = String.format("/repos/%s/%s/pulls?state=all&sort=updated&direction=desc", owner, repo);
        return fetchPagedArray(query, githubToken);
    }

    public List<JsonNode> fetchIssues(String owner, String repo, String githubToken) {
        String query = String.format("/repos/%s/%s/issues?state=all&sort=updated&direction=desc", owner, repo);
        return fetchPagedArray(query, githubToken);
    }

    private List<JsonNode> fetchPagedArray(String pathWithQuery, String githubToken) {
        List<JsonNode> results = new ArrayList<>();

        for (int page = 1; page <= 10; page++) {
            String delimiter = pathWithQuery.contains("?") ? "&" : "?";
            String uri = pathWithQuery + delimiter + "per_page=100&page=" + page;
            JsonNode payload = request(uri, githubToken);
            if (!payload.isArray() || payload.isEmpty()) {
                break;
            }

            payload.forEach(results::add);
            if (payload.size() < 100) {
                break;
            }
        }

        return results;
    }

    private JsonNode request(String uri, String githubToken) {
        try {
            return webClient.get()
                .uri(uri)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + githubToken)
                .header(HttpHeaders.ACCEPT, "application/vnd.github+json")
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .block();
        } catch (WebClientResponseException ex) {
            if (ex.getStatusCode().value() == 401 || ex.getStatusCode().value() == 403) {
                throw new UnauthorizedException("GitHub token is invalid or missing permissions");
            }
            throw new BadRequestException("GitHub API request failed: " + ex.getStatusCode().value());
        }
    }
}
