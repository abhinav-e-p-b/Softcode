import { useEffect, useState } from "react";
import type { ReactNode } from "react";
import type { ThemePreference } from "../types/common";
import { ThemeContext } from "./theme-context";

const STORAGE_KEY = "softcode-theme";
const ORDER: ThemePreference[] = ["dark", "light", "system"];

function getInitialTheme(): ThemePreference {
    const saved = localStorage.getItem(STORAGE_KEY);
    if (saved === "light" || saved === "dark" || saved === "system") return saved;
    return "dark"; // DESIGN.md default
}

function getSystemIsDark(): boolean {
    return window.matchMedia("(prefers-color-scheme: dark)").matches;
}

export function ThemeProvider({ children }: { children: ReactNode }) {
    const [theme, setThemeState] = useState<ThemePreference>(getInitialTheme);
    const [systemDark, setSystemDark] = useState<boolean>(getSystemIsDark);

    const resolvedTheme: "light" | "dark" =
        theme === "system" ? (systemDark ? "dark" : "light") : theme;

    useEffect(() => {
        const mq = window.matchMedia("(prefers-color-scheme: dark)");
        const onChange = (e: MediaQueryListEvent) => setSystemDark(e.matches);
        mq.addEventListener("change", onChange);
        return () => mq.removeEventListener("change", onChange);
    }, []);

    useEffect(() => {
        document.documentElement.classList.toggle("dark", resolvedTheme === "dark");
        localStorage.setItem(STORAGE_KEY, theme);
    }, [theme, resolvedTheme]);

    const setTheme = (next: ThemePreference) => setThemeState(next);
    const cycleTheme = () => {
        const idx = ORDER.indexOf(theme);
        setThemeState(ORDER[(idx + 1) % ORDER.length]);
    };

    return (
        <ThemeContext.Provider value={{ theme, resolvedTheme, setTheme, cycleTheme }}>
            {children}
        </ThemeContext.Provider>
    );
}