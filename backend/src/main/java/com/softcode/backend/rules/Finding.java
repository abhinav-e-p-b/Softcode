package com.softcode.backend.rules;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;
import java.util.UUID;

/**
 * Java representation of {@code schemas/finding.schema.json}.
 */
public record Finding(
        UUID id,
        String ruleId,
        String title,
        FindingStatus status,
        Severity severity,
        Certainty certainty,
        String message,
        List<FindingEvidence> evidence
) {
    public enum FindingStatus {
        PASS,
        CONCERN,
        UNKNOWN
    }

    public enum Severity {
        INFO,
        LOW,
        MEDIUM,
        HIGH
    }

    public enum Certainty {
        OBSERVED,
        INFERRED,
        POTENTIAL
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record FindingEvidence(
            String file,
            Integer startLine,
            Integer endLine,
            String detail,
            List<String> nodeIds
    ) {
        public static FindingEvidence code(String file, Integer startLine, Integer endLine, String detail) {
            return new FindingEvidence(file, startLine, endLine, detail, null);
        }

        public static FindingEvidence design(List<String> nodeIds, String detail) {
            return new FindingEvidence(null, null, null, detail, nodeIds);
        }
    }
}
