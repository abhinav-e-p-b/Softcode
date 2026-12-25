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

class CodeRuleEvaluatorTest {

    private static final Path EXAMPLES_ROOT = Path.of("..", "knowledge-base", "examples");

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final CodeRuleEvaluator evaluator = new CodeRuleEvaluator();

    @Test
    void arch01PassesOnPassFixture() {
        JsonNode fixture = loadFixture("ARCH-01", "pass");
        ArchitectureModel model = readModel(fixture);

        Finding finding = evaluator.evaluateArch01(model);

        assertEquals("ARCH-01", finding.ruleId());
        assertEquals(FindingStatus.PASS, finding.status());
        assertEquals(Severity.HIGH, finding.severity());
        assertTrue(finding.evidence().isEmpty());
        assertEquals(100, ScoreCalculator.computeScore(List.of(finding)));
    }

    @Test
    void arch01ReportsConcernOnFailFixture() {
        JsonNode fixture = loadFixture("ARCH-01", "fail");
        ArchitectureModel model = readModel(fixture);

        Finding finding = evaluator.evaluateArch01(model);

        assertEquals("ARCH-01", finding.ruleId());
        assertEquals(FindingStatus.CONCERN, finding.status());
        assertEquals(Severity.HIGH, finding.severity());
        assertEquals(1, finding.evidence().size());
        assertEquals("src/main/java/com/taskflow/service/TaskService.java", finding.evidence().getFirst().file());
        assertEquals(11, finding.evidence().getFirst().startLine());
        assertEquals(70, ScoreCalculator.computeScore(List.of(finding)));
    }

    @Test
    void arch01ReturnsUnknownWhenNoLowerLayersExist() {
        JsonNode fixture = loadFixture("ARCH-01", "unknown");
        ArchitectureModel model = readModel(fixture);

        Finding finding = evaluator.evaluateArch01(model);

        assertEquals("ARCH-01", finding.ruleId());
        assertEquals(FindingStatus.UNKNOWN, finding.status());
        assertNull(ScoreCalculator.computeScore(List.of(finding)));
    }

    @Test
    void arch02PassesOnPassFixture() {
        JsonNode fixture = loadFixture("ARCH-02", "pass");
        ArchitectureModel model = readModel(fixture);

        Finding finding = evaluator.evaluateArch02(model);

        assertEquals("ARCH-02", finding.ruleId());
        assertEquals(FindingStatus.PASS, finding.status());
        assertEquals(Severity.HIGH, finding.severity());
        assertTrue(finding.evidence().isEmpty());
        assertEquals(100, ScoreCalculator.computeScore(List.of(finding)));
    }

    @Test
    void arch02ReportsConcernOnFailFixture() {
        JsonNode fixture = loadFixture("ARCH-02", "fail");
        ArchitectureModel model = readModel(fixture);

        Finding finding = evaluator.evaluateArch02(model);

        assertEquals("ARCH-02", finding.ruleId());
        assertEquals(FindingStatus.CONCERN, finding.status());
        assertEquals(Severity.HIGH, finding.severity());
        assertEquals(1, finding.evidence().size());
        assertEquals("src/main/java/com/taskflow/controller/TaskController.java", finding.evidence().getFirst().file());
        assertEquals(14, finding.evidence().getFirst().startLine());
        assertEquals(70, ScoreCalculator.computeScore(List.of(finding)));
    }

    @Test
    void arch02ReturnsUnknownWhenNoControllersExist() {
        JsonNode fixture = loadFixture("ARCH-02", "unknown");
        ArchitectureModel model = readModel(fixture);

        Finding finding = evaluator.evaluateArch02(model);

        assertEquals("ARCH-02", finding.ruleId());
        assertEquals(FindingStatus.UNKNOWN, finding.status());
        assertNull(ScoreCalculator.computeScore(List.of(finding)));
    }

    @Test
    void evaluateAllComputesSummaryAndScoreTogether() {
        JsonNode fixture = loadFixture("ARCH-02", "fail");
        ArchitectureModel model = readModel(fixture);

        EvaluationResult result = evaluator.evaluateAll(model);

        assertEquals(70, result.score());
        assertEquals(2, result.findings().size());
        assertEquals(1, result.summary().pass());
        assertEquals(1, result.summary().concern());
        assertEquals(0, result.summary().unknown());
    }

    private JsonNode loadFixture(String ruleId, String name) {
        Path path = EXAMPLES_ROOT.resolve(ruleId).resolve(name + ".json");
        return objectMapper.readTree(path.toFile());
    }

    private ArchitectureModel readModel(JsonNode fixture) {
        return objectMapper.treeToValue(fixture.get("input"), ArchitectureModel.class);
    }
}
