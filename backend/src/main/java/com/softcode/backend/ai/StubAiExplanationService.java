package com.softcode.backend.ai;

import com.softcode.backend.ai.ExplanationResponse.Source;
import com.softcode.backend.rules.Finding;
import org.springframework.stereotype.Service;

/**
 * Deterministic placeholder implementation returning fixed explanations with {@code source = STUB}.
 * Keeps the explanation endpoint reliable even when no external LLM API key is configured.
 */
@Service
public class StubAiExplanationService implements AiExplanationService {

    @Override
    public ExplanationResponse explain(Finding finding) {
        return switch (finding.ruleId()) {
            case "ARCH-01" -> new ExplanationResponse(
                    finding.id(),
                    "Lower layers such as services and repositories should stay independent of HTTP/API handling so business logic can be reused and tested cleanly.",
                    "Remove the dependency from the service or repository to the controller and pass only the required data or DTOs inward.",
                    Source.STUB
            );
            case "ARCH-02" -> new ExplanationResponse(
                    finding.id(),
                    "Business rules live in the service layer and must not be skipped. A controller holding a direct repository dependency couples HTTP handling directly to data access.",
                    "Inject a service class into the controller and move the repository call inside that service.",
                    Source.STUB
            );
            case "SCALE-01" -> new ExplanationResponse(
                    finding.id(),
                    "A load balancer pointing to fewer than two app instances adds routing overhead without delivering redundancy or horizontal scaling.",
                    "Connect the load balancer to at least two separate app instances to eliminate the single point of failure.",
                    Source.STUB
            );
            case "SCALE-02" -> new ExplanationResponse(
                    finding.id(),
                    "When multiple app instances share one database without a cache, repeated reads all hit the database and can turn it into a bottleneck.",
                    "Add a cache node and connect your app instances to it to reduce repeated load on the shared database.",
                    Source.STUB
            );
            default -> new ExplanationResponse(
                    finding.id(),
                    "This finding was produced by a deterministic rule check. Review the attached evidence to understand where the issue occurred.",
                    "Address the reported violation and re-run analysis to confirm the finding moves to PASS.",
                    Source.STUB
            );
        };
    }
}
