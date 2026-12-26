package com.softcode.backend.ai;

import java.util.UUID;

/**
 * API response shape matching {@code openapi.yaml} {@code #/components/schemas/Explanation}.
 */
public record ExplanationResponse(
        UUID findingId,
        String explanation,
        String recommendation,
        Source source
) {
    public enum Source {
        AI,
        STUB
    }
}
