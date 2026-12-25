# SoftCode

> **Understand the code. Engineer the solution.**

**SoftCode** is an AI-assisted, project-centric software engineering practice and coding-interview platform. Instead of testing only isolated algorithms, it evaluates how candidates structure and improve **Java Spring Boot** applications — and how they design scalable architectures on an interactive canvas.

SoftCode pairs **deterministic static rules** (repeatable, evidence-backed checks) with an optional **AI Engineering Coach** that explains individual findings without inventing scores.

> **Scope note:** Static analysis alone cannot prove real production performance under load. Phase 1 checks observable architecture evidence in source code (file + line numbers) and canvas designs (`nodeIds`), explicitly reporting `PASS`, `CONCERN`, or `UNKNOWN`.

---

## How It Works

```mermaid
flowchart LR
    A["Candidate Input\n(Spring Boot ZIP or Design Canvas)"] --> B["Extraction\n(JavaParser AST / Design JSON)"]
    B --> C["Structured Model\n(architecture-v0 / design schema)"]
    C --> D["Deterministic Rules Engine\n(ARCH-01/02 & SCALE-01/02)"]
    D --> E["Findings + Score\n(PASS / CONCERN / UNKNOWN)"]
    E --> F["AI Engineering Coach\n(Optional explanation per finding)"]
```

### Two Evaluation Flows

1. **Code Analysis (`CODE`):**
   - Candidate uploads a Java Spring Boot project ZIP.
   - The static analyzer (`JavaParser`) parses classes, annotations, fields, and dependencies into `schemas/architecture-v0.schema.json`.
   - `CodeRuleEvaluator` checks layering rules and returns evidence pointing to the exact `file`, `startLine`, `endLine`, and `detail`.
2. **System Design (`DESIGN`):**
   - Candidate arranges 4 component types (`LOAD_BALANCER`, `APP_INSTANCE`, `DATABASE`, `CACHE`) on the React Flow canvas and connects them.
   - Only node IDs, types, and edges are submitted (`schemas/design.schema.json`).
   - Design rules check redundancy and caching, returning evidence with the involved `nodeIds`.

### Score Formula

```text
score = max(0, 100 - 30 × HIGH_CONCERNS - 15 × MEDIUM_CONCERNS)
```

- Returns **`null`** if no rule could be evaluated (all findings are `UNKNOWN`).
- `UNKNOWN` findings deduct **0 points** and are **not** counted as `PASS` — always display their count alongside the score.
- Full specification and worked examples: [`docs/rules/RULES_AND_SCORING.md`](docs/rules/RULES_AND_SCORING.md).

---

## Phase 1 Rules

| Rule ID | Applies To | Severity | What It Checks |
| --- | --- | --- | --- |
| `ARCH-01` | `CODE` | `HIGH` | Services and repositories must not depend upward on controllers. |
| `ARCH-02` | `CODE` | `HIGH` | Controllers must reach repositories through a service layer. |
| `SCALE-01` | `DESIGN` | `HIGH` | A load balancer must route traffic to at least 2 app instances. |
| `SCALE-02` | `DESIGN` | `MEDIUM` | When 2+ app instances share a database, include a cache layer. |

Each rule has metadata in `knowledge-base/rules/` and validated `pass.json`, `fail.json`, and `unknown.json` fixtures in `knowledge-base/examples/`.

---

## Project Blueprint

### Phase 1 Prototype vs. Future Scope

| Area | Phase 1 Prototype | Future Scope |
| --- | --- | --- |
| **Language** | Java (Spring Boot) | Python, JS/TS, Go, C# |
| **Submission** | ZIP upload + 4-node canvas | GitHub sync, commit history & diff analysis |
| **Analysis** | JavaParser AST + 4 deterministic rules | Deeper semantic, security, memory & performance checks |
| **Design checks** | `LOAD_BALANCER`, `APP_INSTANCE`, `DATABASE`, `CACHE` | Saved designs, deployment configs (Docker/K8s/NGINX), load tests |
| **Execution** | Static analysis only (no candidate code run) | Isolated sandbox execution |
| **AI Coach** | Optional grounded explanation per finding (stub / Groq) | Multi-model routing, follow-up interview questions, AI-usage scoring |
| **Auto-fix** | Suggestions only | Low-risk diffs with regression validation |

