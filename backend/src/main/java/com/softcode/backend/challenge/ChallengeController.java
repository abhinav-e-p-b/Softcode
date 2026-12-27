package com.softcode.backend.challenge;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.softcode.backend.auth.ApiError;
import com.softcode.backend.repository.ChallengeRepository;

@RestController
@RequestMapping("/api/challenges")
public class ChallengeController {

    private final ChallengeRepository challengeRepository;

    public ChallengeController(ChallengeRepository challengeRepository) {
        this.challengeRepository = challengeRepository;
    }

    @GetMapping
    public ChallengeListResponse listChallenges() {
        List<ChallengeListItemResponse> items = challengeRepository.findAll().stream()
                .map(ChallengeListItemResponse::from)
                .toList();
        return new ChallengeListResponse(items.size(), items);
    }

    @GetMapping("/{challengeId}")
    public ResponseEntity<?> getChallenge(@PathVariable String challengeId) {
        UUID id;
        try {
            id = UUID.fromString(challengeId);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiError.of("NOT_FOUND", "Challenge not found."));
        }

        return challengeRepository.findById(id)
                .<ResponseEntity<?>>map(challenge -> ResponseEntity.ok(ChallengeDetailResponse.from(challenge)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(ApiError.of("NOT_FOUND", "Challenge not found.")));
    }
}
