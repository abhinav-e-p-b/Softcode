import { ApiError, USE_MOCK_API, apiFetch } from "../lib/api";

export interface GitHubUserInfo {
  id: number;
  login: string;
  htmlUrl: string;
}

export interface GitHubConnectionStatus {
  configured: boolean;
  authorizationEnabled: boolean;
  connected: boolean;
  user: GitHubUserInfo | null;
  redirectUri: string;
  scope: string;
  missingConfiguration: string[];
  persistenceNote: string;
}

export interface GitHubAuthorizationStart {
  authorizationUrl: string;
  state: string;
  expiresAt: string;
}

export async function fetchGitHubOAuthStatus(): Promise<GitHubConnectionStatus> {
  if (USE_MOCK_API) {
    return {
      configured: false,
      authorizationEnabled: false,
      connected: false,
      user: null,
      redirectUri: "http://localhost:8080/api/github/oauth/callback",
      scope: "read:user repo",
      missingConfiguration: [
        "GITHUB_CLIENT_ID",
        "GITHUB_CLIENT_SECRET",
        "GITHUB_REDIRECT_URI",
      ],
      persistenceNote:
        "Mock mode is enabled. Switch VITE_USE_MOCK_API=false to query the backend OAuth status.",
    };
  }
  return apiFetch<GitHubConnectionStatus>("/github/oauth/status");
}

export async function startGitHubOAuth(
  challengeId?: string,
): Promise<GitHubAuthorizationStart> {
  if (USE_MOCK_API) {
    throw new ApiError(400, {
      code: "VALIDATION_FAILED",
      message:
        "GitHub OAuth is unavailable in mock mode. Set VITE_USE_MOCK_API=false in frontend/.env.local to connect to the backend.",
    });
  }
  return apiFetch<GitHubAuthorizationStart>("/github/oauth/start", {
    method: "POST",
    body: JSON.stringify(challengeId ? { challengeId } : {}),
  });
}
