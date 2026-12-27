package com.softcode.backend.challenge;

import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.softcode.backend.model.Challenge;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ChallengeDetailResponse(
        UUID id,
        String title,
        String difficulty,
        String category,
        String description,
        String instructions,
        List<String> acceptanceCriteria,
        String starterUrl) {

    public static ChallengeDetailResponse from(Challenge challenge) {
        return new ChallengeDetailResponse(
                challenge.getChallengeId(),
                challenge.getTitle(),
                challenge.getDifficulty(),
                challenge.getCategory(),
                challenge.getDescription(),
                challenge.getInstructions(),
                List.copyOf(challenge.getAcceptanceCriteria()),
                challenge.getStarterRepo());
    }
}
