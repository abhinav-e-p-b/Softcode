export type Role = "visitor" | "candidate" | "admin";

export type ThemePreference = "light" | "dark" | "system";

export type ResultStatus =
    | "detected"
    | "not_detected"
    | "potential_concern"
    | "unknown"
    | "contradictory";