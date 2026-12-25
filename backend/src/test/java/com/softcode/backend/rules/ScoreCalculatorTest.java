package com.softcode.backend.rules;

import com.softcode.backend.rules.EvaluationResult.Summary;
import com.softcode.backend.rules.Finding.Certainty;
import com.softcode.backend.rules.Finding.FindingStatus;
import com.softcode.backend.rules.Finding.Severity;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ScoreCalculatorTest {

    @Test
    void allPassScores100() {
        List<Finding> findings = List.of(
                finding("ARCH-01", FindingStatus.PASS, Severity.HIGH),
                finding("ARCH-02", FindingStatus.PASS, Severity.HIGH)
        );
        assertEquals(100, ScoreCalculator.computeScore(findings));
        assertEquals(new Summary(2, 0, 0), ScoreCalculator.summarize(findings));
    }

    @Test
    void singleHighConcernScores70() {
        List<Finding> findings = List.of(
                finding("ARCH-01", FindingStatus.PASS, Severity.HIGH),
                finding("ARCH-02", FindingStatus.CONCERN, Severity.HIGH)
        );
        assertEquals(70, ScoreCalculator.computeScore(findings));
        assertEquals(new Summary(1, 1, 0), ScoreCalculator.summarize(findings));
    }

    @Test
    void singleMediumConcernScores85() {
        List<Finding> findings = List.of(
                finding("SCALE-01", FindingStatus.PASS, Severity.HIGH),
                finding("SCALE-02", FindingStatus.CONCERN, Severity.MEDIUM)
        );
        assertEquals(85, ScoreCalculator.computeScore(findings));
    }

    @Test
    void highAndMediumConcernsScore55() {
        List<Finding> findings = List.of(
                finding("SCALE-01", FindingStatus.CONCERN, Severity.HIGH),
                finding("SCALE-02", FindingStatus.CONCERN, Severity.MEDIUM)
        );
        assertEquals(55, ScoreCalculator.computeScore(findings));
    }

    @Test
    void scoreIsClampedAtZero() {
        List<Finding> findings = List.of(
                finding("ARCH-01", FindingStatus.CONCERN, Severity.HIGH),
                finding("ARCH-02", FindingStatus.CONCERN, Severity.HIGH),
                finding("SCALE-01", FindingStatus.CONCERN, Severity.HIGH),
                finding("SCALE-02", FindingStatus.CONCERN, Severity.HIGH)
        );
        assertEquals(0, ScoreCalculator.computeScore(findings));
    }

    @Test
    void allUnknownReturnsNull() {
        List<Finding> findings = List.of(
                finding("ARCH-01", FindingStatus.UNKNOWN, Severity.HIGH),
                finding("ARCH-02", FindingStatus.UNKNOWN, Severity.HIGH)
        );
        assertNull(ScoreCalculator.computeScore(findings));
        assertEquals(new Summary(0, 0, 2), ScoreCalculator.summarize(findings));
    }

    @Test
    void passPlusUnknownScores100() {
        List<Finding> findings = List.of(
                finding("ARCH-01", FindingStatus.PASS, Severity.HIGH),
                finding("ARCH-02", FindingStatus.UNKNOWN, Severity.HIGH)
        );
        assertEquals(100, ScoreCalculator.computeScore(findings));
        assertEquals(new Summary(1, 0, 1), ScoreCalculator.summarize(findings));
    }

    @Test
    void lowAndInfoDeductZero() {
        List<Finding> findings = List.of(
                finding("ARCH-01", FindingStatus.CONCERN, Severity.LOW),
                finding("ARCH-02", FindingStatus.CONCERN, Severity.INFO)
        );
        assertEquals(100, ScoreCalculator.computeScore(findings));
    }

    @Test
    void emptyListReturnsNull() {
        assertNull(ScoreCalculator.computeScore(List.of()));
        assertEquals(new Summary(0, 0, 0), ScoreCalculator.summarize(List.of()));
    }

    private static Finding finding(String ruleId, FindingStatus status, Severity severity) {
        return new Finding(
                UUID.randomUUID(),
                ruleId,
                ruleId,
                status,
                severity,
                Certainty.OBSERVED,
                "test message",
                List.of()
        );
    }
}
