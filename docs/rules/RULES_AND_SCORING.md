# SoftCode Rules and Score Formula (Phase 1)

Version 1.0 · Day 3 (23 December 2026) · Owner: Abhinave

This document defines the exact evaluation logic for the four Phase 1 deterministic rules and the score formula. Every rule has validated `PASS`, `CONCERN` (fail), and `UNKNOWN` fixtures under `knowledge-base/examples/`.

Rule metadata lives in `knowledge-base/rules/*.json` (validated against `schemas/rule.schema.json`).

---

## 1. Input Models

| Domain | Schema | Source |
| --- | --- | --- |
| `CODE` | `schemas/architecture-v0.schema.json` | Haku's JavaParser analyzer |
| `DESIGN` | `schemas/design.schema.json` | Midhun's React Flow canvas submit |

---

## 2. Score Formula

```text
evaluated = findings where status in ("PASS", "CONCERN")

if len(evaluated) == 0:
    score = null
else:
    penalty = sum(
        30 if finding.status == "CONCERN" and finding.severity == "HIGH"
        15 if finding.status == "CONCERN" and finding.severity == "MEDIUM"
        0  otherwise
    )
    score = max(0, 100 - penalty)
```

### Properties & Edge Cases
- **Bounds:** `score` is always an integer in `[0, 100]`, or `null` when no rule could be evaluated.
- **`UNKNOWN` handling:** `UNKNOWN` findings deduct **0 points** and are **not** counted as `PASS`. Always display `summary.unknown` beside the score.
- **Clamping:** Multiple `HIGH` concerns cannot push the score below `0` (e.g., 4 `HIGH` concerns → `max(0, 100 - 120) = 0`).
- **`LOW` / `INFO` severities:** Defined in the schema for future rules; they deduct `0` points in Phase 1.
- **Summary counts:**
  - `summary.pass` = count of findings with `status == "PASS"`
  - `summary.concern` = count of findings with `status == "CONCERN"`
  - `summary.unknown` = count of findings with `status == "UNKNOWN"`
- **Caveat:** Penalty weights (`30` for `HIGH`, `15` for `MEDIUM`) are project design choices, not empirically calibrated metrics.

### Worked Examples

| Findings | Penalty | Score |
| --- | --- | --- |
| `ARCH-01` PASS, `ARCH-02` PASS | `0` | `100` |
| `ARCH-01` PASS, `ARCH-02` CONCERN (`HIGH`) | `30` | `70` |
| `SCALE-01` PASS, `SCALE-02` CONCERN (`MEDIUM`) | `15` | `85` |
| `SCALE-01` CONCERN (`HIGH`), `SCALE-02` CONCERN (`MEDIUM`) | `45` | `55` |
| `ARCH-01` CONCERN (`HIGH`), `ARCH-02` CONCERN (`HIGH`) | `60` | `40` |
| 4 × `HIGH` CONCERN | `120` → clamped | `0` |
| `ARCH-01` UNKNOWN, `ARCH-02` UNKNOWN | not evaluated | `null` |
| `ARCH-01` PASS, `ARCH-02` UNKNOWN | `0` (1 evaluated) | `100` |

---

## 3. Code Rules (`CODE`)

### ARCH-01 — No upward dependency on controllers
- **Severity:** `HIGH` · **Certainty:** `OBSERVED`
- **Target components:** `components` where `type in ("SERVICE", "REPOSITORY")`
- **UNKNOWN when:** There are **no** `SERVICE` or `REPOSITORY` components in the project.
- **CONCERN when:** Any relationship has `from` pointing to a `SERVICE` or `REPOSITORY` component **and** `to` pointing to a `CONTROLLER` component.
  - **Evidence:** `{ file, startLine?, endLine?, detail }` copied from each violating relationship's `evidence`.
  - **Message:** `"{fromName} depends on controller {toName}, violating layered architecture."`
- **PASS when:** At least one `SERVICE` or `REPOSITORY` exists and none depends on a `CONTROLLER`.
  - **Message:** `"No service or repository depends on a controller."`
- **Fixtures:** `knowledge-base/examples/ARCH-01/{pass,fail,unknown}.json`

### ARCH-02 — No direct controller-to-repository dependency
- **Severity:** `HIGH` · **Certainty:** `OBSERVED`
- **Target components:** `components` where `type == "CONTROLLER"`
- **UNKNOWN when:** There are **no** `CONTROLLER` components in the project.
- **CONCERN when:** Any relationship has `from` pointing to a `CONTROLLER` component **and** `to` pointing to a `REPOSITORY` component.
  - **Evidence:** `{ file, startLine?, endLine?, detail }` copied from each violating relationship's `evidence`.
  - **Message:** `"{fromName} uses {toName} without going through a service."`
- **PASS when:** At least one `CONTROLLER` exists and none depends directly on a `REPOSITORY`.
  - **Message:** `"Controllers only depend on services."`
- **Fixtures:** `knowledge-base/examples/ARCH-02/{pass,fail,unknown}.json`

---

## 4. Design Rules (`DESIGN`)

### SCALE-01 — Load balancer routes to multiple app instances
- **Severity:** `HIGH` · **Certainty:** `OBSERVED`
- **Target nodes:** `nodes` where `type == "LOAD_BALANCER"`
- **UNKNOWN when:** There are **no** `LOAD_BALANCER` nodes in the design.
- **CONCERN when:** Any `LOAD_BALANCER` has fewer than **2 distinct** outgoing edges (`source == lb.id`) pointing to `APP_INSTANCE` nodes.
  - **Evidence:** `{ nodeIds: [lb.id, ...connectedAppIds], detail }`.
  - **Message:** `"{lb.id} routes to only {count} app instance(s), leaving a single point of failure."`
- **PASS when:** Every `LOAD_BALANCER` connects to at least 2 distinct `APP_INSTANCE` nodes.
  - **Evidence:** `{ nodeIds: [lb.id, ...connectedAppIds], detail }`.
  - **Message:** `"The load balancer routes traffic to at least two app instances."`
- **Fixtures:** `knowledge-base/examples/SCALE-01/{pass,fail,unknown}.json`

### SCALE-02 — Shared database across multiple instances uses a cache
- **Severity:** `MEDIUM` · **Certainty:** `OBSERVED`
- **Target condition:** For each `DATABASE` node `db`, collect distinct `APP_INSTANCE` nodes `apps` that have an edge `app -> db`.
- **UNKNOWN when:** No `DATABASE` node is connected to **2 or more** distinct `APP_INSTANCE` nodes.
- **CONCERN when:** A `DATABASE` node `db` is shared by 2+ `APP_INSTANCE` nodes, **and** fewer than one of those app instances (or none) has an edge `app -> cache` where `cache.type == "CACHE"`.
  - **Evidence:** `{ nodeIds: [...sortedAppIds, db.id], detail }`.
  - **Message:** `"{instanceCount} app instances share {db.id} without a cache layer."`
- **PASS when:** Every shared `DATABASE` (2+ connected `APP_INSTANCE` nodes) has its connected app instances also connected to at least one `CACHE` node.
  - **Evidence:** `{ nodeIds: [...sortedAppIds, db.id, ...sortedCacheIds], detail }`.
  - **Message:** `"Multiple app instances share a database and use a cache."`
- **Fixtures:** `knowledge-base/examples/SCALE-02/{pass,fail,unknown}.json`

---

## 5. Verification

Run the Day 3 validator and reference evaluator from the repository root:

```powershell
python scripts/validate_day3.py
```
