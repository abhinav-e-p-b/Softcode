package com.softcode.backend.github;

import com.softcode.backend.github.GitHubOAuthResponse.GitHubUserInfo;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Minimal HTTP client for GitHub OAuth token exchange and authenticated user lookup.
 * Uses Java's built-in {@link HttpClient} with explicit timeouts and never logs secrets or tokens.
 */
@Component
public class GitHubOAuthClient {

    private final GitHubOAuthProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public GitHubOAuthClient(GitHubOAuthProperties properties) {
        this.properties = properties;
        this.objectMapper = new ObjectMapper();
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(properties.getTimeoutSeconds()))
                .build();
    }

    public String exchangeCodeForToken(String code) {
        String formBody = "client_id=" + encode(properties.getClientId())
                + "&client_secret=" + encode(properties.getClientSecret())
                + "&code=" + encode(code)
                + "&redirect_uri=" + encode(properties.getRedirectUri());

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(properties.getTokenUrl()))
                .timeout(Duration.ofSeconds(properties.getTimeoutSeconds()))
                .header("Accept", "application/json")
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(formBody, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = send(request, "GitHub token exchange request failed.");
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new GitHubOAuthExchangeException(
                    "GitHub token exchange returned HTTP " + response.statusCode() + ".");
        }

        JsonNode json = parseJson(response.body(), "GitHub returned a malformed token response.");
        if (json.hasNonNull("error")) {
            String error = json.path("error").asString("unknown_error");
            throw new GitHubOAuthExchangeException("GitHub token exchange failed: " + error + ".");
        }

        String accessToken = json.path("access_token").asString("");
        if (accessToken.isBlank()) {
            throw new GitHubOAuthExchangeException("GitHub token response did not include an access token.");
        }
        return accessToken;
    }

    public GitHubUserInfo fetchUserProfile(String accessToken) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(properties.getUserApiUrl()))
                .timeout(Duration.ofSeconds(properties.getTimeoutSeconds()))
                .header("Accept", "application/vnd.github+json")
                .header("Authorization", "Bearer " + accessToken)
                .header("X-GitHub-Api-Version", "2022-11-28")
                .GET()
                .build();

        HttpResponse<String> response = send(request, "GitHub user API request failed.");
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new GitHubOAuthExchangeException(
                    "GitHub user API returned HTTP " + response.statusCode() + ".");
        }

        JsonNode json = parseJson(response.body(), "GitHub returned a malformed user profile response.");
        if (!json.hasNonNull("id") || !json.hasNonNull("login")) {
            throw new GitHubOAuthExchangeException("GitHub user response is missing required fields.");
        }

        long id = json.path("id").asLong();
        String login = json.path("login").asString("");
        String htmlUrl = json.path("html_url").asString("");
        if (login.isBlank()) {
            throw new GitHubOAuthExchangeException("GitHub user response contained an empty username.");
        }

        return new GitHubUserInfo(id, login, htmlUrl);
    }

    private HttpResponse<String> send(HttpRequest request, String errorMessage) {
        try {
            return httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new GitHubOAuthExchangeException(errorMessage, ex);
        } catch (IOException ex) {
            throw new GitHubOAuthExchangeException(errorMessage, ex);
        }
    }

    private JsonNode parseJson(String body, String errorMessage) {
        if (body == null || body.isBlank()) {
            throw new GitHubOAuthExchangeException(errorMessage);
        }
        try {
            return objectMapper.readTree(body);
        } catch (Exception ex) {
            throw new GitHubOAuthExchangeException(errorMessage, ex);
        }
    }

    private static String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    public static class GitHubOAuthExchangeException extends RuntimeException {
        public GitHubOAuthExchangeException(String message) {
            super(message);
        }

        public GitHubOAuthExchangeException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
