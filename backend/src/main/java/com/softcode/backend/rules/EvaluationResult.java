package com.softcode.backend.rules;

import java.util.List;

/**
 * Result of evaluating a set of rules against a project or design.
 * {@code score} is {@code null} when no rule could be evaluated (all {@code UNKNOWN}).
 */
public record EvaluationResult(
        Integer score,
        Summary summary,
        List<Finding> findings
) {
    public record Summary(int pass, int concern, int unknown) {
    }
}
