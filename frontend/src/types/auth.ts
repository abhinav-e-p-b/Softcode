export type ApiRole = "CANDIDATE" | "ADMIN";

export interface AuthUser {
    id: string;
    name: string;
    email: string;
    role: ApiRole;
}

export interface AuthResponse {
    token: string;
    expiresAt: string;
    user: AuthUser;
}

export interface RegisterRequest {
    name: string;
    email: string;
    password: string;
}

export interface LoginRequest {
    email: string;
    password: string;
}

export interface FieldError {
    field: string;
    message: string;
}

export type ApiErrorCode =
    | "VALIDATION_FAILED"
    | "UNAUTHORIZED"
    | "NOT_FOUND"
    | "EMAIL_TAKEN"
    | "AI_UNAVAILABLE"
    | "INTERNAL_ERROR";

export interface ApiErrorPayload {
    code: ApiErrorCode;
    message: string;
    fields?: FieldError[];
}