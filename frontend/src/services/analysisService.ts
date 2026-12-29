import { ApiError, apiFetch, USE_MOCK_API } from "../lib/api";
import { DEMO_USER_ID, MOCK_RECENT_RUNS } from "../mocks/dashboardMock";
import {
  MOCK_ANALYSIS_RUNS,
  MOCK_EXPLANATIONS,
  MOCK_FINDINGS_BY_RUN,
} from "../mocks/findingsMock";
import type {
  AnalysisRunResponse,
  AnalysisRunSummary,
} from "../types/dashboard";
import type {
  ExplanationResponse,
  Finding,
  FindingsListResponse,
} from "../types/findings";

export type DesignNodeType =
  | "LOAD_BALANCER"
  | "APP_INSTANCE"
  | "DATABASE"
  | "CACHE";

export interface DesignSubmission {
  nodes: Array<{ id: string; type: DesignNodeType }>;
  edges: Array<{ source: string; target: string }>;
}

function delay(ms = 250) {
  return new Promise((resolve) => window.setTimeout(resolve, ms));
}

export async function submitDesign(
  challengeId: string,
  design: DesignSubmission,
): Promise<AnalysisRunResponse> {
  if (!USE_MOCK_API) {
    return apiFetch<AnalysisRunResponse>(`/challenges/${challengeId}/designs`, {
      method: "POST",
      body: JSON.stringify(design),
    });
  }
  await delay(400);
  const now = new Date().toISOString();
  return {
    id: "aaaaaaaa-0000-4000-8000-000000000003",
    challengeId,
    type: "DESIGN",
    status: "COMPLETED",
    startedAt: now,
    completedAt: now,
    failureMessage: null,
    summary: { pass: 1, concern: 1, unknown: 0 },
  };
}

export interface AnalysisHistoryResponse {
  total: number;
  items: AnalysisRunSummary[];
}

export async function fetchAnalysisHistory(
  userId?: string,
): Promise<AnalysisRunSummary[]> {
  if (!USE_MOCK_API) {
    const res = await apiFetch<AnalysisHistoryResponse>("/analyses");
    return res.items;
  }
  await delay();
  const isNewRegisteredUser = Boolean(userId && userId !== DEMO_USER_ID);
  return isNewRegisteredUser ? [] : MOCK_RECENT_RUNS;
}

export async function fetchAnalysisRun(
  runId: string,
): Promise<AnalysisRunResponse> {
  if (!USE_MOCK_API) {
    return apiFetch<AnalysisRunResponse>(`/analyses/${runId}`);
  }
  await delay();
  const run = MOCK_ANALYSIS_RUNS[runId];
  if (!run) {
    throw new ApiError(404, {
      code: "NOT_FOUND",
      message: "Analysis run not found.",
    });
  }
  return run;
}

export async function fetchAnalysisFindings(runId: string): Promise<Finding[]> {
  if (!USE_MOCK_API) {
    const res = await apiFetch<FindingsListResponse>(
      `/analyses/${runId}/findings`,
    );
    return res.items;
  }
  await delay();
  const items = MOCK_FINDINGS_BY_RUN[runId];
  if (!items) {
    throw new ApiError(404, {
      code: "NOT_FOUND",
      message: "Findings not found for this analysis run.",
    });
  }
  return items;
}

export async function fetchFindingExplanation(
  runId: string,
  findingId: string,
): Promise<ExplanationResponse> {
  if (!USE_MOCK_API) {
    return apiFetch<ExplanationResponse>(
      `/analyses/${runId}/findings/${findingId}/explanation`,
      { method: "POST" },
    );
  }
  await delay(350);
  const existing = MOCK_EXPLANATIONS[findingId];
  if (existing) return existing;
  return {
    findingId,
    explanation:
      "This deterministic rule check passed based on the extracted static evidence. It does not guarantee runtime performance or behaviour outside the inspected files.",
    recommendation:
      "Keep clear layer boundaries and continue verifying changes with automated tests.",
    source: "STUB",
  };
}
