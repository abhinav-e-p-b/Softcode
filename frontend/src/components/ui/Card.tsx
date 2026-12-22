import type { HTMLAttributes, ReactNode } from "react";

export interface CardProps extends HTMLAttributes<HTMLDivElement> {
    header?: ReactNode;
    footer?: ReactNode;
    padding?: "none" | "sm" | "md" | "lg";
}

const padClasses = {
    none: "p-0",
    sm: "p-3",
    md: "p-5",
    lg: "p-6 sm:p-8",
};

export function Card({
    header,
    footer,
    padding = "md",
    className = "",
    children,
    ...props
}: CardProps) {
    return (
        <div
            className={`pixel-card bg-surface text-fg flex flex-col ${className}`}
            {...props}
        >
            {header && (
                <div className="border-b-2 border-line-subtle px-5 py-3 font-pixel text-lg font-semibold">
                    {header}
                </div>
            )}
            <div className={padClasses[padding]}>{children}</div>
            {footer && (
                <div className="mt-auto border-t-2 border-line-subtle bg-surface-alt/50 px-5 py-3">
                    {footer}
                </div>
            )}
        </div>
    );
}