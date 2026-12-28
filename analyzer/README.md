# Analyzer (Static Analysis)

Static-analysis module for SoftCode (owned by Haku).

## Day 1: JavaParser & Architecture JSON V0

- **Parser dependency:** `com.github.javaparser:javaparser-core` (`3.26.3`) is wired into `backend/pom.xml` (Java 21).
- **Schema:** [architecture-v0.schema.json](../schemas/architecture-v0.schema.json) defines the initial `0.1` Architecture JSON structure (`project`, `components`, `relationships`, `metadata`, and `evidence` with `file`, `startLine`, `endLine`, `detail` aligned with `finding.schema.json`).
- **Verification:** `backend/src/test/java/com/softcode/backend/analysis/JavaParserSmokeTest.java` verifies that JavaParser parses Java source files into a `CompilationUnit` without errors.

## Day 2: TaskFlow Sample Project

- Located at `samples/taskflow/`.
- Small Spring Boot project (`TaskFlowApplication`, `Task`, `TaskRepository`, `TaskService`, `TaskController`).
- Contains **one intentional layering fault**: `TaskController` directly injects and calls `TaskRepository`, bypassing `TaskService` (for `ARCH-02` validation).

## Day 3: Extract Classes and Annotations

- Implemented `JavaSourceExtractor` in `backend/src/main/java/com/softcode/backend/analysis/JavaSourceExtractor.java`.
- Parses Java 21 source files with JavaParser and extracts packages, classes/interfaces/records/enums, declaration start lines, annotations (`@RestController`, `@Service`, `@Repository`, `@Entity`, `@SpringBootApplication`, etc.), and method names.
- Classifies components into `CONTROLLER`, `SERVICE`, `REPOSITORY`, `ENTITY`, `DTO`, `CONFIGURATION`, or `OTHER` in `ArchitectureJsonBuilder`.

## Day 4: Extract Fields and Dependencies

- Extracts field declarations (`name`, `type`, `line`), constructor parameter dependencies, `extends`, `implements`, and JPA repository entity type arguments (`Repository<Entity, ID>`).
- Resolves type references across extracted project components into `DEPENDS_ON`, `EXTENDS`, `IMPLEMENTS`, and `ACCESSES` relationships (deduplicated per `(from, to, type)`).

## Day 5: Sample Input and Output JSON

- Sample input manifest: [taskflow-input.json](samples/taskflow-input.json)
- Expected Architecture JSON V0 output: [taskflow-expected-architecture.json](samples/taskflow-expected-architecture.json)

## Day 6: Generate Components and Relationships with File and Line Evidence

- Implemented `ArchitectureDocument`, `ArchitectureJsonBuilder`, and `StaticCodeAnalyzer` under `backend/src/main/java/com/softcode/backend/analysis/`.
- Emits schema-compliant `0.1` Architecture JSON with stable component IDs (`C1`, `C2`, ...) and `evidence` (`file`, `startLine`, `endLine`, `detail`) on every relationship.
- Verified with `StaticCodeAnalyzerTest` including exact comparison against `taskflow-expected-architecture.json` and end-to-end evaluation with `CodeRuleEvaluator` (`ARCH-01 = PASS`, `ARCH-02 = CONCERN` on `TaskController.java:23`, score `70`).

## Day 7: Fix Output to Match Schema; Handle Parse Errors

- Preserved Architecture JSON schema version `0.1` with Draft 2020-12 validation (`com.networknt:json-schema-validator:3.0.9`) and `formatAssertionsEnabled(true)`.
- Verified edge cases in `StaticAnalysisServiceTest`: valid project output, empty Java file handling, mixed valid + invalid Java files continuing without crashing while recording `metadata.parseErrors`, missing directory error (`IllegalArgumentException`), and invalid JSON failing schema validation.

## Day 8: Expose Parser as a Service Method with Tests

- Added Spring `@Service` [StaticAnalysisService.java](../backend/src/main/java/com/softcode/backend/analysis/StaticAnalysisService.java) wrapping `StaticCodeAnalyzer` (`analyzeProject`, `analyzeProjectToJson`, `toJson`).
- Wired `StaticAnalysisService` into `AnalysisService` via constructor injection so `POST /api/challenges/{challengeId}/analyses` invokes the parser service directly before running `CodeRuleEvaluator`.
- Added unit and rule-integration tests in [StaticAnalysisServiceTest.java](../backend/src/test/java/com/softcode/backend/analysis/StaticAnalysisServiceTest.java).
