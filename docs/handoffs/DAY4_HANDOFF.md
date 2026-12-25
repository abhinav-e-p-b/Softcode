# Day 4 handoff (Abhinave)

## Message to the team
> Implemented the `ARCH-01` and `ARCH-02` code rule checker and Phase 1 score calculator in `backend/src/main/java/com/softcode/backend/rules/`, with JUnit 5 unit tests reading the Day 3 JSON fixtures from `knowledge-base/examples/`.
>
> - **Nimal:** `CodeRuleEvaluator.evaluateAll(ArchitectureModel)` returns `EvaluationResult(score, summary, findings)` ready to wire after Haku's parser.
> - **Haku:** `ArchitectureModel` mirrors `schemas/architecture-v0.schema.json` directly (`@JsonProperty("package")` maps `package` to `packageName`).

## Pull request
**Title:** feat(rules): implement ARCH-01/ARCH-02 evaluator, score calculator, and unit tests

**What:**
- `backend/src/main/java/com/softcode/backend/rules/ArchitectureModel.java` — Java records matching `architecture-v0.schema.json`.
- `backend/src/main/java/com/softcode/backend/rules/Finding.java` — Java records/enums matching `finding.schema.json`.
- `backend/src/main/java/com/softcode/backend/rules/EvaluationResult.java` — combined `score`, `summary`, and `findings` record.
- `backend/src/main/java/com/softcode/backend/rules/ScoreCalculator.java` — Phase 1 score formula (`100 - 30*HIGH - 15*MEDIUM`, clamped at `0`, `null` when all `UNKNOWN`) + `summarize()`.
- `backend/src/main/java/com/softcode/backend/rules/CodeRuleEvaluator.java` — deterministic `ARCH-01` and `ARCH-02` checker.
- `backend/src/test/java/com/softcode/backend/rules/CodeRuleEvaluatorTest.java` — fixture-driven JUnit 5 tests (`pass`, `fail`, `unknown`, `evaluateAll`).
- `backend/src/test/java/com/softcode/backend/rules/ScoreCalculatorTest.java` — 9 JUnit 5 score edge-case tests.

**Review:** Nimal (Spring Boot 4.2.1 / Jackson 3 build check with JDK 21), Haku (`ArchitectureModel` field alignment).

## Diary entry, 24 December 2026
- Planned: write code that checks the two code rules (`ARCH-01`, `ARCH-02`) and calculates the score; unit tests pass on hand-written JSON.
- Done: implemented `com.softcode.backend.rules` package and JUnit 5 tests loading the Day 3 JSON fixtures (with AI assistance). Run `.\mvnw.cmd test` on JDK 21 to verify: ______
- Blockers: Local machine currently has JDK 17 only; JDK 21 is required for `backend/mvnw.cmd test`.
- Next (25 Dec): Literature survey — one-page comparison table of SoftCode vs existing platforms.
