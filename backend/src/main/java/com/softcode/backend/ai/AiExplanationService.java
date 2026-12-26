package com.softcode.backend.ai;

import com.softcode.backend.rules.Finding;

/**
 * Contract for generating a grounded explanation for a single deterministic finding.
 */
public interface AiExplanationService {

    ExplanationResponse explain(Finding finding);
}
