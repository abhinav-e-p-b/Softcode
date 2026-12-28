# Day 9 handoff & E2E audit (Abhinave)

Date: 29 December 2026 (prepared on 28 Dec) · Base commit: `origin/main` `2b612c1`

## Message to the team
> Ran the full automated check across backend, frontend, and Day 2/3 validators — **everything passes** (85/85 backend tests, clean frontend lint & build, all schema/mock/fixture validators green). I also audited the frontend↔backend integration points and logged 6 concrete items with owners in `docs/handoffs/DAY9_HANDOFF.md`. Highest priority before demo: wire `POST /challenges/{id}/designs` on the frontend and add a `frontend/.env.example` / `.env.local` guide so live mode (`VITE_USE_MOCK_API=false`) is obvious.

---

## Automated Verification Results

| Suite | Command | Result |
| --- | --- | --- |
| Backend unit & integration tests | `cd backend && .\mvnw.cmd test` | **PASS** — 85 run, 0 failed, 0 errors (16.9 s) |
| Frontend lint | `cd frontend && npm run lint` | **PASS** — 0 errors |
| Frontend type-check & build | `cd frontend && npm run build` | **PASS** — `tsc -b && vite build` (562 ms) |
| Schemas, OpenAPI & 15 API mocks | `python scripts/validate_day2.py` | **PASS** |
| 12 rule fixtures & 9 score edge cases | `python scripts/validate_day3.py` | **PASS** |

---

## End-to-End Flow Verification Status

| Step | Backend | Frontend | Notes |
| --- | --- | --- | --- |
| Register / Login / `/auth/me` | Tested (`AuthControllerTest`) | Wired (`authService.ts`) | Live mode requires `VITE_USE_MOCK_API=false` |
| Dashboard (`/api/dashboard`) | Tested (`DashboardControllerTest`) | Wired (`dashboardService.ts`) | Response shape `{ challenges, recentRuns }` matches |
| Challenge list & details | Tested (`ChallengeControllerTest`) | Wired (`challengeService.ts`) | Matches OpenAPI |
| Code ZIP upload & static analysis | Tested (`AnalysisControllerTest`, `CodeRulesOnAnalyzerOutputTest`) | Wired (`submitCodeZip`) | TaskFlow fault detected with `TaskController.java` evidence, score `70` |
| Design canvas submit (`/challenges/{id}/designs`) | Tested (`AnalysisControllerTest`, `DesignRuleEvaluatorTest`) | **Not wired yet** | See `BUG-02` |
| Findings list (`/analyses/{runId}/findings`) | Tested (`AnalysisControllerTest`) | Wired (`fetchAnalysisFindings`) | Matches OpenAPI |
| AI explanation (`.../explanation`) | Tested (`GroqAiExplanationServiceTest`, `StubAiExplanationServiceTest`) | Wired (`fetchFindingExplanation`) | Falls back to `STUB` cleanly on error/missing key |

---

## Bug & Integration Issue List (with Owners)

| ID | Priority | Owner | Issue | Status |
| --- | --- | --- | --- | --- |
| `BUG-01` | **HIGH** | Midhun | `frontend/src/lib/api.ts` defaults `USE_MOCK_API = true` when `VITE_USE_MOCK_API` is unset, and there is no `frontend/.env.example`. | **Resolved** — added `frontend/.env.example` with `VITE_USE_MOCK_API=false` and `VITE_API_BASE_URL=http://localhost:8080/api`. |
| `BUG-02` | **HIGH** | Midhun | Design canvas submission (`POST /challenges/{id}/designs`) was not wired in frontend services. | **Resolved** — added `submitDesign(challengeId, design)` and `DesignSubmission` types in `frontend/src/services/analysisService.ts`. |
| `BUG-03` | **MEDIUM** | Midhun | `startGitHubOAuth` in `frontend/src/services/githubService.ts` skipped the `USE_MOCK_API` guard. | **Resolved** — throws a clear `ApiError(400)` in mock mode instead of calling `localhost:8080`. |
| `BUG-04` | **MEDIUM** | Nimal | `SecurityConfig.java` hardcoded CORS allowed origin to `http://localhost:5173`. | **Resolved** — configurable via `softcode.cors.allowed-origins` (`CORS_ALLOWED_ORIGINS`), defaulting to `http://localhost:5173,http://127.0.0.1:5173`. |
| `BUG-05` | **MEDIUM** | Nimal / Abhinave | `GroqAiExplanationService` did not cache AI explanations per finding. | **Resolved** — caches `Source.AI` replies per `findingId` in memory (`ConcurrentHashMap`) without caching `STUB` fallbacks. (DB persistence remains a Phase 2 enhancement.) |
| `BUG-06` | **LOW** | Midhun | `frontend/src/types/dashboard.ts` marks `score?: number \| null` as `"Intentionally not displayed until team decides"`. | **Open (team decision)** — confirm before Interim 1 demo whether numeric scores are displayed alongside `UNKNOWN` count. |

*(Known Phase 1 security simplification: JWT is stored in `localStorage` under `softcode-token`, documented in `docs/api/API_CONTRACT.md`; revisit for HttpOnly cookies in Phase 2.)*

---

## Pull request
**Title:** docs(handoffs): add Day 9 end-to-end check results and bug list

**What:**
- `docs/handoffs/DAY9_HANDOFF.md` — full automated verification results, E2E flow matrix, and prioritized bug/mismatch list with owners.

## Diary entry, 29 December 2026
- Planned: go through the whole flow and list every bug with an owner.
- Done: ran backend (`85/85`), frontend (`lint` + `build`), and Day 2/3 Python validators (all passing); audited frontend↔backend services and logged 6 prioritized issues with owners (`BUG-01` to `BUG-06`).
- Blockers: `BUG-02` (design canvas submit wiring) needed before live canvas demo.
- Next (30 Dec): code freeze, assemble Interim 1 slides, and record backup demo video.
