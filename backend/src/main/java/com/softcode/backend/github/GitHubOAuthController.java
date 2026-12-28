package com.softcode.backend.github;

import com.softcode.backend.auth.ApiError;
import com.softcode.backend.github.GitHubOAuthClient.GitHubOAuthExchangeException;
import com.softcode.backend.github.GitHubOAuthResponse.AuthorizationStart;
import com.softcode.backend.github.GitHubOAuthResponse.AuthorizationStartRequest;
import com.softcode.backend.github.GitHubOAuthResponse.CallbackRedirect;
import com.softcode.backend.github.GitHubOAuthResponse.ConnectionStatus;
import com.softcode.backend.model.User;
import com.softcode.backend.repository.UserRepository;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

/**
 * REST endpoints for the GitHub OAuth authorization flow.
 * Never returns client secrets or GitHub access tokens to frontend clients.
 */
@RestController
@RequestMapping("/api/github/oauth")
@EnableConfigurationProperties(GitHubOAuthProperties.class)
public class GitHubOAuthController {

    private final GitHubOAuthService gitHubOAuthService;
    private final GitHubOAuthProperties properties;
    private final UserRepository userRepository;

    public GitHubOAuthController(
            GitHubOAuthService gitHubOAuthService,
            GitHubOAuthProperties properties,
            UserRepository userRepository) {
        this.gitHubOAuthService = gitHubOAuthService;
        this.properties = properties;
        this.userRepository = userRepository;
    }

    @GetMapping("/status")
    public ResponseEntity<?> getStatus(Authentication authentication) {
        User user = resolveUser(authentication);
        if (user == null) {
            return unauthorized();
        }
        ConnectionStatus status = gitHubOAuthService.getStatus(user.getUserId());
        return ResponseEntity.ok(status);
    }

    @PostMapping("/start")
    public ResponseEntity<?> startAuthorization(
            Authentication authentication,
            @RequestBody(required = false) AuthorizationStartRequest request) {
        User user = resolveUser(authentication);
        if (user == null) {
            return unauthorized();
        }
        String challengeId = request == null ? null : request.challengeId();
        AuthorizationStart response = gitHubOAuthService.startAuthorization(user.getUserId(), challengeId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/callback")
    public ResponseEntity<Void> callback(
            @RequestParam(value = "code", required = false) String code,
            @RequestParam(value = "state", required = false) String state,
            @RequestParam(value = "error", required = false) String error) {
        CallbackRedirect result = gitHubOAuthService.processCallbackForRedirect(code, state, error);

        UriComponentsBuilder redirectBuilder = UriComponentsBuilder.fromUriString(properties.getFrontendRedirectUri());
        if (result.challengeId() != null) {
            redirectBuilder.replacePath("/questions/" + result.challengeId() + "/workspace");
        }
        URI redirectTarget = redirectBuilder
                .replaceQueryParam("github", result.outcome())
                .build()
                .encode()
                .toUri();

        return ResponseEntity.status(HttpStatus.FOUND)
                .location(redirectTarget)
                .build();
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiError> handleNotConfigured(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(ApiError.of("GITHUB_OAUTH_NOT_CONFIGURED", ex.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiError> handleInvalidCallback(IllegalArgumentException ex) {
        return ResponseEntity.badRequest()
                .body(ApiError.of("VALIDATION_FAILED", ex.getMessage()));
    }

    @ExceptionHandler(GitHubOAuthExchangeException.class)
    public ResponseEntity<ApiError> handleExchangeFailure(GitHubOAuthExchangeException ex) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(ApiError.of("GITHUB_OAUTH_FAILED", ex.getMessage()));
    }

    private User resolveUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        return userRepository.findByEmail(authentication.getName()).orElse(null);
    }

    private static ResponseEntity<ApiError> unauthorized() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiError.of("UNAUTHORIZED", "Authentication required."));
    }
}