### Development Phases

- **Phase 1 — UI & Basic Connections (Days 1–10):** Login, challenges, ZIP upload, canvas, 4 rules, score formula, and first AI explanation.
- **Phase 2 — Main Development (Days 11–35):** Varied test projects, saved designs, expanded JSON knowledge base (6–8 rules), AI coach explanations, and unified report page.
- **Phase 3 — Testing & Evaluation (Days 36–45):** Precision/recall measurements on labelled projects, full-flow tests, security hardening, and final demo.

---

## Repository Structure

```text
Softcode/
├── backend/                          # Spring Boot 4.2.1 service (Java 21 target)
│   ├── src/main/java/com/softcode/backend/
│   │   ├── BackendApplication.java   # Application entry point
│   │   ├── HealthController.java     # GET /api/health
│   │   └── rules/                    # Deterministic rule engine & score calculator
│   │       ├── ArchitectureModel.java
│   │       ├── CodeRuleEvaluator.java
│   │       ├── EvaluationResult.java
│   │       ├── Finding.java
│   │       └── ScoreCalculator.java
│   ├── src/test/java/com/softcode/backend/
│   │   ├── HealthControllerTest.java
│   │   ├── analysis/JavaParserSmokeTest.java
│   │   └── rules/                    # Unit tests using knowledge-base/examples
│   ├── mvnw / mvnw.cmd               # Maven Wrapper
│   └── pom.xml
│
├── frontend/                         # React 19 + TypeScript + Vite + Tailwind CSS v4
│   ├── src/
│   │   ├── components/
│   │   │   ├── layout/               # PublicLayout, CandidateLayout, AdminLayout, SidebarShell
│   │   │   └── ui/                   # Button, Card, Input, Modal, Badge, Toast, StateBlocks
│   │   ├── context/                  # AuthProvider, ThemeProvider, ToastProvider
│   │   ├── hooks/                    # useAuth, useTheme, useToast
│   │   ├── mocks/                    # Dashboard mock data
│   │   ├── pages/                    # Login, Register, CandidateDashboard & route stubs
│   │   ├── services/                 # authService, dashboardService
│   │   ├── types/                    # TypeScript interfaces
│   │   ├── App.tsx                   # Route definitions
│   │   └── main.tsx
│   ├── package.json
│   └── vite.config.ts
│
├── analyzer/                         # Static-analysis notes & module docs
├── samples/
│   └── taskflow/                     # Sample Spring Boot app with intentional layering fault
│
├── knowledge-base/
│   ├── rules/                        # Rule definitions (ARCH-01, ARCH-02, SCALE-01, SCALE-02)
│   └── examples/                     # Validated pass / fail / unknown JSON fixtures per rule
│
├── schemas/                          # JSON Schema Draft 2020-12 contracts
│   ├── architecture-v0.schema.json   # Extracted Java project structure
│   ├── design.schema.json            # Canvas design graph
│   ├── finding.schema.json           # Single rule evaluation finding
│   ├── rule.schema.json              # Rule definition metadata
│   └── ai-explanation.schema.json    # Structured AI explanation output
│
├── scripts/                          # Validation & AI helper scripts (Python)
│   ├── validate_day2.py              # Validates schemas, rules, OpenAPI & 15 API mocks
│   ├── validate_day3.py              # Validates 12 rule fixtures & 9 score edge cases
│   └── groq_explain.py               # Optional Groq AI explanation CLI helper
│
├── docs/
│   ├── api/                          # API_CONTRACT.md, openapi.yaml & 15 mock responses
│   ├── ai/                           # AI_SETUP.md & example Groq response
│   ├── rules/                        # RULES_AND_SCORING.md
│   ├── research/                     # PLATFORM_COMPARISON.md (literature survey)
│   └── handoffs/                     # Daily team handoffs (DAY1–DAY5)
│
├── .env.example                      # Environment variable template (copy to .env)
└── README.md
```

