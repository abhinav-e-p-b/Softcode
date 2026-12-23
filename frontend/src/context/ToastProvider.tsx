import { useCallback, useRef, useState } from "react";
import type { ReactNode } from "react";
import { ToastViewport } from "../components/ui/Toast";
import { ToastContext } from "./toast-context";
import type { ToastItem, ToastTone } from "./toast-context";

export function ToastProvider({ children }: { children: ReactNode }) {
    const [toasts, setToasts] = useState<ToastItem[]>([]);
    const timers = useRef<Map<string, number>>(new Map());

    const dismissToast = useCallback((id: string) => {
        const timer = timers.current.get(id);
        if (timer) {
            window.clearTimeout(timer);
            timers.current.delete(id);
        }
        setToasts((prev) => prev.filter((t) => t.id !== id));
    }, []);

    const showToast = useCallback(
        (message: string, tone: ToastTone = "info") => {
            const id = crypto.randomUUID();
            setToasts((prev) => [...prev, { id, tone, message }]);
            const timer = window.setTimeout(() => dismissToast(id), 4000);
            timers.current.set(id, timer);
        },
        [dismissToast],
    );

    return (
        <ToastContext.Provider value={{ toasts, showToast, dismissToast }}>
            {children}
            <ToastViewport toasts={toasts} onDismiss={dismissToast} />
        </ToastContext.Provider>
    );
}