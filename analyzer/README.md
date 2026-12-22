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
