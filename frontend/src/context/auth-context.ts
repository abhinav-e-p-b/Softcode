import { createContext } from "react";
import type { AuthUser, LoginRequest, RegisterRequest } from "../types/auth";

export interface AuthContextValue {
    user: AuthUser | null;
    token: string | null;
    loading: boolean;
    login: (req: LoginRequest) => Promise<AuthUser>;
    register: (req: RegisterRequest) => Promise<AuthUser>;
    logout: () => void;
}

export const AuthContext = createContext<AuthContextValue | undefined>(undefined);