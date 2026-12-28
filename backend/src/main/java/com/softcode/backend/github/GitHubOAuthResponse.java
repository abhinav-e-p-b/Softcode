package com.softcode.backend.github;

import java.time.Instant;
import java.util.List;

/**
 * Response DTOs for GitHub OAuth endpoints.
 * Never exposes client secrets or GitHub access tokens to the frontend.
 */
public final class GitHubOAuthResponse {

    private GitHubOAuthResponse() {
    }

    public record GitHubUserInfo(
            long id,
            String login,
            String htmlUrl
    ) {
    }

    public record ConnectionStatus(
            boolean configured,
            boolean authorizationEnabled,
            boolean connected,
            GitHubUserInfo user,
            String redirectUri,
            String scope,
            List<String> missingConfiguration,
            String persistenceNote
    ) {
    }

    public record AuthorizationStartRequest(
            String challengeId
    ) {
    }

    public record AuthorizationStart(
            String authorizationUrl,
            String state,
            Instant expiresAt
    ) {
    }

    public record CallbackStatus(
            String status,
            String message,
            GitHubUserInfo user,
            boolean accessTokenExposed
    ) {
    }

    public record CallbackRedirect(
            String outcome,
            String challengeId
    ) {
    }
}
