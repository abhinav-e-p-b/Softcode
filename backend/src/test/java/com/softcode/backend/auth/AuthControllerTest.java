package com.softcode.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;
import com.softcode.backend.model.User;
import com.softcode.backend.repository.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        userRepository.findByEmail("alice@softcode.dev").ifPresent(userRepository::delete);
    }

    @Test
    void registerLoginAndMeFlowMatchesContract() throws Exception {
        String registerPayload = """
                {
                  "name": "Alice Dev",
                  "email": "Alice@SoftCode.dev",
                  "password": "password123"
                }
                """;

        MvcResult registerResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.expiresAt").isNotEmpty())
                .andExpect(jsonPath("$.user.id").isNotEmpty())
                .andExpect(jsonPath("$.user.userId").doesNotExist())
                .andExpect(jsonPath("$.user.createdAt").doesNotExist())
                .andExpect(jsonPath("$.user.name").value("Alice Dev"))
                .andExpect(jsonPath("$.user.email").value("alice@softcode.dev"))
                .andExpect(jsonPath("$.user.role").value("CANDIDATE"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
                .andReturn();

        String registerJson = registerResult.getResponse().getContentAsString();
        String registerToken = JsonPath.read(registerJson, "$.token");
        String expiresAtStr = JsonPath.read(registerJson, "$.expiresAt");
        assertThat(registerToken).isNotBlank();
        assertThat(Instant.parse(expiresAtStr)).isAfter(Instant.now());

        User saved = userRepository.findByEmail("alice@softcode.dev").orElseThrow();
        assertThat(saved.getPasswordHash()).isNotEqualTo("password123");
        assertThat(passwordEncoder.matches("password123", saved.getPasswordHash())).isTrue();
        assertThat(saved.getRole()).isEqualTo("CANDIDATE");

        // Duplicate email (different case) -> 409 Conflict with EMAIL_TAKEN
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_TAKEN"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.fields").doesNotExist());

        // Login with valid credentials -> 200 OK
        String loginPayload = """
                {
                  "email": "alice@softcode.dev",
                  "password": "password123"
                }
                """;
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.expiresAt").isNotEmpty())
                .andExpect(jsonPath("$.user.id").value(saved.getUserId().toString()))
                .andExpect(jsonPath("$.user.userId").doesNotExist())
                .andExpect(jsonPath("$.user.createdAt").doesNotExist())
                .andExpect(jsonPath("$.user.email").value("alice@softcode.dev"))
                .andExpect(jsonPath("$.user.role").value("CANDIDATE"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
                .andReturn();

        String loginJson = loginResult.getResponse().getContentAsString();
        String loginToken = JsonPath.read(loginJson, "$.token");
        String loginExpiresAt = JsonPath.read(loginJson, "$.expiresAt");
        assertThat(Instant.parse(loginExpiresAt)).isAfter(Instant.now());

        // GET /api/auth/me with valid Bearer token -> 200 OK
        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + loginToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(saved.getUserId().toString()))
                .andExpect(jsonPath("$.userId").doesNotExist())
                .andExpect(jsonPath("$.createdAt").doesNotExist())
                .andExpect(jsonPath("$.name").value("Alice Dev"))
                .andExpect(jsonPath("$.email").value("alice@softcode.dev"))
                .andExpect(jsonPath("$.role").value("CANDIDATE"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void registerRejectsInvalidInputWithContractErrorArray() throws Exception {
        String invalidPayload = """
                {
                  "name": "",
                  "email": "not-an-email",
                  "password": "%s"
                }
                """.formatted("a".repeat(73));

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.fields").isArray())
                .andReturn();

        List<String> fields = JsonPath.read(result.getResponse().getContentAsString(), "$.fields[*].field");
        assertThat(fields).contains("name", "email", "password");
    }

    @Test
    void loginRejectsBadCredentialsWithUnauthorizedCode() throws Exception {
        String unknownUserPayload = """
                {
                  "email": "missing@softcode.dev",
                  "password": "password123"
                }
                """;
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(unknownUserPayload))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.fields").doesNotExist());

        User user = new User("Alice Dev", "alice@softcode.dev", passwordEncoder.encode("correct-pass"));
        user.setRole("CANDIDATE");
        userRepository.save(user);

        String wrongPasswordPayload = """
                {
                  "email": "alice@softcode.dev",
                  "password": "wrong-password"
                }
                """;
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(wrongPasswordPayload))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void meRequiresValidBearerTokenWithUnauthorizedPayload() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.message").isNotEmpty());

        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void openApiDocsAndCorsAreConfigured() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").exists());

        mockMvc.perform(options("/api/auth/login")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Content-Type,Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"));
    }
}
