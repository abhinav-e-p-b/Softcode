import { createContext } from "react";

export type ToastTone = "success" | "error" | "info";

export interface ToastItem {
    id: string;
    tone: ToastTone;
    message: string;
}

export interface ToastContextValue {
    toasts: ToastItem[];
    showToast: (message: string, tone?: ToastTone) => void;
    dismissToast: (id: string) => void;
}

export const ToastContext = createContext<ToastContextValue | undefined>(undefined);