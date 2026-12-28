package com.softcode.backend.analysis;

import com.networknt.schema.Error;
import com.networknt.schema.InputFormat;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import com.softcode.backend.rules.ArchitectureModel;
import com.softcode.backend.rules.CodeRuleEvaluator;
import com.softcode.backend.rules.EvaluationResult;
import com.softcode.backend.rules.Finding;
import com.softcode.backend.rules.Finding.FindingStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StaticAnalysisServiceTest {

    private static final Path TASKFLOW_ROOT = Path.of("..", "samples", "taskflow");
    private static final Path TASKFLOW_CORRECTED_ROOT = Path.of("..", "samples", "taskflow-corrected");
    private static final Path ARCHITECTURE_SCHEMA = Path.of("..", "schemas", "architecture-v0.schema.json");
    private static final String FIXED_TIMESTAMP = "2026-12-28T00:00:00Z";

    private final StaticAnalysisService service = new StaticAnalysisService();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void analyzesTaskFlowProjectAndValidatesAgainstSchema() throws IOException {
        ArchitectureDocument doc = service.analyzeProject("taskflow", TASKFLOW_ROOT, FIXED_TIMESTAMP);
        String json = service.toJson(doc);

        assertEquals("0.1", doc.schemaVersion());
        assertEquals("taskflow", doc.project().name());
        assertEquals("Java", doc.project().language());
        assertEquals(5, doc.components().size());
        assertTrue(doc.metadata().parseErrors().isEmpty());

        List<Error> errors = validateAgainstSchema(json);
        assertTrue(errors.isEmpty(), "Expected schema-valid JSON, got errors: " + errors);
    }

    @Test
    void analyzeProjectToJsonProducesRuleEngineCompatibleOutput() throws IOException {
        String json = service.analyzeProjectToJson("taskflow", TASKFLOW_ROOT, FIXED_TIMESTAMP);
        ArchitectureModel model = objectMapper.readValue(json, ArchitectureModel.class);

        CodeRuleEvaluator evaluator = new CodeRuleEvaluator();
        EvaluationResult result = evaluator.evaluateAll(model);

        Map<String, Finding> byRule = result.findings().stream()
                .collect(Collectors.toMap(Finding::ruleId, Function.identity()));

        assertEquals(FindingStatus.PASS, byRule.get("ARCH-01").status());
        assertEquals(FindingStatus.CONCERN, byRule.get("ARCH-02").status());
        assertEquals("src/main/java/com/taskflow/controller/TaskController.java",
                byRule.get("ARCH-02").evidence().getFirst().file());
        assertEquals(23, byRule.get("ARCH-02").evidence().getFirst().startLine());
        assertEquals(70, result.score());
    }

    @Test
    void handlesEmptyJavaFileWithoutCrashing(@TempDir Path tempDir) throws IOException {
        Path emptyFile = tempDir.resolve("src/main/java/com/example/Empty.java");
        Files.createDirectories(emptyFile.getParent());
        Files.writeString(emptyFile, "");

        ArchitectureDocument doc = service.analyzeProject("empty-demo", tempDir, FIXED_TIMESTAMP);
        String json = service.toJson(doc);

        assertTrue(doc.components().isEmpty());
        assertTrue(doc.relationships().isEmpty());
        assertTrue(doc.metadata().parseErrors().isEmpty());
        assertTrue(validateAgainstSchema(json).isEmpty());
    }

    @Test
    void continuesProcessingValidFilesWhenAnotherFileIsInvalid(@TempDir Path tempDir) throws IOException {
        Path srcDir = tempDir.resolve("src/main/java/com/example");
        Files.createDirectories(srcDir);

        Files.writeString(srcDir.resolve("ValidService.java"), """
                package com.example;
                import org.springframework.stereotype.Service;

                @Service
                public class ValidService {}
                """);
        Files.writeString(srcDir.resolve("BrokenController.java"), """
                package com.example;
                public class BrokenController {
                    public void broken(
                """);

        ArchitectureDocument doc = service.analyzeProject("mixed-demo", tempDir, FIXED_TIMESTAMP);
        String json = service.toJson(doc);

        assertEquals(1, doc.components().size());
        assertEquals("ValidService", doc.components().getFirst().name());
        assertFalse(doc.metadata().parseErrors().isEmpty(), "Expected parse error for BrokenController.java");
        assertTrue(doc.metadata().parseErrors().stream()
                .allMatch(err -> err.file().endsWith("BrokenController.java")));
        assertTrue(validateAgainstSchema(json).isEmpty(), "Output with parseErrors should still match schema 0.1");
    }

    @Test
    void throwsIllegalArgumentExceptionForMissingDirectory() {
        Path missing = Path.of("does-not-exist-softcode-project");

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> service.analyzeProject("missing-demo", missing)
        );

        assertTrue(ex.getMessage().contains("does not exist"));
    }

    @Test
    void comparesOriginalAndCorrectedTaskFlowSamples() throws IOException {
        CodeRuleEvaluator evaluator = new CodeRuleEvaluator();

        ArchitectureDocument originalDoc = service.analyzeProject("taskflow", TASKFLOW_ROOT, FIXED_TIMESTAMP);
        String originalJson = service.toJson(originalDoc);
        assertTrue(validateAgainstSchema(originalJson).isEmpty(), "Original TaskFlow JSON must match schema 0.1");
        EvaluationResult originalResult = evaluator.evaluateAll(objectMapper.readValue(originalJson, ArchitectureModel.class));

        Map<String, Finding> originalByRule = originalResult.findings().stream()
                .collect(Collectors.toMap(Finding::ruleId, Function.identity()));
        assertEquals(FindingStatus.PASS, originalByRule.get("ARCH-01").status());
        assertEquals(FindingStatus.CONCERN, originalByRule.get("ARCH-02").status());
        assertEquals(70, originalResult.score());

        ArchitectureDocument correctedDoc = service.analyzeProject(
                "taskflow-corrected", TASKFLOW_CORRECTED_ROOT, FIXED_TIMESTAMP);
        String correctedJson = service.toJson(correctedDoc);
        assertTrue(validateAgainstSchema(correctedJson).isEmpty(), "Corrected TaskFlow JSON must match schema 0.1");
        assertTrue(correctedDoc.metadata().parseErrors().isEmpty());
        assertEquals(5, correctedDoc.components().size());

        Map<String, ArchitectureDocument.Component> correctedById = correctedDoc.components().stream()
                .collect(Collectors.toMap(ArchitectureDocument.Component::id, Function.identity()));
        boolean controllerDependsOnService = correctedDoc.relationships().stream().anyMatch(r ->
                correctedById.get(r.from()).name().equals("TaskController")
                        && correctedById.get(r.to()).name().equals("TaskService"));
        boolean controllerDependsOnRepo = correctedDoc.relationships().stream().anyMatch(r ->
                correctedById.get(r.from()).name().equals("TaskController")
                        && correctedById.get(r.to()).name().equals("TaskRepository"));
        assertTrue(controllerDependsOnService, "Expected TaskController -> TaskService in corrected sample");
        assertFalse(controllerDependsOnRepo, "Expected no TaskController -> TaskRepository in corrected sample");

        EvaluationResult correctedResult = evaluator.evaluateAll(objectMapper.readValue(correctedJson, ArchitectureModel.class));
        Map<String, Finding> correctedByRule = correctedResult.findings().stream()
                .collect(Collectors.toMap(Finding::ruleId, Function.identity()));

        assertEquals(FindingStatus.PASS, correctedByRule.get("ARCH-01").status());
        assertEquals(FindingStatus.PASS, correctedByRule.get("ARCH-02").status());
        assertTrue(correctedByRule.get("ARCH-02").evidence().isEmpty());
        assertEquals(100, correctedResult.score());
        assertTrue(correctedResult.score() > originalResult.score());
    }

    @Test
    void schemaValidationRejectsIncorrectJsonStructure() throws IOException {
        String invalidJson = """
                {
                  "schemaVersion": "0.1",
                  "project": {
                    "name": "broken",
                    "language": "Python"
                  },
                  "components": [],
                  "relationships": [],
                  "unexpectedField": true
                }
                """;

        List<Error> errors = validateAgainstSchema(invalidJson);
        assertFalse(errors.isEmpty(), "Expected schema validation to reject invalid JSON structure");
    }

    private static List<Error> validateAgainstSchema(String json) throws IOException {
        String schemaJson = Files.readString(ARCHITECTURE_SCHEMA);
        SchemaRegistry registry = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12);
        Schema schema = registry.getSchema(schemaJson, InputFormat.JSON);
        return schema.validate(json, InputFormat.JSON, executionContext ->
                executionContext.executionConfig(executionConfig ->
                        executionConfig.formatAssertionsEnabled(true)
                )
        );
    }
}
