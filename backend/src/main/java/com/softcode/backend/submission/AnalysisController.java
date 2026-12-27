package com.softcode.backend.submission;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.softcode.backend.ai.ExplanationResponse;
import com.softcode.backend.auth.ApiError;
import com.softcode.backend.model.Challenge;
import com.softcode.backend.model.User;
import com.softcode.backend.repository.ChallengeRepository;
import com.softcode.backend.repository.UserRepository;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class AnalysisController {

    private final AnalysisService analysisService;
    private final ChallengeRepository challengeRepository;
    private final UserRepository userRepository;

    public AnalysisController(
            AnalysisService analysisService,
            ChallengeRepository challengeRepository,
            UserRepository userRepository) {
        this.analysisService = analysisService;
        this.challengeRepository = challengeRepository;
        this.userRepository = userRepository;
    }

    @PostMapping(
            value = "/challenges/{challengeId}/analyses",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> submitCodeAnalysis(
            Authentication authentication,
            @PathVariable String challengeId,
            @RequestParam(value = "file", required = false) MultipartFile file) {
        User user = resolveUser(authentication);
        if (user == null) {
            return unauthorized();
        }
        Challenge challenge = resolveChallenge(challengeId);
        if (challenge == null) {
            return notFound("Challenge not found.");
        }

        AnalysisRunResponse response = analysisService.submitCodeAnalysis(user, challenge, file);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping(
            value = "/challenges/{challengeId}/designs",
            consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> submitDesignAnalysis(
            Authentication authentication,
            @PathVariable String challengeId,
            @Valid @RequestBody DesignRequest request) {
        User user = resolveUser(authentication);
        if (user == null) {
            return unauthorized();
        }
        Challenge challenge = resolveChallenge(challengeId);
        if (challenge == null) {
            return notFound("Challenge not found.");
        }

        AnalysisRunResponse response = analysisService.submitDesignAnalysis(user, challenge, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/analyses/{runId}")
    public ResponseEntity<?> getAnalysisRun(
            Authentication authentication,
            @PathVariable String runId) {
        User user = resolveUser(authentication);
        if (user == null) {
            return unauthorized();
        }
        UUID id = parseUuid(runId);
        if (id == null) {
            return notFound("Analysis run not found.");
        }

        AnalysisRunResponse response = analysisService.getRun(user, id);
        if (response == null) {
            return notFound("Analysis run not found.");
        }
        return ResponseEntity.ok(response);
    }

    @GetMapping("/analyses/{runId}/findings")
    public ResponseEntity<?> getAnalysisFindings(
            Authentication authentication,
            @PathVariable String runId) {
        User user = resolveUser(authentication);
        if (user == null) {
            return unauthorized();
        }
        UUID id = parseUuid(runId);
        if (id == null) {
            return notFound("Analysis run not found.");
        }

        FindingsListResponse response = analysisService.getFindings(user, id);
        if (response == null) {
            return notFound("Analysis run not found.");
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/analyses/{runId}/findings/{findingId}/explanation")
    public ResponseEntity<?> explainFinding(
            Authentication authentication,
            @PathVariable String runId,
            @PathVariable String findingId) {
        User user = resolveUser(authentication);
        if (user == null) {
            return unauthorized();
        }
        UUID parsedRunId = parseUuid(runId);
        UUID parsedFindingId = parseUuid(findingId);
        if (parsedRunId == null || parsedFindingId == null) {
            return notFound("Finding not found.");
        }

        ExplanationResponse response = analysisService.explainFinding(user, parsedRunId, parsedFindingId);
        if (response == null) {
            return notFound("Finding not found.");
        }
        return ResponseEntity.ok(response);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiError> handleBadUpload(IllegalArgumentException ex) {
        return ResponseEntity.badRequest()
                .body(ApiError.of("VALIDATION_FAILED", ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidationErrors(MethodArgumentNotValidException ex) {
        List<ApiError.FieldError> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> new ApiError.FieldError(err.getField(), err.getDefaultMessage()))
                .toList();
        return ResponseEntity.badRequest()
                .body(new ApiError("VALIDATION_FAILED", "Check the highlighted fields.", fieldErrors));
    }

    private User resolveUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        return userRepository.findByEmail(authentication.getName()).orElse(null);
    }

    private Challenge resolveChallenge(String challengeId) {
        UUID id = parseUuid(challengeId);
        if (id == null) {
            return null;
        }
        return challengeRepository.findById(id).orElse(null);
    }

    private static UUID parseUuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private static ResponseEntity<ApiError> unauthorized() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiError.of("UNAUTHORIZED", "Authentication required."));
    }

    private static ResponseEntity<ApiError> notFound(String message) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiError.of("NOT_FOUND", message));
    }
}
