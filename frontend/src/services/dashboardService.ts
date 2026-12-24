import {
    DEMO_USER_ID,
    MOCK_CHALLENGES,
    MOCK_RECENT_RUNS,
} from "../mocks/dashboardMock";
import type { DashboardData } from "../types/dashboard";

function delay(ms = 300) {
    return new Promise((resolve) => window.setTimeout(resolve, ms));
}

export async function fetchDashboardData(userId?: string): Promise<DashboardData> {
    await delay();
    const isNewRegisteredUser = Boolean(userId && userId !== DEMO_USER_ID);
    return {
        challenges: MOCK_CHALLENGES,
        recentRuns: isNewRegisteredUser ? [] : MOCK_RECENT_RUNS,
    };
}