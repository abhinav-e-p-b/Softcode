package com.softcode.backend.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;
import com.softcode.backend.model.AnalysisRun;
import com.softcode.backend.model.Challenge;
import com.softcode.backend.model.User;
import com.softcode.backend.repository.AnalysisRunRepository;
import com.softcode.backend.repository.ChallengeRepository;
import com.softcode.backend.repository.UserRepository;
import com.softcode.backend.security.JwtService;

@SpringBootTest
@AutoConfigureMockMvc
class DashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ChallengeRepository challengeRepository;

    @Autowired
    private AnalysisRunRepository analysisRunRepository;

    @Autowired
    private JwtService jwtService;

    private User userA;
    private User userB;
    private String tokenA;
    private String tokenB;
    private Challenge codeChallenge;
    private Challenge designChallenge;

    @BeforeEach
    void setUp() {
        userA = userRepository.findByEmail("dash-a@softcode.dev")
                .orElseGet(() -> {
                    User u = new User("Dash User A", "dash-a@softcode.dev", "hashed");
                    u.setRole("CANDIDATE");
                    return userRepository.save(u);
                });
        userB = userRepository.findByEmail("dash-b@softcode.dev")
                .orElseGet(() -> {
                    User u = new User("Dash User B", "dash-b@softcode.dev", "hashed");
                    u.setRole("CANDIDATE");
                    return userRepository.save(u);
                });

        analysisRunRepository.deleteAll(analysisRunRepository.findByUser_UserIdOrderByStartedAtDesc(userA.getUserId()));
        analysisRunRepository.deleteAll(analysisRunRepository.findByUser_UserIdOrderByStartedAtDesc(userB.getUserId()));

        tokenA = "Bearer " + jwtService.generateToken(userA);
        tokenB = "Bearer " + jwtService.generateToken(userB);
        codeChallenge = challengeRepository.findByTitle("TaskFlow Layering Review").orElseThrow();
        designChallenge = challengeRepository.findByTitle("Scalable Web Service Design").orElseThrow();
    }

    @Test
    void endpointsRequireAuth() throws Exception {
        mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        mockMvc.perform(get("/api/analyses"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void emptyStateReturnsChallengesAndNoRuns() throws Exception {
        mockMvc.perform(get("/api/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.challenges").isArray())
                .andExpect(jsonPath("$.challenges.length()").value(2))
                .andExpect(jsonPath("$.recentRuns").isArray())
                .andExpect(jsonPath("$.recentRuns.length()").value(0));

        mockMvc.perform(get("/api/analyses")
                        .header(HttpHeaders.AUTHORIZATION, tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    void populatedStateOrdersNewestFirstFiltersByChallengeAndIsolatesUsers() throws Exception {
        saveRun(userA, codeChallenge, "CODE", 70, 1, 1, 0, Instant.parse("2026-12-22T09:10:00Z"));
        saveRun(userA, designChallenge, "DESIGN", 85, 1, 1, 0, Instant.parse("2026-12-22T09:20:00Z"));
        saveRun(userB, codeChallenge, "CODE", 100, 2, 0, 0, Instant.parse("2026-12-22T09:30:00Z"));

        // Dashboard for User A: only User A's 2 runs, newest first (DESIGN before CODE)
        MvcResult dashResult = mockMvc.perform(get("/api/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.challenges.length()").value(2))
                .andExpect(jsonPath("$.recentRuns.length()").value(2))
                .andExpect(jsonPath("$.recentRuns[0].type").value("DESIGN"))
                .andExpect(jsonPath("$.recentRuns[0].challengeTitle").value("Scalable Web Service Design"))
                .andExpect(jsonPath("$.recentRuns[0].score").value(85))
                .andExpect(jsonPath("$.recentRuns[0].summary.pass").value(1))
                .andExpect(jsonPath("$.recentRuns[0].summary.concern").value(1))
                .andExpect(jsonPath("$.recentRuns[0].summary.unknown").value(0))
                .andExpect(jsonPath("$.recentRuns[1].type").value("CODE"))
                .andExpect(jsonPath("$.recentRuns[1].challengeTitle").value("TaskFlow Layering Review"))
                .andExpect(jsonPath("$.recentRuns[1].score").value(70))
                .andReturn();

        List<String> dashTypes = JsonPath.read(dashResult.getResponse().getContentAsString(), "$.recentRuns[*].type");
        assertThat(dashTypes).containsExactly("DESIGN", "CODE");

        // Filter /api/analyses by code challenge
        mockMvc.perform(get("/api/analyses")
                        .param("challengeId", codeChallenge.getChallengeId().toString())
                        .header(HttpHeaders.AUTHORIZATION, tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].type").value("CODE"))
                .andExpect(jsonPath("$.items[0].score").value(70));

        // Malformed challengeId -> 404 NOT_FOUND
        mockMvc.perform(get("/api/analyses")
                        .param("challengeId", "bad-uuid")
                        .header(HttpHeaders.AUTHORIZATION, tokenA))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));

        // User B only sees their own 1 run
        mockMvc.perform(get("/api/analyses")
                        .header(HttpHeaders.AUTHORIZATION, tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].score").value(100));
    }

    private void saveRun(
            User user,
            Challenge challenge,
            String type,
            Integer score,
            int pass,
            int concern,
            int unknown,
            Instant startedAt) {
        AnalysisRun run = new AnalysisRun();
        run.setUser(user);
        run.setChallenge(challenge);
        run.setType(type);
        run.setStatus("COMPLETED");
        run.setStartedAt(startedAt);
        run.setCompletedAt(startedAt.plusSeconds(2));
        run.setScore(score);
        run.setPassCount(pass);
        run.setConcernCount(concern);
        run.setUnknownCount(unknown);
        run.setFindingsJson("[]");
        run.setSubmissionName("test");
        analysisRunRepository.save(run);
    }
}
