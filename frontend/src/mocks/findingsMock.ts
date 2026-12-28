import type { AnalysisRunResponse } from "../types/dashboard";
import type { ExplanationResponse, Finding } from "../types/findings";

export const MOCK_ANALYSIS_RUNS: Record<string, AnalysisRunResponse> = {
  "aaaaaaaa-0000-4000-8000-000000000001": {
    id: "aaaaaaaa-0000-4000-8000-000000000001",
    challengeId: "cccccccc-0000-4000-8000-000000000001",
    type: "CODE",
    status: "COMPLETED",
    startedAt: "2026-12-22T09:10:00Z",
    completedAt: "2026-12-22T09:10:02Z",
    failureMessage: null,
    score: 70,
    summary: { pass: 1, concern: 1, unknown: 0 },
  },
  "aaaaaaaa-0000-4000-8000-000000000002": {
    id: "aaaaaaaa-0000-4000-8000-000000000002",
    challengeId: "cccccccc-0000-4000-8000-000000000001",
    type: "CODE",
    status: "COMPLETED",
    startedAt: "2026-12-22T09:15:00Z",
    completedAt: "2026-12-22T09:15:02Z",
    failureMessage: null,
    score: 100,
    summary: { pass: 2, concern: 0, unknown: 0 },
  },
  "aaaaaaaa-0000-4000-8000-000000000003": {
    id: "aaaaaaaa-0000-4000-8000-000000000003",
    challengeId: "cccccccc-0000-4000-8000-000000000002",
    type: "DESIGN",
    status: "COMPLETED",
    startedAt: "2026-12-22T09:20:00Z",
    completedAt: "2026-12-22T09:20:01Z",
    failureMessage: null,
    score: 85,
    summary: { pass: 1, concern: 1, unknown: 0 },
  },
};

export const MOCK_FINDINGS_BY_RUN: Record<string, Finding[]> = {
  "aaaaaaaa-0000-4000-8000-000000000001": [
    {
      id: "ffffffff-0000-4000-8000-000000000001",
      ruleId: "ARCH-01",
      title: "No upward dependency on controllers",
      status: "PASS",
      severity: "HIGH",
      certainty: "OBSERVED",
      message: "No service or repository depends on a controller.",
      evidence: [],
    },
    {
      id: "ffffffff-0000-4000-8000-000000000002",
      ruleId: "ARCH-02",
      title: "Controller depends directly on repository",
      status: "CONCERN",
      severity: "HIGH",
      certainty: "OBSERVED",
      message: "TaskController uses TaskRepository without going through a service.",
      evidence: [
        {
          file: "src/main/java/com/example/taskflow/controller/TaskController.java",
          startLine: 14,
          endLine: 14,
          detail: "Field of type TaskRepository",
        },
      ],
    },
  ],
  "aaaaaaaa-0000-4000-8000-000000000002": [
    {
      id: "ffffffff-0000-4000-8000-000000000003",
      ruleId: "ARCH-01",
      title: "No upward dependency on controllers",
      status: "PASS",
      severity: "HIGH",
      certainty: "OBSERVED",
      message: "No service or repository depends on a controller.",
      evidence: [],
    },
    {
      id: "ffffffff-0000-4000-8000-000000000004",
      ruleId: "ARCH-02",
      title: "No direct controller-to-repository dependency",
      status: "PASS",
      severity: "HIGH",
      certainty: "OBSERVED",
      message: "Controllers only depend on services.",
      evidence: [],
    },
  ],
  "aaaaaaaa-0000-4000-8000-000000000003": [
    {
      id: "ffffffff-0000-4000-8000-000000000005",
      ruleId: "SCALE-01",
      title: "Load balancer routes to multiple app instances",
      status: "PASS",
      severity: "HIGH",
      certainty: "OBSERVED",
      message: "The load balancer routes traffic to at least two app instances.",
      evidence: [
        {
          nodeIds: ["lb-1", "app-1", "app-2"],
          detail: "lb-1 connects to 2 app instances",
        },
      ],
    },
    {
      id: "ffffffff-0000-4000-8000-000000000006",
      ruleId: "SCALE-02",
      title: "Shared database across multiple instances uses a cache",
      status: "CONCERN",
      severity: "MEDIUM",
      certainty: "OBSERVED",
      message: "2 app instances share db-1 without a cache layer.",
      evidence: [
        {
          nodeIds: ["app-1", "app-2", "db-1"],
          detail:
            "Shared database without a CACHE node connected to the app instances",
        },
      ],
    },
  ],
};

export const MOCK_EXPLANATIONS: Record<string, ExplanationResponse> = {
  "ffffffff-0000-4000-8000-000000000002": {
    findingId: "ffffffff-0000-4000-8000-000000000002",
    explanation:
      "Business rules live in the service layer and must not be skipped. TaskController currently holds a direct TaskRepository dependency, which couples HTTP handling directly to data access.",
    recommendation:
      "Inject a TaskService into TaskController and move the repository call inside that service.",
    source: "STUB",
  },
  "ffffffff-0000-4000-8000-000000000006": {
    findingId: "ffffffff-0000-4000-8000-000000000006",
    explanation:
      "When multiple application instances share a single database, read-heavy traffic hits the database directly. Adding a cache can reduce repeated reads, though cache invalidation must be planned.",
    recommendation:
      "Add a cache component (e.g., Redis) connected to your app instances and document what data should be cached.",
    source: "STUB",
  },
};
