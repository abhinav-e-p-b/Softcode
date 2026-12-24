import type { AnalysisRunSummary, ChallengeSummary } from "../types/dashboard";

export const DEMO_USER_ID = "11111111-0000-4000-8000-000000000001";

export const MOCK_CHALLENGES: ChallengeSummary[] = [
    {
        id: "cccccccc-0000-4000-8000-000000000001",
        title: "TaskFlow Layering Review",
        difficulty: "EASY",
        category: "ARCHITECTURE",
    },
    {
        id: "cccccccc-0000-4000-8000-000000000002",
        title: "Scalable Web Service Design",
        difficulty: "MEDIUM",
        category: "SYSTEM_DESIGN",
    },
];

export const MOCK_RECENT_RUNS: AnalysisRunSummary[] = [
    {
        id: "aaaaaaaa-0000-4000-8000-000000000001",
        challengeId: "cccccccc-0000-4000-8000-000000000001",
        challengeTitle: "TaskFlow Layering Review",
        type: "CODE",
        status: "COMPLETED",
        startedAt: "2026-12-22T09:10:00Z",
        completedAt: "2026-12-22T09:10:02Z",
        failureMessage: null,
        score: 70,
        summary: { pass: 1, concern: 1, unknown: 0 },
    },
    {
        id: "aaaaaaaa-0000-4000-8000-000000000002",
        challengeId: "cccccccc-0000-4000-8000-000000000001",
        challengeTitle: "TaskFlow Layering Review",
        type: "CODE",
        status: "COMPLETED",
        startedAt: "2026-12-22T09:15:00Z",
        completedAt: "2026-12-22T09:15:02Z",
        failureMessage: null,
        score: 100,
        summary: { pass: 2, concern: 0, unknown: 0 },
    },
    {
        id: "aaaaaaaa-0000-4000-8000-000000000003",
        challengeId: "cccccccc-0000-4000-8000-000000000002",
        challengeTitle: "Scalable Web Service Design",
        type: "DESIGN",
        status: "COMPLETED",
        startedAt: "2026-12-22T09:20:00Z",
        completedAt: "2026-12-22T09:20:01Z",
        failureMessage: null,
        score: 85,
        summary: { pass: 1, concern: 1, unknown: 0 },
    },
];