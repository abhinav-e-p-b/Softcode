import type { ApiErrorPayload } from "../types/auth";

export const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080/api";

// Defaults to mock mode until frontend/.env.local sets VITE_USE_MOCK_API=false
export const USE_MOCK_API = import.meta.env.VITE_USE_MOCK_API !== "false";

export const TOKEN_STORAGE_KEY = "softcode-token";

export class ApiError extends Error {
  status: number;
  payload: ApiErrorPayload;

  constructor(status: number, payload: ApiErrorPayload) {
    super(payload.message);
    this.name = "ApiError";
    this.status = status;
    this.payload = payload;
  }
}

export async function apiFetch<T>(
  path: string,
  options: RequestInit = {},
): Promise<T> {
  const token = localStorage.getItem(TOKEN_STORAGE_KEY);
  const headers = new Headers(options.headers);

  if (token) {
    headers.set("Authorization", `Bearer ${token}`);
  }
  if (
    options.body &&
    !(options.body instanceof FormData) &&
    !headers.has("Content-Type")
  ) {
    headers.set("Content-Type", "application/json");
  }

  let response: Response;
  try {
    response = await fetch(`${API_BASE_URL}${path}`, { ...options, headers });
  } catch {
    throw new ApiError(0, {
      code: "INTERNAL_ERROR",
      message:
        "Cannot reach the server. Check that the backend is running and try again.",
    });
  }

  if (!response.ok) {
    let payload: ApiErrorPayload = {
      code: response.status === 401 ? "UNAUTHORIZED" : "INTERNAL_ERROR",
      message:
        response.status === 401
          ? "Your session has expired. Please log in again."
          : "Request failed. Please try again.",
    };
    try {
      const json = (await response.json()) as Partial<ApiErrorPayload>;
      if (json.code && json.message) {
        payload = {
          code: json.code,
          message: json.message,
          fields: json.fields,
        };
      }
    } catch {
      // Keep fallback message
    }

    if (response.status === 401 && path !== "/auth/login") {
      localStorage.removeItem(TOKEN_STORAGE_KEY);
    }
    throw new ApiError(response.status, payload);
  }

  return (await response.json()) as T;
}
