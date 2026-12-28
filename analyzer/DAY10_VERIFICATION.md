# Day 10 — Manual Parser Verification Report

**Module:** Static Analysis (`JavaSourceExtractor`, `ArchitectureJsonBuilder`, `StaticCodeAnalyzer`, `StaticAnalysisService`)
**Schema:** `schemas/architecture-v0.schema.json` (`schemaVersion: "0.1"`)
**Projects verified:** `samples/taskflow` (original, 5 Java files) and `samples/taskflow-corrected` (corrected, 5 Java files)

---

## 1. Original TaskFlow (`samples/taskflow`) — Source vs. Generated JSON

| Component ID | Package & Class | Classification | File & Start Line (Expected / Extracted) | Annotations (Expected / Extracted) | Fields (Name : Type @ Line) | Methods (Extracted) |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `C1` | `com.taskflow.TaskFlowApplication` | `CONFIGURATION` | `src/main/java/com/taskflow/TaskFlowApplication.java` : `6` / `6` | `@SpringBootApplication` | *(none)* | `main` |
| `C2` | `com.taskflow.controller.TaskController` | `CONTROLLER` | `src/main/java/com/taskflow/controller/TaskController.java` : `19` / `19` | `@RestController`, `@RequestMapping` | `taskRepository : TaskRepository` @ `23` | `getTasks`, `createTask`, `deleteTask` |
| `C3` | `com.taskflow.entity.Task` | `ENTITY` | `src/main/java/com/taskflow/entity/Task.java` : `8` / `8` | `@Entity` | `id : Long` @ `11`, `title : String` @ `14`, `status : String` @ `15` | `getId`, `getTitle`, `setTitle`, `getStatus`, `setStatus` |
| `C4` | `com.taskflow.repository.TaskRepository` | `REPOSITORY` | `src/main/java/com/taskflow/repository/TaskRepository.java` : `7` / `7` | `@Repository` | *(none)* | *(none)* |
| `C5` | `com.taskflow.service.TaskService` | `SERVICE` | `src/main/java/com/taskflow/service/TaskService.java` : `9` / `9` | `@Service` | `taskRepository : TaskRepository` @ `12` | `getAllTasks`, `createTask`, `deleteTask` |

### Relationships & Evidence (`samples/taskflow`)

| From | To | Type | Evidence File | Line (Expected / Extracted) | Detail |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `C2` (`TaskController`) | `C4` (`TaskRepository`) | `DEPENDS_ON` | `src/main/java/com/taskflow/controller/TaskController.java` | `23` / `23` | `Field of type TaskRepository` |
| `C4` (`TaskRepository`) | `C3` (`Task`) | `ACCESSES` | `src/main/java/com/taskflow/repository/TaskRepository.java` | `8` / `8` | `Repository manages entity Task` |
| `C5` (`TaskService`) | `C4` (`TaskRepository`) | `DEPENDS_ON` | `src/main/java/com/taskflow/service/TaskService.java` | `12` / `12` | `Field of type TaskRepository` |

**Rule Evaluation:** `ARCH-01 = PASS`, `ARCH-02 = CONCERN` (`TaskController.java:23`), **Score = `70`**.

---

## 2. Corrected TaskFlow (`samples/taskflow-corrected`) — Source vs. Generated JSON

Only `TaskController.java` differs from the original: it injects `TaskService` (`private final TaskService taskService;` on line `23`) instead of `TaskRepository`.

