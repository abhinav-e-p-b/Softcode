package com.softcode.backend.github;

import com.jayway.jsonpath.JsonPath;
import com.softcode.backend.github.GitHubOAuthClient.GitHubOAuthExchangeException;
import com.softcode.backend.github.GitHubOAuthResponse.GitHubUserInfo;
import com.softcode.backend.model.User;
import com.softcode.backend.repository.UserRepository;
import com.softcode.backend.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ConfiguredGitHubOAuthControllerTest {

    private static final String TEST_SECRET = "super-secret-value-never-exposed";
    private static final String TEST_TOKEN = "gho_never_expose_this_token";

    @DynamicPropertySource
    static void configureOAuth(DynamicPropertyRegistry registry) {
        registry.add("softcode.github.oauth.client-id", () -> "test-client-id");
        registry.add("softcode.github.oauth.client-secret", () -> TEST_SECRET);
        registry.add("softcode.github.oauth.redirect-uri", () -> "http://localhost:8080/api/github/oauth/callback");
        registry.add("softcode.github.oauth.scope", () -> "read:user repo");
    }

    @MockitoBean
    private GitHubOAuthClient gitHubOAuthClient;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private GitHubOAuthService gitHubOAuthService;

    private User user;
    private String token;

    @BeforeEach
    void setUp() {
        user = userRepository.findByEmail("github-oauth-configured@softcode.dev")
                .orElseGet(() -> {
                    User u = new User("GitHub Configured User", "github-oauth-configured@softcode.dev", "hashed");
                    u.setRole("CANDIDATE");
                    return userRepository.save(u);
                });
        token = "Bearer " + jwtService.generateToken(user);
    }

    @Test
    void fullOAuthFlowExchangesCodeFetchesUserAndNeverExposesSecrets() throws Exception {
        when(gitHubOAuthClient.exchangeCodeForToken("sample-auth-code")).thenReturn(TEST_TOKEN);
        when(gitHubOAuthClient.fetchUserProfile(TEST_TOKEN))
                .thenReturn(new GitHubUserInfo(101L, "octo-student", "https://github.com/octo-student"));

        MvcResult startResult = mockMvc.perform(post("/api/github/oauth/start")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authorizationUrl", containsString("https://github.com/login/oauth/authorize")))
                .andExpect(jsonPath("$.authorizationUrl", containsString("client_id=test-client-id")))
                .andExpect(jsonPath("$.authorizationUrl", not(containsString(TEST_SECRET))))
                .andExpect(jsonPath("$.state").isNotEmpty())
                .andReturn();

        String state = JsonPath.read(startResult.getResponse().getContentAsString(), "$.state");

        MvcResult callbackResult = mockMvc.perform(get("/api/github/oauth/callback")
                        .param("code", "sample-auth-code")
                        .param("state", state))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, "http://localhost:5173?github=success"))
                .andReturn();

        String location = callbackResult.getResponse().getHeader(HttpHeaders.LOCATION);
        assertTrue(location != null && !location.contains(TEST_SECRET), "Client secret must not appear in redirect URL");
        assertTrue(!location.contains(TEST_TOKEN), "Access token must not appear in redirect URL");
        assertTrue(!location.contains("sample-auth-code"), "Authorization code must not appear in redirect URL");

        MvcResult statusResult = mockMvc.perform(get("/api/github/oauth/status")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.configured").value(true))
                .andExpect(jsonPath("$.connected").value(true))
                .andExpect(jsonPath("$.user.login").value("octo-student"))
                .andReturn();
        assertTrue(!statusResult.getResponse().getContentAsString().contains(TEST_TOKEN));

        // Replaying a consumed state token must fail and redirect to error.
        mockMvc.perform(get("/api/github/oauth/callback")
                        .param("code", "sample-auth-code")
                        .param("state", state))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, "http://localhost:5173?github=error"));
    }

    @Test
    void expiredStateIsRejected() throws Exception {
        gitHubOAuthService.seedPendingStateForTest(
                "expired-state-token",
                user.getUserId(),
                Instant.now().minusSeconds(5)
        );

        mockMvc.perform(get("/api/github/oauth/callback")
                        .param("code", "sample-auth-code")
                        .param("state", "expired-state-token"))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, "http://localhost:5173?github=error"));
    }

    @Test
    void tokenExchangeFailureRedirectsToError() throws Exception {
        when(gitHubOAuthClient.exchangeCodeForToken("invalid-code"))
                .thenThrow(new GitHubOAuthExchangeException("GitHub token exchange failed: bad_verification_code."));

        MvcResult startResult = mockMvc.perform(post("/api/github/oauth/start")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andReturn();
        String state = JsonPath.read(startResult.getResponse().getContentAsString(), "$.state");

        mockMvc.perform(get("/api/github/oauth/callback")
                        .param("code", "invalid-code")
                        .param("state", state))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, "http://localhost:5173?github=error"));
    }

    @Test
    void userApiFailureRedirectsToError() throws Exception {
        when(gitHubOAuthClient.exchangeCodeForToken("code-for-user-failure")).thenReturn("gho_temp");
        when(gitHubOAuthClient.fetchUserProfile("gho_temp"))
                .thenThrow(new GitHubOAuthExchangeException("GitHub user API returned HTTP 500."));

        MvcResult startResult = mockMvc.perform(post("/api/github/oauth/start")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andReturn();
        String state = JsonPath.read(startResult.getResponse().getContentAsString(), "$.state");

        mockMvc.perform(get("/api/github/oauth/callback")
                        .param("code", "code-for-user-failure")
                        .param("state", state))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, "http://localhost:5173?github=error"));
    }

    @Test
    void callbackWithChallengeIdRedirectsBackToSameWorkspaceForSuccessDeniedAndError() throws Exception {
        UUID challengeId = UUID.randomUUID();
        String expectedBase = "http://localhost:5173/questions/" + challengeId + "/workspace";

        when(gitHubOAuthClient.exchangeCodeForToken("ws-ok")).thenReturn(TEST_TOKEN);
        when(gitHubOAuthClient.fetchUserProfile(TEST_TOKEN))
                .thenReturn(new GitHubUserInfo(101L, "octo-student", "https://github.com/octo-student"));

        // Success redirect preserves challengeId and exposes no secrets/tokens/code
        MvcResult startOk = mockMvc.perform(post("/api/github/oauth/start")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"challengeId\":\"" + challengeId + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String okState = JsonPath.read(startOk.getResponse().getContentAsString(), "$.state");

        MvcResult okCallback = mockMvc.perform(get("/api/github/oauth/callback")
                        .param("code", "ws-ok")
                        .param("state", okState))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, expectedBase + "?github=success"))
                .andReturn();
        String okLocation = okCallback.getResponse().getHeader(HttpHeaders.LOCATION);
        assertTrue(okLocation != null && !okLocation.contains(TEST_TOKEN) && !okLocation.contains(TEST_SECRET)
                && !okLocation.contains("ws-ok"));

        // Denied redirect preserves challengeId
        MvcResult startDenied = mockMvc.perform(post("/api/github/oauth/start")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"challengeId\":\"" + challengeId + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String deniedState = JsonPath.read(startDenied.getResponse().getContentAsString(), "$.state");

        mockMvc.perform(get("/api/github/oauth/callback")
                        .param("error", "access_denied")
                        .param("state", deniedState))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, expectedBase + "?github=denied"));

        // Failed token exchange redirect preserves challengeId
        when(gitHubOAuthClient.exchangeCodeForToken("ws-fail"))
                .thenThrow(new GitHubOAuthExchangeException("token exchange failed"));
        MvcResult startFail = mockMvc.perform(post("/api/github/oauth/start")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"challengeId\":\"" + challengeId + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String failState = JsonPath.read(startFail.getResponse().getContentAsString(), "$.state");

        mockMvc.perform(get("/api/github/oauth/callback")
                        .param("code", "ws-fail")
                        .param("state", failState))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, expectedBase + "?github=error"));
    }

    @Test
    void startRejectsNonUuidChallengeIdToPreventOpenRedirect() throws Exception {
        mockMvc.perform(post("/api/github/oauth/start")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"challengeId\":\"https://evil.example/phish\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }
}
