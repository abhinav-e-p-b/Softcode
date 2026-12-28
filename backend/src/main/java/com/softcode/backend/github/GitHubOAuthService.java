package com.softcode.backend.github;

import com.softcode.backend.github.GitHubOAuthResponse.AuthorizationStart;
import com.softcode.backend.github.GitHubOAuthResponse.CallbackRedirect;
import com.softcode.backend.github.GitHubOAuthResponse.CallbackStatus;
import com.softcode.backend.github.GitHubOAuthResponse.ConnectionStatus;
import com.softcode.backend.github.GitHubOAuthResponse.GitHubUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Coordinates the GitHub OAuth authorization flow:
 * configuration checks, CSRF state tracking, authorize URL generation,
 * authorization-code exchange, and GitHub user lookup without exposing secrets or tokens.
 *
 * <p><strong>Token storage limitation:</strong> Access tokens and connected GitHub user info are
 * currently kept only in an in-memory map per user and do not survive a backend restart.
 */
@Service
public class GitHubOAuthService {

    static final Duration STATE_TTL = Duration.ofMinutes(10);
    static final String PERSISTENCE_NOTE =
            "GitHub tokens are held in backend memory only and do not persist across backend restarts.";

    private final GitHubOAuthProperties properties;
    private final GitHubOAuthClient gitHubOAuthClient;
    private final SecureRandom secureRandom = new SecureRandom();
    private final Map<String, PendingState> pendingStates = new ConcurrentHashMap<>();
    private final Map<UUID, StoredConnection> connectionsByUserId = new ConcurrentHashMap<>();

    public GitHubOAuthService(
            GitHubOAuthProperties properties,
            GitHubOAuthClient gitHubOAuthClient) {
        this.properties = properties;
        this.gitHubOAuthClient = gitHubOAuthClient;
    }

    public ConnectionStatus getStatus(UUID userId) {
        List<String> missing = missingConfigurationKeys();
        boolean configured = missing.isEmpty();
        StoredConnection connection = userId == null ? null : connectionsByUserId.get(userId);
        return new ConnectionStatus(
                configured,
                configured,
                connection != null,
                connection == null ? null : connection.user(),
                properties.getRedirectUri(),
                properties.getScope(),
                missing,
                PERSISTENCE_NOTE
        );
    }

    public AuthorizationStart startAuthorization(UUID userId) {
        return startAuthorization(userId, null);
    }

    public AuthorizationStart startAuthorization(UUID userId, String challengeId) {
        List<String> missing = missingConfigurationKeys();
        if (!missing.isEmpty()) {
            throw new IllegalStateException(
                    "GitHub OAuth is not configured. Missing environment variables: " + String.join(", ", missing));
        }

        UUID validatedChallengeId = parseChallengeId(challengeId);
        purgeExpiredStates();
        String state = generateStateToken();
        Instant expiresAt = Instant.now().plus(STATE_TTL);
        pendingStates.put(state, new PendingState(userId, validatedChallengeId, expiresAt));

        String authorizationUrl = UriComponentsBuilder.fromUriString(properties.getAuthorizeUrl())
                .queryParam("client_id", properties.getClientId())
                .queryParam("redirect_uri", properties.getRedirectUri())
                .queryParam("scope", properties.getScope())
                .queryParam("state", state)
                .build()
                .encode()
                .toUriString();

        return new AuthorizationStart(authorizationUrl, state, expiresAt);
    }

    public CallbackRedirect processCallbackForRedirect(String code, String state, String error) {
        if (error != null && !error.isBlank()) {
            UUID challengeId = null;
            if (state != null && !state.isBlank()) {
                PendingState removed = pendingStates.remove(state);
                if (removed != null && !Instant.now().isAfter(removed.expiresAt())) {
                    challengeId = removed.challengeId();
                }
            }
            return new CallbackRedirect("denied", challengeId == null ? null : challengeId.toString());
        }

        if (code == null || code.isBlank() || state == null || state.isBlank()) {
            return new CallbackRedirect("error", null);
        }

        purgeExpiredStates();
        PendingState pending = pendingStates.remove(state);
        if (pending == null || Instant.now().isAfter(pending.expiresAt())) {
            return new CallbackRedirect("error", null);
        }

        String challengeId = pending.challengeId() == null ? null : pending.challengeId().toString();
        if (!properties.isConfigured()) {
            return new CallbackRedirect("error", challengeId);
        }

        try {
            String accessToken = gitHubOAuthClient.exchangeCodeForToken(code);
            GitHubUserInfo userInfo = gitHubOAuthClient.fetchUserProfile(accessToken);
            connectionsByUserId.put(pending.userId(), new StoredConnection(accessToken, userInfo, Instant.now()));
            return new CallbackRedirect("success", challengeId);
        } catch (RuntimeException ex) {
            return new CallbackRedirect("error", challengeId);
        }
    }

    public CallbackStatus handleCallback(String code, String state, String error) {
        if (error != null && !error.isBlank()) {
            if (state != null && !state.isBlank()) {
                pendingStates.remove(state);
            }
            throw new IllegalArgumentException("GitHub authorization was denied or failed: " + error);
        }

        if (code == null || code.isBlank() || state == null || state.isBlank()) {
            throw new IllegalArgumentException("Both 'code' and 'state' query parameters are required.");
        }

        purgeExpiredStates();
        PendingState pending = pendingStates.remove(state);
        if (pending == null || Instant.now().isAfter(pending.expiresAt())) {
            throw new IllegalArgumentException("Invalid or expired GitHub OAuth state parameter.");
        }

        if (!properties.isConfigured()) {
            throw new IllegalStateException(
                    "GitHub OAuth credentials are missing; authorization code cannot be exchanged yet.");
        }

        String accessToken = gitHubOAuthClient.exchangeCodeForToken(code);
        GitHubUserInfo userInfo = gitHubOAuthClient.fetchUserProfile(accessToken);

        connectionsByUserId.put(pending.userId(), new StoredConnection(accessToken, userInfo, Instant.now()));

        return new CallbackStatus(
                "CONNECTED",
                "GitHub account @" + userInfo.login() + " connected. Token is stored in backend memory only.",
                userInfo,
                false
        );
    }

    private List<String> missingConfigurationKeys() {
        List<String> missing = new ArrayList<>();
        if (properties.getClientId().isBlank()) {
            missing.add("GITHUB_CLIENT_ID");
        }
        if (properties.getClientSecret().isBlank()) {
            missing.add("GITHUB_CLIENT_SECRET");
        }
        if (properties.getRedirectUri().isBlank()) {
            missing.add("GITHUB_REDIRECT_URI");
        }
        return List.copyOf(missing);
    }

    private String generateStateToken() {
        byte[] bytes = new byte[24];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private void purgeExpiredStates() {
        Instant now = Instant.now();
        pendingStates.entrySet().removeIf(entry -> now.isAfter(entry.getValue().expiresAt()));
    }

    private static UUID parseChallengeId(String challengeId) {
        if (challengeId == null || challengeId.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(challengeId.trim());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid challengeId format; expected a UUID.");
        }
    }

    void seedPendingStateForTest(String state, UUID userId, Instant expiresAt) {
        pendingStates.put(state, new PendingState(userId, null, expiresAt));
    }

    void seedPendingStateForTest(String state, UUID userId, UUID challengeId, Instant expiresAt) {
        pendingStates.put(state, new PendingState(userId, challengeId, expiresAt));
    }

    private record PendingState(UUID userId, UUID challengeId, Instant expiresAt) {
    }

    private record StoredConnection(String accessToken, GitHubUserInfo user, Instant connectedAt) {
    }
}
