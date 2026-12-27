package com.softcode.backend.dashboard;

import java.util.List;

import com.softcode.backend.challenge.ChallengeListItemResponse;

public record DashboardResponse(
        List<ChallengeListItemResponse> challenges,
        List<AnalysisRunSummaryResponse> recentRuns) {
}
