import { ApiError, apiFetch, USE_MOCK_API } from "../lib/api";
import {
  MOCK_ANALYSIS_RUNS,
  MOCK_EXPLANATIONS,
  MOCK_FINDINGS_BY_RUN,
} from "../mocks/findingsMock";
import type { AnalysisRunResponse } from "../types/dashboard";
import type {
  ExplanationResponse,
  Finding,
  FindingsListResponse,
} from "../types/findings";

function delay(ms = 250) {
  return new Promise((resolve) => window.setTimeout(resolve, ms));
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
