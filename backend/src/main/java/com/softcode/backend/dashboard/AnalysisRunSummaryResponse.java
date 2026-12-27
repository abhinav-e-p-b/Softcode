package com.softcode.backend.dashboard;

import java.time.Instant;
import java.util.UUID;

import com.softcode.backend.model.AnalysisRun;

public record AnalysisRunSummaryResponse(
        UUID id,
        UUID challengeId,
        String challengeTitle,
        String type,
        String status,
        Instant startedAt,
        Instant completedAt,
        String failureMessage,
        Integer score,
        Summary summary) {

    public record Summary(int pass, int concern, int unknown) {
    }

    public static AnalysisRunSummaryResponse from(AnalysisRun run) {
        return new AnalysisRunSummaryResponse(
                run.getRunId(),
                run.getChallenge().getChallengeId(),
                run.getChallenge().getTitle(),
                run.getType(),
                run.getStatus(),
                run.getStartedAt(),
                run.getCompletedAt(),
                run.getFailureMessage(),
                run.getScore(),
                new Summary(run.getPassCount(), run.getConcernCount(), run.getUnknownCount()));
    }
}
