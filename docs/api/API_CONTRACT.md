# SoftCode API contract, Phase 1

Version 0.2 (draft) · 21 December 2026 · Owner: Abhinave
Full request and response shapes: `openapi.yaml`. If the two disagree, `openapi.yaml` wins.

## Conventions
- Base URL `http://localhost:8080/api`. Frontend origin for CORS: `http://localhost:5173`.
- JSON with camelCase fields, UUID ids, ISO 8601 UTC timestamps, UPPER_CASE enums.
- Protected calls send `Authorization: Bearer <token>`. Only register and login are open.
- A single resource is returned as is. Lists are `{ "items": [], "total": 0 }`. No pagination in Phase 1.
- Errors always look like this (`fields` appears only for validation errors):

```json
{ "code": "VALIDATION_FAILED", "message": "Check the highlighted fields.",
  "fields": [{ "field": "email", "message": "Enter a valid email address." }] }
```

| HTTP | Code |
| --- | --- |
| 400 | VALIDATION_FAILED |
| 401 | UNAUTHORIZED (missing or expired token, or wrong login) |
| 404 | NOT_FOUND (also used for another user's run) |
| 409 | EMAIL_TAKEN |
| 503 | AI_UNAVAILABLE |
| 500 | INTERNAL_ERROR (no stack traces in the response) |

## Endpoints

| # | Method and path | Screen or use | Build owner | Due |
| --- | --- | --- | --- | --- |
| 1 | POST /auth/register | Sign-up | Nimal | 23 Dec |
| 2 | POST /auth/login | Login | Nimal | 23 Dec |
| 3 | GET /auth/me | Session restore | Nimal | 24 Dec |
| 4 | GET /challenges | Challenge list | Nimal | 26 Dec |
| 5 | GET /challenges/{id} | Challenge details | Nimal | 26 Dec |
| 6 | POST /challenges/{id}/analyses | Project upload | Nimal (uses Haku's parser) | 27–28 Dec |
| 7 | POST /challenges/{id}/designs | Canvas submit | Abhinave | 28 Dec |
| 8 | GET /analyses/{runId} | Score and summary | Abhinave | 28 Dec |
| 9 | GET /analyses/{runId}/findings | Findings | Abhinave | 28 Dec |
| 10 | POST /analyses/{runId}/findings/{findingId}/explanation | AI explanation | Abhinave | stub 26 Dec, real 28 Dec |

## Rules and score

| Rule | Checks | Severity |
| --- | --- | --- |
| ARCH-01 | No service or repository depends on a controller | HIGH |
| ARCH-02 | No controller depends directly on a repository | HIGH |
| SCALE-01 | A load balancer routes to at least two app instances | HIGH |
| SCALE-02 | Two or more instances sharing a database also use a cache (reported only for 2+ instances) | MEDIUM |

Score = 100 − 30 for each HIGH concern − 15 for each MEDIUM concern, never below 0. It is null if no rule could be evaluated. UNKNOWN results deduct nothing, so always show their count beside the score. The weights are our own choice, not a validated measure.

## Frontend notes (Midhun)
- Keep the token in `localStorage` and call `/auth/me` on load. This is a Phase 1 simplification, since injected scripts can read it.
- On 401 from a protected call, clear the token and go to login.
- Send only node ids, types and connections from the canvas. Box positions stay in the browser.
- Show PASS, CONCERN and UNKNOWN differently.

## Future scope
GitHub connection and diffs, browser code editor, code execution, other analyzers, deployment checks, safe auto-fix and interview mode.

## To decide at the team meeting
1. Do we accept the endpoints, rules and score formula?
2. Is a 10 MB ZIP limit enough, with analysis running synchronously?
3. Do Nimal and Haku accept the upload and parser dates?

## Agreement

| Member | Agreed (date) | Comments |
| --- | --- | --- |
| Abhinave | | |
| Midhun | | |
| Nimal | | |
| Haku | | |
