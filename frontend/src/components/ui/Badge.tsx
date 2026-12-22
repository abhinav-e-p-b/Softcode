import {
    AlertOctagon,
    AlertTriangle,
    CheckCircle2,
    HelpCircle,
    MinusCircle,
} from "lucide-react";
import type { ReactNode } from "react";
import type { ResultStatus } from "../../types/common";

type BadgeTone =
    | "neutral"
    | "info"
    | "success"
    | "warning"
    | "danger"
    | "practice";

export interface BadgeProps {
    tone?: BadgeTone;
    status?: ResultStatus;
    icon?: ReactNode;
    children?: ReactNode;
    className?: string;
}

const statusConfig: Record<
    ResultStatus,
    { label: string; tone: BadgeTone; icon: ReactNode }
> = {
    detected: {
        label: "Detected",
        tone: "success",
        icon: <CheckCircle2 className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />,
    },
    not_detected: {
        label: "Not detected",
        tone: "neutral",
        icon: <MinusCircle className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />,
    },
    potential_concern: {
        label: "Potential concern",
        tone: "warning",
        icon: <AlertTriangle className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />,
    },
    unknown: {
        label: "Unknown",
        tone: "info",
        icon: <HelpCircle className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />,
    },
    contradictory: {
        label: "Contradictory",
        tone: "danger",
        icon: <AlertOctagon className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />,
    },
};

const toneClasses: Record<BadgeTone, string> = {
    neutral: "bg-surface-alt text-fg border-line",
    info: "bg-secondary/15 text-fg border-secondary",
    success: "bg-success/20 text-fg border-success",
    warning: "bg-primary/20 text-fg border-primary",
    danger: "bg-danger/20 text-fg border-danger",
    practice: "bg-primary text-[#111111] border-[#111111]",
};

export function Badge({
    tone = "neutral",
    status,
    icon,
    children,
    className = "",
}: BadgeProps) {
    const cfg = status ? statusConfig[status] : null;
    const resolvedTone = cfg ? cfg.tone : tone;
    const resolvedIcon = icon ?? cfg?.icon;
    const content = children ?? cfg?.label;

    return (
        <span
            className={[
                "inline-flex items-center gap-1.5 rounded-[3px] border-2 px-2 py-0.5",
                "font-sans text-xs font-bold whitespace-nowrap",
                toneClasses[resolvedTone],
                className,
            ].join(" ")}
        >
            {resolvedIcon}
            <span>{content}</span>
        </span>
    );
}