---

## Prerequisites

- **JDK 21+** (Java 21 target; `JAVA_HOME` set and `%JAVA_HOME%\bin` on `PATH`)
- **Node.js 20+** and **npm** (for `frontend/`)
- **Python 3.10+** with `jsonschema` and `PyYAML` installed (for `scripts/` validation helpers)
- **Git** (no global Maven install required — `mvnw` handles it)

---

## Quick Start

### 1. Backend (`http://localhost:8080`)

**Windows (PowerShell):**
```powershell
cd backend
.\mvnw.cmd test              # Run all 19 JUnit 5 tests
.\mvnw.cmd spring-boot:run   # Start the Spring Boot server
```

**Linux / macOS:**
```bash
cd backend
./mvnw test
./mvnw spring-boot:run
```

Verify health endpoint:
```bash
curl http://localhost:8080/api/health
# Expected: {"status":"ok"}
```

### 2. Frontend (`http://localhost:5173`)

```bash
cd frontend
npm install
npm run dev       # Start Vite dev server
npm run lint      # Run ESLint
npm run build     # Type-check and build for production
```

### 3. Validate Schemas, Rules, Mocks & Scoring

From the repository root:
```bash
python scripts/validate_day2.py
python scripts/validate_day3.py
```

### 4. Optional: AI Explanation Helper

Copy `.env.example` to `.env`, set your Groq API key, and see [`docs/ai/AI_SETUP.md`](docs/ai/AI_SETUP.md).

---

## API Overview

Phase 1 API contract (draft/planned; the current backend implements only `GET /api/health`): `http://localhost:8080/api` · Full spec: [`docs/api/openapi.yaml`](docs/api/openapi.yaml) · Summary: [`docs/api/API_CONTRACT.md`](docs/api/API_CONTRACT.md)

| Method & Path | Purpose |
| --- | --- |
| `GET /health` | Service health check |
| `POST /auth/register` · `POST /auth/login` · `GET /auth/me` | Authentication & session restore |
| `GET /challenges` · `GET /challenges/{id}` | Challenge list & details |
| `POST /challenges/{id}/analyses` | Upload Spring Boot project ZIP |
| `POST /challenges/{id}/designs` | Submit canvas system design |
| `GET /analyses/{runId}` | Score & pass/concern/unknown summary |
| `GET /analyses/{runId}/findings` | Detailed findings with evidence |
| `POST /analyses/{runId}/findings/{findingId}/explanation` | AI explanation for a finding |

---

## Team & Module Ownership

| Member | Module |
| --- | --- |
| **Abhinave** | Rules engine, score formula, API contract, schemas & AI integration |
| **Midhun** | React frontend, layouts, auth UI, dashboard & React Flow canvas |
| **Nimal** | Spring Boot backend, auth/DB APIs, ZIP upload & pipeline integration |
| **Haku** | JavaParser static analyzer, sample projects & evidence extraction |

---

## Key Documentation

- [`docs/api/API_CONTRACT.md`](docs/api/API_CONTRACT.md) — Phase 1 API conventions, endpoints & error codes
- [`docs/api/openapi.yaml`](docs/api/openapi.yaml) — OpenAPI 3.0 specification (v0.2.0)
- [`docs/rules/RULES_AND_SCORING.md`](docs/rules/RULES_AND_SCORING.md) — Deterministic rule definitions & score formula
- [`docs/research/PLATFORM_COMPARISON.md`](docs/research/PLATFORM_COMPARISON.md) — Literature survey & platform comparison
- [`docs/ai/AI_SETUP.md`](docs/ai/AI_SETUP.md) — AI coach setup & Groq configuration
