package com.softcode.backend.analysis;

import com.networknt.schema.Error;
import com.networknt.schema.InputFormat;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import com.softcode.backend.analysis.ArchitectureDocument.Component;
import com.softcode.backend.analysis.ArchitectureDocument.ComponentType;
import com.softcode.backend.analysis.ArchitectureDocument.Relationship;
import com.softcode.backend.analysis.ArchitectureDocument.RelationshipType;
import com.softcode.backend.rules.ArchitectureModel;
import com.softcode.backend.rules.CodeRuleEvaluator;
import com.softcode.backend.rules.EvaluationResult;
import com.softcode.backend.rules.Finding;
import com.softcode.backend.rules.Finding.FindingStatus;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StaticCodeAnalyzerTest {

    private static final Path TASKFLOW_ROOT = Path.of("..", "samples", "taskflow");
    private static final Path EXPECTED_JSON = Path.of("..", "analyzer", "samples", "taskflow-expected-architecture.json");
    private static final Path ARCHITECTURE_SCHEMA = Path.of("..", "schemas", "architecture-v0.schema.json");
    private static final String FIXED_TIMESTAMP = "2026-12-25T00:00:00Z";

    private final StaticCodeAnalyzer analyzer = new StaticCodeAnalyzer();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void extractsAllTaskFlowClassesAndAnnotations() throws IOException {
        ArchitectureDocument doc = analyzer.analyzeProject("taskflow", TASKFLOW_ROOT, FIXED_TIMESTAMP);

        assertEquals("0.1", doc.schemaVersion());
        assertEquals("taskflow", doc.project().name());
        assertEquals("Java", doc.project().language());
        assertTrue(doc.metadata().parseErrors().isEmpty());
        assertEquals(5, doc.components().size());

        Map<String, Component> byName = indexByName(doc);

        assertEquals(ComponentType.CONFIGURATION, byName.get("TaskFlowApplication").type());
        assertEquals(List.of("@SpringBootApplication"), byName.get("TaskFlowApplication").annotations());

        assertEquals(ComponentType.CONTROLLER, byName.get("TaskController").type());
        assertEquals(List.of("@RestController", "@RequestMapping"), byName.get("TaskController").annotations());
        assertEquals(List.of("getTasks", "createTask", "deleteTask"), byName.get("TaskController").methods());

        assertEquals(ComponentType.SERVICE, byName.get("TaskService").type());
        assertEquals(List.of("@Service"), byName.get("TaskService").annotations());

        assertEquals(ComponentType.REPOSITORY, byName.get("TaskRepository").type());
        assertEquals(List.of("@Repository"), byName.get("TaskRepository").annotations());

        assertEquals(ComponentType.ENTITY, byName.get("Task").type());
        assertEquals(List.of("@Entity"), byName.get("Task").annotations());
    }

    @Test
    void extractsFieldsAndRelationshipsWithFileAndLineEvidence() throws IOException {
        ArchitectureDocument doc = analyzer.analyzeProject("taskflow", TASKFLOW_ROOT, FIXED_TIMESTAMP);
        Map<String, Component> byName = indexByName(doc);
        Map<String, Component> byId = doc.components().stream()
                .collect(Collectors.toMap(Component::id, Function.identity()));

        // Fields check
        assertEquals(1, byName.get("TaskController").fields().size());
        assertEquals("taskRepository", byName.get("TaskController").fields().getFirst().name());
        assertEquals("TaskRepository", byName.get("TaskController").fields().getFirst().type());
        assertEquals(23, byName.get("TaskController").fields().getFirst().line());

        assertEquals(1, byName.get("TaskService").fields().size());
        assertEquals("taskRepository", byName.get("TaskService").fields().getFirst().name());
        assertEquals(12, byName.get("TaskService").fields().getFirst().line());

        assertEquals(3, byName.get("Task").fields().size());

        // Relationships & evidence check
        assertEquals(3, doc.relationships().size());
        for (Relationship rel : doc.relationships()) {
            assertNotNull(rel.evidence());
            assertNotNull(rel.evidence().file());
            assertNotNull(rel.evidence().startLine());
            assertNotNull(rel.evidence().endLine());
            assertNotNull(rel.evidence().detail());
        }

        Relationship controllerToRepo = doc.relationships().stream()
                .filter(r -> byId.get(r.from()).name().equals("TaskController")
                        && byId.get(r.to()).name().equals("TaskRepository"))
                .findFirst()
                .orElseThrow();
        assertEquals(RelationshipType.DEPENDS_ON, controllerToRepo.type());
        assertEquals("src/main/java/com/taskflow/controller/TaskController.java", controllerToRepo.evidence().file());
        assertEquals(23, controllerToRepo.evidence().startLine());

        Relationship serviceToRepo = doc.relationships().stream()
                .filter(r -> byId.get(r.from()).name().equals("TaskService")
                        && byId.get(r.to()).name().equals("TaskRepository"))
                .findFirst()
                .orElseThrow();
        assertEquals(RelationshipType.DEPENDS_ON, serviceToRepo.type());
        assertEquals("src/main/java/com/taskflow/service/TaskService.java", serviceToRepo.evidence().file());
        assertEquals(12, serviceToRepo.evidence().startLine());

        Relationship repoToEntity = doc.relationships().stream()
                .filter(r -> byId.get(r.from()).name().equals("TaskRepository")
                        && byId.get(r.to()).name().equals("Task"))
                .findFirst()
                .orElseThrow();
        assertEquals(RelationshipType.ACCESSES, repoToEntity.type());
        assertEquals("src/main/java/com/taskflow/repository/TaskRepository.java", repoToEntity.evidence().file());
        assertEquals(8, repoToEntity.evidence().startLine());
    }

    @Test
    void generatedJsonMatchesSampleExpectedOutputExactly() throws IOException {
        ArchitectureDocument doc = analyzer.analyzeProject("taskflow", TASKFLOW_ROOT, FIXED_TIMESTAMP);
        JsonNode actual = objectMapper.readTree(analyzer.toJson(doc));
        JsonNode expected = objectMapper.readTree(EXPECTED_JSON.toFile());

        assertEquals(expected, actual);
    }

    @Test
    void extractsConstructorExtendsAndImplementsDependencies() {
        JavaSourceExtractor extractor = new JavaSourceExtractor();
        ArchitectureJsonBuilder builder = new ArchitectureJsonBuilder();

        String serviceInterface = """
                package com.demo.service;
                public interface OrderService {}
                """;
        String serviceImpl = """
                package com.demo.service;
                import org.springframework.stereotype.Service;
                import com.demo.repository.OrderRepository;
                @Service
                public class OrderServiceImpl implements OrderService {
                    public OrderServiceImpl(OrderRepository repo) {}
                }
                """;
        String repo = """
                package com.demo.repository;
                import org.springframework.stereotype.Repository;
                @Repository
                public class OrderRepository {}
                """;

        var r1 = extractor.extractSource(serviceInterface, "src/main/java/com/demo/service/OrderService.java");
        var r2 = extractor.extractSource(serviceImpl, "src/main/java/com/demo/service/OrderServiceImpl.java");
        var r3 = extractor.extractSource(repo, "src/main/java/com/demo/repository/OrderRepository.java");

        List<ExtractedType> all = List.of(
                r1.types().getFirst(),
                r2.types().getFirst(),
                r3.types().getFirst()
        );

        ArchitectureDocument doc = builder.build("demo", all, List.of(), FIXED_TIMESTAMP);
        Map<String, Component> byId = doc.components().stream()
                .collect(Collectors.toMap(Component::id, Function.identity()));

        boolean hasImplements = doc.relationships().stream().anyMatch(r ->
                byId.get(r.from()).name().equals("OrderServiceImpl")
                        && byId.get(r.to()).name().equals("OrderService")
                        && r.type() == RelationshipType.IMPLEMENTS);
        boolean hasCtorDepends = doc.relationships().stream().anyMatch(r ->
                byId.get(r.from()).name().equals("OrderServiceImpl")
                        && byId.get(r.to()).name().equals("OrderRepository")
                        && r.type() == RelationshipType.DEPENDS_ON
                        && r.evidence().detail().contains("Constructor parameter"));

        assertTrue(hasImplements, "Expected IMPLEMENTS relationship");
        assertTrue(hasCtorDepends, "Expected constructor DEPENDS_ON relationship");
    }

    @Test
    void doesNotCreateRelationshipsForAmbiguousClassNames() {
        JavaSourceExtractor extractor = new JavaSourceExtractor();
        ArchitectureJsonBuilder builder = new ArchitectureJsonBuilder();

        String userService = """
                package com.example.user;
                import org.springframework.stereotype.Service;
                @Service
                public class UserService {}
                """;
        String adminUserService = """
                package com.example.admin;
                import org.springframework.stereotype.Service;
                @Service
                public class UserService {}
                """;
        String userController = """
                package com.example.controller;
                import org.springframework.web.bind.annotation.RestController;
                @RestController
                public class UserController {
                    private final UserService userService;
                    public UserController(UserService userService) {
                        this.userService = userService;
                    }
                }
                """;

        var r1 = extractor.extractSource(userService, "src/main/java/com/example/user/UserService.java");
        var r2 = extractor.extractSource(adminUserService, "src/main/java/com/example/admin/UserService.java");
        var r3 = extractor.extractSource(userController, "src/main/java/com/example/controller/UserController.java");

        List<ExtractedType> all = List.of(
                r1.types().getFirst(),
                r2.types().getFirst(),
                r3.types().getFirst()
        );

        ArchitectureDocument doc = builder.build("ambiguous-demo", all, List.of(), FIXED_TIMESTAMP);
        assertEquals(3, doc.components().size());

        Map<String, Component> byId = doc.components().stream()
                .collect(Collectors.toMap(Component::id, Function.identity()));

        boolean hasRelationshipFromController = doc.relationships().stream()
                .anyMatch(r -> byId.get(r.from()).name().equals("UserController"));

        assertTrue(!hasRelationshipFromController,
                "Expected no relationships originating from UserController for ambiguous UserService");
    }

    @Test
    void reportsParseErrorsForInvalidJavaSource() {
        JavaSourceExtractor extractor = new JavaSourceExtractor();
        String relativePath = "src/main/java/com/example/BrokenController.java";
        String invalidSource = """
                package com.example;
                public class BrokenController {
                    public void brokenMethod(
                """;

        var result = extractor.extractSource(invalidSource, relativePath);

        assertTrue(!result.parseErrors().isEmpty(), "Expected at least one parse error");
        assertTrue(result.parseErrors().stream()
                        .allMatch(err -> relativePath.equals(err.file())),
                "Expected parse errors to reference the supplied file path");
        assertTrue(result.types().isEmpty(),
                "Expected no extracted types when parsing fails completely");
    }

    @Test
    void extractsNestedClassesFromJavaSource() {
        JavaSourceExtractor extractor = new JavaSourceExtractor();
        ArchitectureJsonBuilder builder = new ArchitectureJsonBuilder();
        String relativePath = "src/main/java/com/example/service/OrderService.java";
        String source = """
                package com.example.service;
                import org.springframework.stereotype.Service;

                @Service
                public class OrderService {
                    public static class OrderValidator {
                        public boolean isValid() {
                            return true;
                        }
                    }
                }
                """;

        var result = extractor.extractSource(source, relativePath);

        assertTrue(result.parseErrors().isEmpty(), "Expected no parse errors");
        assertEquals(2, result.types().size());

        List<String> extractedNames = result.types().stream()
                .map(ExtractedType::name)
                .toList();
        assertTrue(extractedNames.contains("OrderService"), "Expected outer class OrderService");
        assertTrue(extractedNames.contains("OrderValidator"), "Expected nested class OrderValidator");

        ArchitectureDocument doc = builder.build("nested-demo", result.types(), result.parseErrors(), FIXED_TIMESTAMP);
        Map<String, Component> byName = indexByName(doc);

        assertEquals(2, doc.components().size());
        assertNotNull(byName.get("OrderService"));
        assertNotNull(byName.get("OrderValidator"));
    }

    @Test
    void extractsDependenciesFromGenericFieldTypes() {
        JavaSourceExtractor extractor = new JavaSourceExtractor();
        ArchitectureJsonBuilder builder = new ArchitectureJsonBuilder();

        String userService = """
                package com.example.service;
                import org.springframework.stereotype.Service;

                @Service
                public class UserService {}
                """;
        String controllerPath = "src/main/java/com/example/controller/UserController.java";
        String userController = """
                package com.example.controller;
                import com.example.service.UserService;
                import org.springframework.web.bind.annotation.RestController;
                import java.util.List;

                @RestController
                public class UserController {
                    private List<UserService> services;
                }
                """;

        var r1 = extractor.extractSource(userService, "src/main/java/com/example/service/UserService.java");
        var r2 = extractor.extractSource(userController, controllerPath);

        assertTrue(r1.parseErrors().isEmpty(), "Expected no parse errors for UserService");
        assertTrue(r2.parseErrors().isEmpty(), "Expected no parse errors for UserController");

        List<ExtractedType> all = List.of(
                r1.types().getFirst(),
                r2.types().getFirst()
        );

        ArchitectureDocument doc = builder.build("generic-demo", all, List.of(), FIXED_TIMESTAMP);
        Map<String, Component> byName = indexByName(doc);
        Map<String, Component> byId = doc.components().stream()
                .collect(Collectors.toMap(Component::id, Function.identity()));

        assertEquals(2, doc.components().size());
        assertNotNull(byName.get("UserService"));
        assertNotNull(byName.get("UserController"));

        Relationship dependency = doc.relationships().stream()
                .filter(r -> byId.get(r.from()).name().equals("UserController")
                        && byId.get(r.to()).name().equals("UserService")
                        && r.type() == RelationshipType.DEPENDS_ON)
                .findFirst()
                .orElseThrow();

        assertEquals(controllerPath, dependency.evidence().file());
        assertEquals(8, dependency.evidence().startLine());
        assertEquals(8, dependency.evidence().endLine());
    }

    @Test
    void generatedJsonValidatesAgainstArchitectureV0Schema() throws IOException {
        ArchitectureDocument doc = analyzer.analyzeProject("taskflow", TASKFLOW_ROOT, FIXED_TIMESTAMP);
        String json = analyzer.toJson(doc);

        List<Error> errors = validateAgainstArchitectureSchema(json);

        assertTrue(errors.isEmpty(), "Schema validation errors: " + errors);
    }

    @Test
    void analyzesActualBackendSpringBootProject() throws IOException {
        Path backendMainJava = Path.of("src", "main", "java");
        ArchitectureDocument doc = analyzer.analyzeProject("softcode-backend", backendMainJava, FIXED_TIMESTAMP);

        assertEquals("0.1", doc.schemaVersion());
        assertEquals("softcode-backend", doc.project().name());
        assertEquals("Java", doc.project().language());
        assertTrue(doc.metadata().parseErrors().isEmpty(),
                "Expected no parse errors, got: " + doc.metadata().parseErrors());
        assertTrue(!doc.components().isEmpty(), "Expected at least one extracted component");

        Component backendApp = doc.components().stream()
                .filter(c -> c.name().equals("BackendApplication"))
                .findFirst()
                .orElseThrow();
        assertEquals(ComponentType.CONFIGURATION, backendApp.type());

        Component healthController = doc.components().stream()
                .filter(c -> c.name().equals("HealthController"))
                .findFirst()
                .orElseThrow();
        assertEquals(ComponentType.CONTROLLER, healthController.type());

        String json = analyzer.toJson(doc);
        assertNotNull(json);
        assertTrue(!json.isBlank(), "Expected non-blank serialized JSON");

        List<Error> errors = validateAgainstArchitectureSchema(json);
        assertTrue(errors.isEmpty(), "Schema validation errors: " + errors);
    }

    @Test
    void generatedArchitectureIntegratesWithCodeRuleEvaluator() throws IOException {
        ArchitectureDocument doc = analyzer.analyzeProject("taskflow", TASKFLOW_ROOT, FIXED_TIMESTAMP);
        String json = analyzer.toJson(doc);

        ArchitectureModel model = objectMapper.readValue(json, ArchitectureModel.class);
        CodeRuleEvaluator evaluator = new CodeRuleEvaluator();
        EvaluationResult result = evaluator.evaluateAll(model);

        Map<String, Finding> byRule = result.findings().stream()
                .collect(Collectors.toMap(Finding::ruleId, Function.identity()));

        assertEquals(FindingStatus.PASS, byRule.get("ARCH-01").status());
        assertEquals(FindingStatus.CONCERN, byRule.get("ARCH-02").status());
        assertEquals(1, byRule.get("ARCH-02").evidence().size());
        assertEquals("src/main/java/com/taskflow/controller/TaskController.java",
                byRule.get("ARCH-02").evidence().getFirst().file());
        assertEquals(23, byRule.get("ARCH-02").evidence().getFirst().startLine());
        assertEquals(70, result.score());
    }

    private static List<Error> validateAgainstArchitectureSchema(String json) throws IOException {
        String schemaJson = Files.readString(ARCHITECTURE_SCHEMA);
        SchemaRegistry registry = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12);
        Schema schema = registry.getSchema(schemaJson, InputFormat.JSON);
        return schema.validate(json, InputFormat.JSON, executionContext ->
                executionContext.executionConfig(executionConfig ->
                        executionConfig.formatAssertionsEnabled(true)
                )
        );
    }

    private static Map<String, Component> indexByName(ArchitectureDocument doc) {
        return doc.components().stream()
                .collect(Collectors.toMap(Component::name, Function.identity()));
    }
}
