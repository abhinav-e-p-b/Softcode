package com.softcode.backend.ai;

import com.softcode.backend.ai.ExplanationResponse.Source;
import com.softcode.backend.rules.Finding;
import com.softcode.backend.rules.Finding.Certainty;
import com.softcode.backend.rules.Finding.FindingStatus;
import com.softcode.backend.rules.Finding.Severity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class StubAiExplanationServiceTest {

    private final AiExplanationService service = new StubAiExplanationService();

    @ParameterizedTest
    @ValueSource(strings = {"ARCH-01", "ARCH-02", "SCALE-01", "SCALE-02", "CUSTOM-99"})
    void returnsStubExplanationPreservingFindingId(String ruleId) {
        UUID findingId = UUID.randomUUID();
        Finding finding = new Finding(
                findingId,
                ruleId,
                "Test rule",
                FindingStatus.CONCERN,
                Severity.HIGH,
                Certainty.OBSERVED,
                "Test message",
                List.of()
        );

        ExplanationResponse response = service.explain(finding);

        assertEquals(findingId, response.findingId());
        assertEquals(Source.STUB, response.source());
        assertFalse(response.explanation().isBlank());
        assertFalse(response.recommendation().isBlank());
    }

    @Test
    void arch02StubMentionsServiceLayer() {
        Finding finding = new Finding(
                UUID.fromString("ffffffff-0000-4000-8000-000000000002"),
                "ARCH-02",
                "No direct controller-to-repository dependency",
                FindingStatus.CONCERN,
                Severity.HIGH,
                Certainty.OBSERVED,
                "TaskController uses TaskRepository without going through a service.",
                List.of()
        );

        ExplanationResponse response = service.explain(finding);

        assertEquals(Source.STUB, response.source());
        assertEquals(finding.id(), response.findingId());
        assertFalse(response.explanation().isBlank());
        assertFalse(response.recommendation().isBlank());
    }
}
