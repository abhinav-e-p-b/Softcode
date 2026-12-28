package com.softcode.backend.github;

import com.jayway.jsonpath.JsonPath;
import com.softcode.backend.github.GitHubOAuthClient.GitHubOAuthExchangeException;
import com.softcode.backend.github.GitHubOAuthResponse.GitHubUserInfo;
import com.softcode.backend.model.User;
import com.softcode.backend.repository.UserRepository;
import com.softcode.backend.security.JwtService;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class GitHubOAuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    private String token;

    @BeforeEach
    void setUp() {
        User user = userRepository.findByEmail("github-oauth-test@softcode.dev")
                .orElseGet(() -> {
                    User u = new User("GitHub Test User", "github-oauth-test@softcode.dev", "hashed");
                    u.setRole("CANDIDATE");
                    return userRepository.save(u);
                });
        token = "Bearer " + jwtService.generateToken(user);
    }

    @Test
    void statusAndStartRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/github/oauth/status"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/github/oauth/start"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void reportsMissingConfigurationWhenCredentialsAreUnset() throws Exception {
        mockMvc.perform(get("/api/github/oauth/status")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.configured").value(false))
                .andExpect(jsonPath("$.authorizationEnabled").value(false))
                .andExpect(jsonPath("$.connected").value(false))
                .andExpect(jsonPath("$.missingConfiguration").isArray());

        mockMvc.perform(post("/api/github/oauth/start")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("GITHUB_OAUTH_NOT_CONFIGURED"));
    }

    @Test
    void callbackRejectsMissingOrInvalidState() throws Exception {
        mockMvc.perform(get("/api/github/oauth/callback"))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, "http://localhost:5173?github=error"));

        mockMvc.perform(get("/api/github/oauth/callback")
                        .param("code", "dummy-code")
                        .param("state", "invalid-state"))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, "http://localhost:5173?github=error"))
                .andExpect(header().string(HttpHeaders.LOCATION, not(containsString("dummy-code"))));

        mockMvc.perform(get("/api/github/oauth/status")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.connected").value(false));
    }

    @Test
    void callbackHandlesDeniedAuthorizationError() throws Exception {
        mockMvc.perform(get("/api/github/oauth/callback")
                        .param("error", "access_denied"))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, "http://localhost:5173?github=denied"));
    }

    @Test
    void gitHubOAuthClientHandlesTokenExchangeAndUserLookupViaLocalMockServer() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        int port = server.getAddress().getPort();

        server.createContext("/token/ok", exchange -> {
            byte[] body = "{\"access_token\":\"gho_mocked_token_123\",\"token_type\":\"bearer\"}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.createContext("/token/bad-code", exchange -> {
            byte[] body = "{\"error\":\"bad_verification_code\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.createContext("/token/malformed", exchange -> {
            byte[] body = "not-json".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.createContext("/user/ok", exchange -> {
            String auth = exchange.getRequestHeaders().getFirst("Authorization");
            if (!"Bearer gho_mocked_token_123".equals(auth)) {
                exchange.sendResponseHeaders(401, -1);
                return;
            }
            byte[] body = "{\"id\":42,\"login\":\"hakku-dev\",\"html_url\":\"https://github.com/hakku-dev\"}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.createContext("/user/fail", exchange -> exchange.sendResponseHeaders(500, -1));
        server.start();

        try {
            GitHubOAuthProperties props = new GitHubOAuthProperties();
            props.setClientId("cid");
            props.setClientSecret("csecret");
            props.setRedirectUri("http://localhost:8080/api/github/oauth/callback");
            props.setTokenUrl("http://localhost:" + port + "/token/ok");
            props.setUserApiUrl("http://localhost:" + port + "/user/ok");
            props.setTimeoutSeconds(5);

            GitHubOAuthClient client = new GitHubOAuthClient(props);
            String accessToken = client.exchangeCodeForToken("valid-code");
            assertEquals("gho_mocked_token_123", accessToken);

            GitHubUserInfo profile = client.fetchUserProfile(accessToken);
            assertEquals(42L, profile.id());
            assertEquals("hakku-dev", profile.login());
            assertEquals("https://github.com/hakku-dev", profile.htmlUrl());

            props.setTokenUrl("http://localhost:" + port + "/token/bad-code");
            GitHubOAuthExchangeException badCodeEx = assertThrows(
                    GitHubOAuthExchangeException.class,
                    () -> client.exchangeCodeForToken("bad-code")
            );
            assertTrue(badCodeEx.getMessage().contains("bad_verification_code"));

            props.setTokenUrl("http://localhost:" + port + "/token/malformed");
            assertThrows(GitHubOAuthExchangeException.class, () -> client.exchangeCodeForToken("code"));

            props.setUserApiUrl("http://localhost:" + port + "/user/fail");
            assertThrows(GitHubOAuthExchangeException.class, () -> client.fetchUserProfile(accessToken));
        } finally {
            server.stop(0);
        }
    }
}
