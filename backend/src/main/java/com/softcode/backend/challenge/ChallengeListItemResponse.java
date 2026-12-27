package com.softcode.backend.challenge;

import java.util.UUID;

import com.softcode.backend.model.Challenge;

public record ChallengeListItemResponse(
        UUID id,
        String title,
        String difficulty,
        String category) {

    public static ChallengeListItemResponse from(Challenge challenge) {
        return new ChallengeListItemResponse(
                challenge.getChallengeId(),
                challenge.getTitle(),
                challenge.getDifficulty(),
                challenge.getCategory());
    }
}