| Check | Original (`samples/taskflow`) | Corrected (`samples/taskflow-corrected`) | Status |
| :--- | :--- | :--- | :--- |
| Detected Java files | `5` | `5` | **PASS** |
| Parse errors | `0` (`[]`) | `0` (`[]`) | **PASS** |
| Schema `0.1` validity (Draft 2020-12) | Valid | Valid | **PASS** |
| `TaskController` field | `taskRepository : TaskRepository` @ `23` | `taskService : TaskService` @ `23` | **PASS** |
| `TaskController` relationship | `C2 -> C4` (`DEPENDS_ON`, `TaskController.java:23`) | `C2 -> C5` (`DEPENDS_ON`, `TaskController.java:23`) | **PASS** |
| `TaskRepository -> Task` | `C4 -> C3` (`ACCESSES`, `TaskRepository.java:8`) | `C4 -> C3` (`ACCESSES`, `TaskRepository.java:8`) | **PASS** |
| `TaskService -> TaskRepository` | `C5 -> C4` (`DEPENDS_ON`, `TaskService.java:12`) | `C5 -> C4` (`DEPENDS_ON`, `TaskService.java:12`) | **PASS** |
| `ARCH-01` | `PASS` | `PASS` | **PASS** |
| `ARCH-02` | `CONCERN` (`TaskController.java:23`) | `PASS` (`evidence: []`) | **PASS** |
| Calculated score | **`70`** | **`100`** | **PASS** |

---

## 3. Manual Verification Checklist (Expected vs. Extracted)

| Item | Expected | Extracted / Observed | Status | Notes / Discrepancy |
| :--- | :--- | :--- | :--- | :--- |
| Class names & packages | 5 classes & exact package names in both projects | All 5 classes and packages match source verbatim | **PASS** | None |
| Component classifications | `CONFIGURATION`, `CONTROLLER`, `ENTITY`, `REPOSITORY`, `SERVICE` | Exact match for all 5 components in both projects | **PASS** | None |
| Fields & field types | Names, types, and declaration lines | Exact match (`taskRepository`, `taskService`, `id`, `title`, `status`) | **PASS** | None |
| Methods & return types | Method names and return types | All method names extracted accurately; return types **not** included | **PARTIAL (by schema design)** | Schema `0.1` defines `methods` as `string[]` (names only); return types are deferred to a future schema version |
| Constructor parameters | Constructor parameter dependencies | Extracted internally as `constructorParams` and used for `DEPENDS_ON` (deduplicated against fields); not serialized as a separate JSON field | **PARTIAL (by schema design)** | Verified by `extractsConstructorExtendsAndImplementsDependencies` in `StaticCodeAnalyzerTest` |
| Annotations | `@SpringBootApplication`, `@RestController`, `@RequestMapping`, `@Service`, `@Repository`, `@Entity` | All 6 annotations match source verbatim | **PASS** | None |
| Inheritance & implemented interfaces | `TaskRepository extends JpaRepository<Task, Long>` (external supertype) | `JpaRepository` is external (not a project component), so no `EXTENDS` edge is emitted; entity type argument `Task` emits `ACCESSES` (`C4 -> C3`). Internal `IMPLEMENTS` verified by unit test. | **PASS** | Expected behavior for external framework supertypes |
| `DEPENDS_ON` & `ACCESSES` relationships | Original: `C2->C4`, `C5->C4`, `C4->C3`. Corrected: `C2->C5`, `C5->C4`, `C4->C3` | Exact match in both projects | **PASS** | None |
| Source file paths & line-number evidence | Forward-slash relative paths and exact line numbers | Exact match (`TaskController.java:19/23`, `TaskService.java:9/12`, `TaskRepository.java:7/8`, `Task.java:8/11/14/15`, `TaskFlowApplication.java:6`) | **PASS** | None |
| Number of detected Java files | `5` in `samples/taskflow`, `5` in `samples/taskflow-corrected` | `5` and `5` | **PASS** | None |
| Parse errors & schema validity | `0` parse errors on valid samples; errors recorded on malformed input; Draft 2020-12 schema valid | All valid, empty, mixed invalid/valid, and missing-directory cases pass (`StaticAnalysisServiceTest`, `StaticCodeAnalyzerTest`) | **PASS** | None |

---

## 4. Known Scope Boundaries

- Return types and constructor parameter lists are not serialized in Architecture JSON `0.1`.
- Static analysis does **not** execute candidate code or measure runtime throughput/latency.
- Ambiguous simple class names across different packages are intentionally skipped rather than guessed (verified by `doesNotCreateRelationshipsForAmbiguousClassNames`).
