package com.softcode.backend.rules;

import com.softcode.backend.rules.EvaluationResult.Summary;
import com.softcode.backend.rules.Finding.FindingStatus;
import com.softcode.backend.rules.Finding.Severity;

import java.util.List;

/**
 * Implements the Phase 1 SoftCode score formula:
 * {@code 100 - 30 * HIGH_CONCERN - 15 * MEDIUM_CONCERN}, clamped at {@code 0}.
 * Returns {@code null} when no rule could be evaluated (all {@code UNKNOWN}).
 */
public final class ScoreCalculator {

    private static final int BASE_SCORE = 100;
    private static final int HIGH_PENALTY = 30;
    private static final int MEDIUM_PENALTY = 15;

    private ScoreCalculator() {
    }

    public static Integer computeScore(List<Finding> findings) {
        if (findings == null || findings.isEmpty()) {
            return null;
        }

        boolean anyEvaluated = false;
        int penalty = 0;

        for (Finding finding : findings) {
            if (finding.status() == FindingStatus.PASS || finding.status() == FindingStatus.CONCERN) {
                anyEvaluated = true;
            }
            if (finding.status() == FindingStatus.CONCERN) {
                if (finding.severity() == Severity.HIGH) {
                    penalty += HIGH_PENALTY;
                } else if (finding.severity() == Severity.MEDIUM) {
                    penalty += MEDIUM_PENALTY;
                }
            }
        }

        if (!anyEvaluated) {
            return null;
        }
        return Math.max(0, BASE_SCORE - penalty);
    }

    public static Summary summarize(List<Finding> findings) {
        int pass = 0;
        int concern = 0;
        int unknown = 0;

        if (findings != null) {
            for (Finding finding : findings) {
                switch (finding.status()) {
                    case PASS -> pass++;
                    case CONCERN -> concern++;
                    case UNKNOWN -> unknown++;
                }
            }
        }

        return new Summary(pass, concern, unknown);
    }
}
