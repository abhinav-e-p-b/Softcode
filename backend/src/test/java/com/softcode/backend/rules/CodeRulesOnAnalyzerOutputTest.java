package com.softcode.backend.rules;

import com.softcode.backend.analysis.ArchitectureDocument;
import com.softcode.backend.analysis.StaticAnalysisService;
import com.softcode.backend.rules.Finding.FindingStatus;
import com.softcode.backend.rules.Finding.Severity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Day 7 integration tests: run {@link CodeRuleEvaluator} directly on JSON produced by
 * {@link StaticAnalysisService} (JavaParser output) to verify schema compatibility and
 * accurate detection of planted architectural faults.
 */
class CodeRulesOnAnalyzerOutputTest {

    private final StaticAnalysisService analysisService = new StaticAnalysisService();
    private final CodeRuleEvaluator evaluator = new CodeRuleEvaluator();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void detectsPlantedArch02FaultInTaskFlowSample() throws IOException {
        Path taskFlowRoot = Path.of("..", "samples", "taskflow");
        assertTrue(Files.isDirectory(taskFlowRoot), "samples/taskflow directory should exist");

        ArchitectureDocument document = analysisService.analyzeProject("taskflow", taskFlowRoot);
        String json = analysisService.toJson(document);
        ArchitectureModel model = objectMapper.readValue(json, ArchitectureModel.class);

        EvaluationResult result = evaluator.evaluateAll(model);

        assertEquals(70, result.score());
        assertEquals(1, result.summary().pass());
        assertEquals(1, result.summary().concern());
        assertEquals(0, result.summary().unknown());

        Finding arch01 = findByRule(result, "ARCH-01");
        assertEquals(FindingStatus.PASS, arch01.status());

        Finding arch02 = findByRule(result, "ARCH-02");
        assertEquals(FindingStatus.CONCERN, arch02.status());
        assertEquals(Severity.HIGH, arch02.severity());
        assertFalse(arch02.evidence().isEmpty(), "ARCH-02 finding must include file/line evidence");
        assertTrue(
                arch02.evidence().stream().anyMatch(e -> e.file() != null && e.file().endsWith("TaskController.java")),
                "Expected evidence referencing TaskController.java, got: " + arch02.evidence()
        );
    }

    @Test
    void scoresCleanLayeredProjectAt100(@TempDir Path tempDir) throws IOException {
        writeJava(tempDir, "com/demo/controller/OrderController.java", """
                package com.demo.controller;
                import com.demo.service.OrderService;
                import org.springframework.web.bind.annotation.RestController;
                @RestController
                public class OrderController {
                    private final OrderService orderService;
                    public OrderController(OrderService orderService) {
                        this.orderService = orderService;
                    }
                }
                """);
        writeJava(tempDir, "com/demo/service/OrderService.java", """
                package com.demo.service;
                import com.demo.repository.OrderRepository;
                import org.springframework.stereotype.Service;
                @Service
                public class OrderService {
                    private final OrderRepository orderRepository;
                    public OrderService(OrderRepository orderRepository) {
                        this.orderRepository = orderRepository;
                    }
                }
                """);
        writeJava(tempDir, "com/demo/repository/OrderRepository.java", """
                package com.demo.repository;
                import org.springframework.stereotype.Repository;
                @Repository
                public interface OrderRepository {}
                """);

        EvaluationResult result = analyzeAndEvaluate("clean-demo", tempDir);

        assertEquals(100, result.score());
        assertEquals(2, result.summary().pass());
        assertEquals(0, result.summary().concern());
        assertEquals(0, result.summary().unknown());
    }

    @Test
    void detectsUpwardDependencyInArch01(@TempDir Path tempDir) throws IOException {
        writeJava(tempDir, "com/demo/controller/UserController.java", """
                package com.demo.controller;
                import org.springframework.web.bind.annotation.RestController;
                @RestController
                public class UserController {}
                """);
        writeJava(tempDir, "com/demo/service/UserService.java", """
                package com.demo.service;
                import com.demo.controller.UserController;
                import org.springframework.stereotype.Service;
                @Service
                public class UserService {
                    private UserController userController;
                }
                """);

        EvaluationResult result = analyzeAndEvaluate("upward-demo", tempDir);

        assertEquals(70, result.score());
        Finding arch01 = findByRule(result, "ARCH-01");
        assertEquals(FindingStatus.CONCERN, arch01.status());
        assertFalse(arch01.evidence().isEmpty());
        assertTrue(arch01.evidence().getFirst().file().endsWith("UserService.java"));
        assertEquals(FindingStatus.PASS, findByRule(result, "ARCH-02").status());
    }

    @Test
    void handlesUnparseableJavaFileGracefully(@TempDir Path tempDir) throws IOException {
        writeJava(tempDir, "com/demo/controller/BrokenController.java", """
                package com.demo.controller;
                public class BrokenController { this is invalid syntax
                """);
        writeJava(tempDir, "com/demo/service/HealthyService.java", """
                package com.demo.service;
                import org.springframework.stereotype.Service;
                @Service
                public class HealthyService {}
                """);

        ArchitectureDocument document = analysisService.analyzeProject("broken-demo", tempDir);
        assertFalse(document.metadata().parseErrors().isEmpty(), "Expected parse error to be recorded");

        ArchitectureModel model = objectMapper.readValue(analysisService.toJson(document), ArchitectureModel.class);
        EvaluationResult result = evaluator.evaluateAll(model);

        assertEquals(FindingStatus.PASS, findByRule(result, "ARCH-01").status());
        assertEquals(FindingStatus.UNKNOWN, findByRule(result, "ARCH-02").status());
        assertEquals(100, result.score());
    }

    private EvaluationResult analyzeAndEvaluate(String projectName, Path root) throws IOException {
        ArchitectureDocument document = analysisService.analyzeProject(projectName, root);
        ArchitectureModel model = objectMapper.readValue(analysisService.toJson(document), ArchitectureModel.class);
        return evaluator.evaluateAll(model);
    }

    private static Finding findByRule(EvaluationResult result, String ruleId) {
        return result.findings().stream()
                .filter(f -> ruleId.equals(f.ruleId()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing finding for rule " + ruleId));
    }

    private static void writeJava(Path root, String relativePath, String content) throws IOException {
        Path file = root.resolve("src/main/java").resolve(relativePath);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }
}
