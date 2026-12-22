import type { ButtonHTMLAttributes } from "react";

type ButtonVariant = "primary" | "secondary" | "ghost" | "danger" | "success";
type ButtonSize = "sm" | "md" | "lg";

export interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
    variant?: ButtonVariant;
    size?: ButtonSize;
    fullWidth?: boolean;
}

const variantClasses: Record<ButtonVariant, string> = {
    primary:
        "bg-primary text-primary-fg border-[#111111] border-b-4 border-b-primary-edge hover:brightness-105",
    secondary:
        "bg-secondary text-secondary-fg border-[#0c4a6e] border-b-4 border-b-secondary-edge hover:brightness-105",
    ghost:
        "bg-surface text-fg border-line border-b-4 border-b-line hover:bg-surface-alt",
    danger:
        "bg-danger text-white border-[#7f1d1d] border-b-4 border-b-danger-edge hover:brightness-105",
    success:
        "bg-success text-[#111111] border-[#365314] border-b-4 border-b-success-edge hover:brightness-105",
};

const sizeClasses: Record<ButtonSize, string> = {
    sm: "px-3 py-1.5 text-sm",
    md: "px-4 py-2 text-base",
    lg: "px-6 py-3 text-lg",
};

export function Button({
    variant = "primary",
    size = "md",
    fullWidth = false,
    type = "button",
    className = "",
    disabled,
    children,
    ...props
}: ButtonProps) {
    return (
        <button
            type={type}
            disabled={disabled}
            className={[
                "font-pixel inline-flex items-center justify-center gap-2 rounded-[3px] border-2 font-semibold",
                "cursor-pointer select-none transition-transform duration-75",
                "active:translate-y-[2px] active:border-b-2",
                "focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary",
                "disabled:cursor-not-allowed disabled:opacity-50 disabled:active:translate-y-0 disabled:active:border-b-4",
                variantClasses[variant],
                sizeClasses[size],
                fullWidth ? "w-full" : "",
                className,
            ].join(" ")}
            {...props}
        >
            {children}
        </button>
    );
}