package com.softcode.backend.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.softcode.backend.model.AnalysisRun;

public interface AnalysisRunRepository extends JpaRepository<AnalysisRun, UUID> {

    Optional<AnalysisRun> findByRunIdAndUser_UserId(UUID runId, UUID userId);

    List<AnalysisRun> findByUser_UserIdOrderByStartedAtDesc(UUID userId);

    List<AnalysisRun> findTop10ByUser_UserIdOrderByStartedAtDesc(UUID userId);

    List<AnalysisRun> findByUser_UserIdAndChallenge_ChallengeIdOrderByStartedAtDesc(UUID userId, UUID challengeId);
}
