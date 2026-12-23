import type {
    ApiErrorPayload,
    AuthResponse,
    AuthUser,
    LoginRequest,
    RegisterRequest,
} from "../types/auth";

export class AuthApiError extends Error {
    status: number;
    payload: ApiErrorPayload;

    constructor(status: number, payload: ApiErrorPayload) {
        super(payload.message);
        this.name = "AuthApiError";
        this.status = status;
        this.payload = payload;
    }
}

export const TOKEN_STORAGE_KEY = "softcode-token";
const MOCK_USERS_KEY = "softcode-mock-users";

interface MockUserRecord extends AuthUser {
    password: string;
}

const SEEDED_USER: MockUserRecord = {
    id: "11111111-0000-4000-8000-000000000001",
    name: "Demo User",
    email: "demo@softcode.dev",
    password: "example-pass-123",
    role: "CANDIDATE",
};

function readMockUsers(): MockUserRecord[] {
    try {
        const raw = localStorage.getItem(MOCK_USERS_KEY);
        if (!raw) return [SEEDED_USER];
        const parsed = JSON.parse(raw) as MockUserRecord[];
        return parsed.length > 0 ? parsed : [SEEDED_USER];
    } catch {
        return [SEEDED_USER];
    }
}

function writeMockUsers(users: MockUserRecord[]) {
    localStorage.setItem(MOCK_USERS_KEY, JSON.stringify(users));
}

function makeMockAuthResponse(user: MockUserRecord): AuthResponse {
    const { id, name, email, role } = user;
    const expiresAt = new Date(Date.now() + 24 * 60 * 60 * 1000).toISOString();
    // Phase 1 mock token only (never use in production)
    const token = `mock.${id}.${Date.now()}`;
    return { token, expiresAt, user: { id, name, email, role } };
}

function delay(ms = 350) {
    return new Promise((resolve) => window.setTimeout(resolve, ms));
}

export async function login(req: LoginRequest): Promise<AuthResponse> {
    await delay();
    const email = req.email.trim().toLowerCase();
    const user = readMockUsers().find((u) => u.email.toLowerCase() === email);

    if (!user || user.password !== req.password) {
        throw new AuthApiError(401, {
            code: "UNAUTHORIZED",
            message: "Incorrect email or password.",
        });
    }

    return makeMockAuthResponse(user);
}

export async function register(req: RegisterRequest): Promise<AuthResponse> {
    await delay();
    const email = req.email.trim().toLowerCase();
    const users = readMockUsers();

    if (users.some((u) => u.email.toLowerCase() === email)) {
        throw new AuthApiError(409, {
            code: "EMAIL_TAKEN",
            message: "An account with this email already exists.",
            fields: [{ field: "email", message: "This email is already registered." }],
        });
    }

    const newUser: MockUserRecord = {
        id: crypto.randomUUID(),
        name: req.name.trim(),
        email,
        password: req.password,
        role: "CANDIDATE", // New accounts are always candidates
    };

    writeMockUsers([...users, newUser]);
    return makeMockAuthResponse(newUser);
}

export async function getCurrentUser(token: string): Promise<AuthUser> {
    await delay(150);
    const parts = token.split(".");
    if (parts.length !== 3 || parts[0] !== "mock") {
        throw new AuthApiError(401, {
            code: "UNAUTHORIZED",
            message: "Your session has expired. Please log in again.",
        });
    }
    const user = readMockUsers().find((u) => u.id === parts[1]);
    if (!user) {
        throw new AuthApiError(401, {
            code: "UNAUTHORIZED",
            message: "Your session has expired. Please log in again.",
        });
    }
    return { id: user.id, name: user.name, email: user.email, role: user.role };
}