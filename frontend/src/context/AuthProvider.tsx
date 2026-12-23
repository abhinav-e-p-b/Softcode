import { useEffect, useState } from "react";
import type { ReactNode } from "react";
import {
    getCurrentUser,
    login as loginApi,
    register as registerApi,
    TOKEN_STORAGE_KEY,
} from "../services/authService";
import type { AuthUser, LoginRequest, RegisterRequest } from "../types/auth";
import { AuthContext } from "./auth-context";

export function AuthProvider({ children }: { children: ReactNode }) {
    const [token, setToken] = useState<string | null>(() =>
        localStorage.getItem(TOKEN_STORAGE_KEY),
    );
    const [user, setUser] = useState<AuthUser | null>(null);
    const [loading, setLoading] = useState<boolean>(() =>
        Boolean(localStorage.getItem(TOKEN_STORAGE_KEY)),
    );

    useEffect(() => {
        const saved = localStorage.getItem(TOKEN_STORAGE_KEY);
        if (!saved) return;

        let active = true;
        getCurrentUser(saved)
            .then((me) => {
                if (!active) return;
                setUser(me);
                setToken(saved);
            })
            .catch(() => {
                if (!active) return;
                localStorage.removeItem(TOKEN_STORAGE_KEY);
                setToken(null);
                setUser(null);
            })
            .finally(() => {
                if (active) setLoading(false);
            });

        return () => {
            active = false;
        };
    }, []);

    const login = async (req: LoginRequest) => {
        const res = await loginApi(req);
        localStorage.setItem(TOKEN_STORAGE_KEY, res.token);
        setToken(res.token);
        setUser(res.user);
        return res.user;
    };

    const register = async (req: RegisterRequest) => {
        const res = await registerApi(req);
        localStorage.setItem(TOKEN_STORAGE_KEY, res.token);
        setToken(res.token);
        setUser(res.user);
        return res.user;
    };

    const logout = () => {
        localStorage.removeItem(TOKEN_STORAGE_KEY);
        setToken(null);
        setUser(null);
    };

    return (
        <AuthContext.Provider value={{ user, token, loading, login, register, logout }}>
            {children}
        </AuthContext.Provider>
    );
}