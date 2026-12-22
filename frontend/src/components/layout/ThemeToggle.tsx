import { Monitor, Moon, Sun } from "lucide-react";
import { useTheme } from "../../hooks/useTheme";

export function ThemeToggle() {
    const { theme, cycleTheme } = useTheme();
    const label =
        theme === "dark" ? "Dark" : theme === "light" ? "Light" : "System";

    return (
        <button
            type="button"
            onClick={cycleTheme}
            title={`Theme: ${label} (click to switch)`}
            aria-label={`Switch theme, current: ${label}`}
            className="pixel-input inline-flex items-center gap-1.5 bg-surface px-2.5 py-1.5 text-xs font-bold text-fg hover:bg-surface-alt focus-visible:outline-2 focus-visible:outline-primary cursor-pointer"
        >
            {theme === "dark" && <Moon className="h-4 w-4 text-primary" aria-hidden="true" />}
            {theme === "light" && <Sun className="h-4 w-4 text-primary-edge" aria-hidden="true" />}
            {theme === "system" && <Monitor className="h-4 w-4 text-secondary" aria-hidden="true" />}
            <span className="hidden sm:inline">{label}</span>
        </button>
    );
}