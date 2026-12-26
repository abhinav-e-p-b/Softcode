package com.softcode.backend.rules;

import com.softcode.backend.rules.Finding.FindingStatus;
import com.softcode.backend.rules.Finding.Severity;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DesignRuleEvaluatorTest {

    private static final Path EXAMPLES_ROOT = Path.of("..", "knowledge-base", "examples");
    private static final Path DESIGN_MOCK = Path.of("..", "docs", "api", "mocks", "design-request.json");

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final DesignRuleEvaluator evaluator = new DesignRuleEvaluator();

    @Test
    void scale01PassesOnPassFixture() {
        DesignModel model = readModel(loadFixture("SCALE-01", "pass"));

        Finding finding = evaluator.evaluateScale01(model);

        assertEquals("SCALE-01", finding.ruleId());
        assertEquals(FindingStatus.PASS, finding.status());
        assertEquals(Severity.HIGH, finding.severity());
        assertEquals(1, finding.evidence().size());
        assertEquals(List.of("lb-1", "app-1", "app-2"), finding.evidence().getFirst().nodeIds());
        assertEquals(100, ScoreCalculator.computeScore(List.of(finding)));
    }

    @Test
    void scale01ReportsConcernOnFailFixture() {
        DesignModel model = readModel(loadFixture("SCALE-01", "fail"));

        Finding finding = evaluator.evaluateScale01(model);

        assertEquals("SCALE-01", finding.ruleId());
        assertEquals(FindingStatus.CONCERN, finding.status());
        assertEquals(Severity.HIGH, finding.severity());
        assertEquals(1, finding.evidence().size());
        assertEquals(List.of("lb-1", "app-1"), finding.evidence().getFirst().nodeIds());
        assertEquals(70, ScoreCalculator.computeScore(List.of(finding)));
    }

    @Test
    void scale01ReturnsUnknownWhenNoLoadBalancerExists() {
        DesignModel model = readModel(loadFixture("SCALE-01", "unknown"));

        Finding finding = evaluator.evaluateScale01(model);

        assertEquals("SCALE-01", finding.ruleId());
        assertEquals(FindingStatus.UNKNOWN, finding.status());
        assertTrue(finding.evidence().isEmpty());
        assertNull(ScoreCalculator.computeScore(List.of(finding)));
    }

    @Test
    void scale02PassesOnPassFixture() {
        DesignModel model = readModel(loadFixture("SCALE-02", "pass"));

        Finding finding = evaluator.evaluateScale02(model);

        assertEquals("SCALE-02", finding.ruleId());
        assertEquals(FindingStatus.PASS, finding.status());
        assertEquals(Severity.MEDIUM, finding.severity());
        assertEquals(1, finding.evidence().size());
        assertEquals(List.of("app-1", "app-2", "db-1", "cache-1"), finding.evidence().getFirst().nodeIds());
        assertEquals(100, ScoreCalculator.computeScore(List.of(finding)));
    }

    @Test
    void scale02ReportsConcernOnFailFixture() {
        DesignModel model = readModel(loadFixture("SCALE-02", "fail"));

        Finding finding = evaluator.evaluateScale02(model);

        assertEquals("SCALE-02", finding.ruleId());
        assertEquals(FindingStatus.CONCERN, finding.status());
        assertEquals(Severity.MEDIUM, finding.severity());
        assertEquals(1, finding.evidence().size());
        assertEquals(List.of("app-1", "app-2", "db-1"), finding.evidence().getFirst().nodeIds());
        assertEquals(85, ScoreCalculator.computeScore(List.of(finding)));
    }

    @Test
    void scale02ReturnsUnknownWhenDatabaseNotShared() {
        DesignModel model = readModel(loadFixture("SCALE-02", "unknown"));

        Finding finding = evaluator.evaluateScale02(model);

        assertEquals("SCALE-02", finding.ruleId());
        assertEquals(FindingStatus.UNKNOWN, finding.status());
        assertTrue(finding.evidence().isEmpty());
        assertNull(ScoreCalculator.computeScore(List.of(finding)));
    }

    @Test
    void evaluateAllMatchesDay2DesignMockScore() {
        JsonNode mockNode = objectMapper.readTree(DESIGN_MOCK.toFile());
        DesignModel model = objectMapper.treeToValue(mockNode, DesignModel.class);

        EvaluationResult result = evaluator.evaluateAll(model);

        assertEquals(85, result.score());
        assertEquals(2, result.findings().size());
        assertEquals(1, result.summary().pass());
        assertEquals(1, result.summary().concern());
        assertEquals(0, result.summary().unknown());
    }

    private JsonNode loadFixture(String ruleId, String name) {
        Path path = EXAMPLES_ROOT.resolve(ruleId).resolve(name + ".json");
        return objectMapper.readTree(path.toFile());
    }

    private DesignModel readModel(JsonNode fixture) {
        return objectMapper.treeToValue(fixture.get("input"), DesignModel.class);
    }
}
