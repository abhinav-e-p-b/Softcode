import { AlertCircle, CheckCircle2, Info, X } from "lucide-react";
import type { ReactNode } from "react";
import type { ToastItem, ToastTone } from "../../context/toast-context";

const toneStyles: Record<ToastTone, { border: string; icon: ReactNode }> = {
    success: {
        border: "border-success",
        icon: <CheckCircle2 className="h-4 w-4 shrink-0 text-success" aria-hidden="true" />,
    },
    error: {
        border: "border-danger",
        icon: <AlertCircle className="h-4 w-4 shrink-0 text-danger" aria-hidden="true" />,
    },
    info: {
        border: "border-secondary",
        icon: <Info className="h-4 w-4 shrink-0 text-secondary" aria-hidden="true" />,
    },
};

interface ToastViewportProps {
    toasts: ToastItem[];
    onDismiss: (id: string) => void;
}

export function ToastViewport({ toasts, onDismiss }: ToastViewportProps) {
    if (toasts.length === 0) return null;

    return (
        <div
            aria-live="polite"
            className="fixed right-4 bottom-4 z-50 flex w-[min(22rem,calc(100vw-2rem))] flex-col gap-2"
        >
            {toasts.map((toast) => {
                const style = toneStyles[toast.tone];
                return (
                    <div
                        key={toast.id}
                        role={toast.tone === "error" ? "alert" : "status"}
                        className={`pixel-card flex items-start gap-2.5 bg-surface px-3.5 py-3 text-sm text-fg ${style.border}`}
                    >
                        {style.icon}
                        <p className="flex-1 leading-snug">{toast.message}</p>
                        <button
                            type="button"
                            onClick={() => onDismiss(toast.id)}
                            aria-label="Dismiss notification"
                            className="rounded-[2px] p-0.5 text-muted hover:bg-surface-alt hover:text-fg cursor-pointer"
                        >
                            <X className="h-4 w-4" aria-hidden="true" />
                        </button>
                    </div>
                );
            })}
        </div>
    );
}