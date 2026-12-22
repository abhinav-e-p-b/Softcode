import { X } from "lucide-react";
import { useEffect, useId } from "react";
import type { ReactNode } from "react";

export interface ModalProps {
    open: boolean;
    onClose: () => void;
    title: string;
    children: ReactNode;
    footer?: ReactNode;
}

export function Modal({ open, onClose, title, children, footer }: ModalProps) {
    const titleId = useId();

    useEffect(() => {
        if (!open) return;
        const onKeyDown = (e: KeyboardEvent) => {
            if (e.key === "Escape") onClose();
        };
        const prevOverflow = document.body.style.overflow;
        document.body.style.overflow = "hidden";
        window.addEventListener("keydown", onKeyDown);
        return () => {
            document.body.style.overflow = prevOverflow;
            window.removeEventListener("keydown", onKeyDown);
        };
    }, [open, onClose]);

    if (!open) return null;

    return (
        <div
            className="fixed inset-0 z-50 flex items-center justify-center bg-[#050818]/75 p-4"
            onClick={onClose}
        >
            <div
                role="dialog"
                aria-modal="true"
                aria-labelledby={titleId}
                className="pixel-card w-full max-w-lg bg-surface text-fg"
                onClick={(e) => e.stopPropagation()}
            >
                <div className="flex items-center justify-between gap-4 border-b-2 border-line-subtle px-5 py-3">
                    <h2 id={titleId} className="font-pixel text-xl font-bold">
                        {title}
                    </h2>
                    <button
                        type="button"
                        onClick={onClose}
                        aria-label="Close modal"
                        className="rounded-[3px] border-2 border-line p-1 text-fg hover:bg-surface-alt focus-visible:outline-2 focus-visible:outline-primary cursor-pointer"
                    >
                        <X className="h-4 w-4" aria-hidden="true" />
                    </button>
                </div>
                <div className="p-5 font-sans text-sm leading-relaxed">{children}</div>
                {footer && (
                    <div className="flex flex-wrap justify-end gap-2 border-t-2 border-line-subtle bg-surface-alt/50 px-5 py-3">
                        {footer}
                    </div>
                )}
            </div>
        </div>
    );
}