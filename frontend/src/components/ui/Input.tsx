import { useId } from "react";
import type { InputHTMLAttributes } from "react";

export interface InputProps extends InputHTMLAttributes<HTMLInputElement> {
    label?: string;
    helperText?: string;
    error?: string;
}

export function Input({
    label,
    helperText,
    error,
    id,
    className = "",
    ...props
}: InputProps) {
    const generatedId = useId();
    const inputId = id ?? generatedId;
    const messageId = `${inputId}-msg`;

    return (
        <div className="flex flex-col gap-1.5 text-left">
            {label && (
                <label htmlFor={inputId} className="font-sans text-sm font-bold text-fg">
                    {label}
                    {props.required && <span className="ml-1 text-danger" aria-hidden="true">*</span>}
                </label>
            )}
            <input
                id={inputId}
                aria-invalid={Boolean(error)}
                aria-describedby={error || helperText ? messageId : undefined}
                className={[
                    "pixel-input font-sans w-full bg-surface px-3 py-2 text-sm text-fg",
                    "placeholder:text-muted/80",
                    "focus-visible:outline-2 focus-visible:outline-offset-1 focus-visible:outline-primary",
                    "disabled:cursor-not-allowed disabled:opacity-60",
                    error ? "border-danger" : "border-line",
                    className,
                ].join(" ")}
                {...props}
            />
            {error ? (
                <p id={messageId} role="alert" className="text-xs font-semibold text-danger">
                    {error}
                </p>
            ) : helperText ? (
                <p id={messageId} className="text-xs text-muted">
                    {helperText}
                </p>
            ) : null}
        </div>
    );
}