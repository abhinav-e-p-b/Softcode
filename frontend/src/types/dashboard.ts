export type ChallengeDifficulty = "EASY" | "MEDIUM" | "HARD";
export type ChallengeCategory = "ARCHITECTURE" | "SYSTEM_DESIGN";

export interface ChallengeSummary {
    id: string;
    title: string;
    difficulty: ChallengeDifficulty;
    category: ChallengeCategory;
}

export type AnalysisType = "CODE" | "DESIGN";
export type AnalysisRunStatus = "PENDING" | "RUNNING" | "COMPLETED" | "FAILED";

export interface FindingSummaryCounts {
    pass: number;
    concern: number;
    unknown: number;
}

export interface AnalysisRunSummary {
    id: string;
    challengeId: string;
    challengeTitle: string;
    type: AnalysisType;
    status: AnalysisRunStatus;
    startedAt: string;
    completedAt: string | null;
    failureMessage: string | null;
    score?: number | null; // Intentionally not displayed until team decides
    summary: FindingSummaryCounts;
}

export interface DashboardData {
    challenges: ChallengeSummary[];
    recentRuns: AnalysisRunSummary[];
}