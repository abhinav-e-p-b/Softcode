package com.softcode.backend.challenge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;
import com.softcode.backend.model.Challenge;
import com.softcode.backend.model.User;
import com.softcode.backend.repository.ChallengeRepository;
import com.softcode.backend.repository.UserRepository;
import com.softcode.backend.security.JwtService;

@SpringBootTest
@AutoConfigureMockMvc
class ChallengeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ChallengeRepository challengeRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    private String bearerToken;

    @BeforeEach
    void setUp() {
        User user = userRepository.findByEmail("challenges-test@softcode.dev")
                .orElseGet(() -> {
                    User u = new User("Challenge Tester", "challenges-test@softcode.dev", "hashed");
                    u.setRole("CANDIDATE");
                    return userRepository.save(u);
                });
        bearerToken = "Bearer " + jwtService.generateToken(user);
    }

    @Test
    void listChallengesRequiresAuth() throws Exception {
        mockMvc.perform(get("/api/challenges"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void listChallengesReturnsSeededChallenges() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/challenges")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").isNumber())
                .andExpect(jsonPath("$.items").isArray())
                .andReturn();

        String json = result.getResponse().getContentAsString();
        int total = JsonPath.read(json, "$.total");
        List<String> titles = JsonPath.read(json, "$.items[*].title");
        List<String> categories = JsonPath.read(json, "$.items[*].category");

        assertThat(total).isEqualTo(titles.size()).isGreaterThanOrEqualTo(2);
        assertThat(titles).contains("TaskFlow Layering Review", "Scalable Web Service Design");
        assertThat(categories).contains("ARCHITECTURE", "SYSTEM_DESIGN");
    }

    @Test
    void getChallengeDetailMatchesContractForBothCategories() throws Exception {
        Challenge codeChallenge = challengeRepository.findByTitle("TaskFlow Layering Review").orElseThrow();
        mockMvc.perform(get("/api/challenges/{id}", codeChallenge.getChallengeId())
                        .header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(codeChallenge.getChallengeId().toString()))
                .andExpect(jsonPath("$.title").value("TaskFlow Layering Review"))
                .andExpect(jsonPath("$.difficulty").value("EASY"))
                .andExpect(jsonPath("$.category").value("ARCHITECTURE"))
                .andExpect(jsonPath("$.description").isNotEmpty())
                .andExpect(jsonPath("$.instructions").isNotEmpty())
                .andExpect(jsonPath("$.acceptanceCriteria").isArray())
                .andExpect(jsonPath("$.acceptanceCriteria.length()").value(2))
                .andExpect(jsonPath("$.starterUrl").value("https://example.com/softcode/taskflow-starter.zip"));

        Challenge designChallenge = challengeRepository.findByTitle("Scalable Web Service Design").orElseThrow();
        mockMvc.perform(get("/api/challenges/{id}", designChallenge.getChallengeId())
                        .header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(designChallenge.getChallengeId().toString()))
                .andExpect(jsonPath("$.title").value("Scalable Web Service Design"))
                .andExpect(jsonPath("$.difficulty").value("MEDIUM"))
                .andExpect(jsonPath("$.category").value("SYSTEM_DESIGN"))
                .andExpect(jsonPath("$.description").isNotEmpty())
                .andExpect(jsonPath("$.instructions").isNotEmpty())
                .andExpect(jsonPath("$.acceptanceCriteria").isArray())
                .andExpect(jsonPath("$.acceptanceCriteria.length()").value(2))
                .andExpect(jsonPath("$.starterUrl").doesNotExist());
    }

    @Test
    void getChallengeReturnsNotFoundForUnknownOrInvalidId() throws Exception {
        mockMvc.perform(get("/api/challenges/{id}", UUID.randomUUID())
                        .header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.fields").doesNotExist());

        mockMvc.perform(get("/api/challenges/not-a-uuid")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.fields").doesNotExist());
    }
}
