package com.softcode.backend.challenge;

import java.util.List;

public record ChallengeListResponse(int total, List<ChallengeListItemResponse> items) {
}
