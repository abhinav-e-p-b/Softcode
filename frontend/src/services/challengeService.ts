import { ApiError, apiFetch, USE_MOCK_API } from "../lib/api";
import {
  MOCK_CHALLENGE_DETAILS,
  MOCK_CHALLENGES,
} from "../mocks/dashboardMock";
import type {
  AnalysisRunResponse,
  ChallengeDetail,
  ChallengeListResponse,
  ChallengeSummary,
} from "../types/dashboard";

function delay(ms = 250) {
  return new Promise((resolve) => window.setTimeout(resolve, ms));
}

export async function fetchChallenges(): Promise<ChallengeSummary[]> {
  if (!USE_MOCK_API) {
    const res = await apiFetch<ChallengeListResponse>("/challenges");
    return res.items;
  }
  await delay();
  return MOCK_CHALLENGES;
}

export async function fetchChallengeById(id: string): Promise<ChallengeDetail> {
  if (!USE_MOCK_API) {
    return apiFetch<ChallengeDetail>(`/challenges/${id}`);
  }
  await delay();
  const found = MOCK_CHALLENGE_DETAILS[id];
  if (!found) {
    throw new ApiError(404, {
      code: "NOT_FOUND",
      message: "Challenge not found.",
    });
  }
  return found;
}

export async function submitCodeZip(
  challengeId: string,
  file: File,
): Promise<AnalysisRunResponse> {
  if (!USE_MOCK_API) {
    const formData = new FormData();
    formData.append("file", file);
    return apiFetch<AnalysisRunResponse>(`/challenges/${challengeId}/analyses`, {
      method: "POST",
      body: formData,
    });
  }

  await delay(600);
  const now = new Date().toISOString();
  return {
    id: "aaaaaaaa-0000-4000-8000-000000000001",
    challengeId,
    type: "CODE",
    status: "COMPLETED",
    startedAt: now,
    completedAt: now,
    failureMessage: null,
    summary: { pass: 1, concern: 1, unknown: 0 },
  };
}
