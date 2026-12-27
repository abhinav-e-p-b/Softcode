package com.softcode.backend.dashboard;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.softcode.backend.auth.ApiError;
import com.softcode.backend.challenge.ChallengeListItemResponse;
import com.softcode.backend.model.AnalysisRun;
import com.softcode.backend.model.User;
import com.softcode.backend.repository.AnalysisRunRepository;
import com.softcode.backend.repository.ChallengeRepository;
import com.softcode.backend.repository.UserRepository;

@RestController
@RequestMapping("/api")
public class DashboardController {

    private final ChallengeRepository challengeRepository;
    private final AnalysisRunRepository analysisRunRepository;
    private final UserRepository userRepository;

    public DashboardController(
            ChallengeRepository challengeRepository,
            AnalysisRunRepository analysisRunRepository,
            UserRepository userRepository) {
        this.challengeRepository = challengeRepository;
        this.analysisRunRepository = analysisRunRepository;
        this.userRepository = userRepository;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<?> getDashboard(Authentication authentication) {
        User user = resolveUser(authentication);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiError.of("UNAUTHORIZED", "Authentication required."));
        }

        List<ChallengeListItemResponse> challenges = challengeRepository.findAll().stream()
                .map(ChallengeListItemResponse::from)
                .toList();

        List<AnalysisRunSummaryResponse> recentRuns = analysisRunRepository
                .findTop10ByUser_UserIdOrderByStartedAtDesc(user.getUserId()).stream()
                .map(AnalysisRunSummaryResponse::from)
                .toList();

        return ResponseEntity.ok(new DashboardResponse(challenges, recentRuns));
    }

    @GetMapping("/analyses")
    public ResponseEntity<?> listAnalyses(
            Authentication authentication,
            @RequestParam(value = "challengeId", required = false) String challengeId) {
        User user = resolveUser(authentication);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiError.of("UNAUTHORIZED", "Authentication required."));
        }

        List<AnalysisRun> runs;
        if (challengeId != null && !challengeId.isBlank()) {
            UUID parsedChallengeId;
            try {
                parsedChallengeId = UUID.fromString(challengeId);
            } catch (IllegalArgumentException ex) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(ApiError.of("NOT_FOUND", "Challenge not found."));
            }
            runs = analysisRunRepository.findByUser_UserIdAndChallenge_ChallengeIdOrderByStartedAtDesc(
                    user.getUserId(), parsedChallengeId);
        } else {
            runs = analysisRunRepository.findByUser_UserIdOrderByStartedAtDesc(user.getUserId());
        }

        List<AnalysisRunSummaryResponse> items = runs.stream()
                .map(AnalysisRunSummaryResponse::from)
                .toList();
        return ResponseEntity.ok(new AnalysisHistoryResponse(items.size(), items));
    }

    private User resolveUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        return userRepository.findByEmail(authentication.getName()).orElse(null);
    }
}
