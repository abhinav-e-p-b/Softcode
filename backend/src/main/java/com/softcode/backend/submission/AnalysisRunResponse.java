package com.softcode.backend.submission;

import java.time.Instant;
import java.util.UUID;

import com.softcode.backend.model.AnalysisRun;

public record AnalysisRunResponse(
        UUID id,
        UUID challengeId,
        String type,
        String status,
        Instant startedAt,
        Instant completedAt,
        String failureMessage,
        Integer score,
        Summary summary) {

    public record Summary(int pass, int concern, int unknown) {
    }

    public static AnalysisRunResponse from(AnalysisRun run) {
        Summary summary = "COMPLETED".equals(run.getStatus())
                ? new Summary(run.getPassCount(), run.getConcernCount(), run.getUnknownCount())
                : null;
        return new AnalysisRunResponse(
                run.getRunId(),
                run.getChallenge().getChallengeId(),
                run.getType(),
                run.getStatus(),
                run.getStartedAt(),
                run.getCompletedAt(),
                run.getFailureMessage(),
                run.getScore(),
                summary);
    }
}
