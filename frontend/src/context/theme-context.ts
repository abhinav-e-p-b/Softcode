import { createContext } from "react";
import type { ThemePreference } from "../types/common";

export interface ThemeContextValue {
    theme: ThemePreference;
    resolvedTheme: "light" | "dark";
    setTheme: (theme: ThemePreference) => void;
    cycleTheme: () => void;
}

export const ThemeContext = createContext<ThemeContextValue | undefined>(undefined);