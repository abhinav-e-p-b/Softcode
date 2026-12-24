import { AlertTriangle, Inbox, Loader2, RefreshCw } from "lucide-react";
import type { ReactNode } from "react";
import { Button } from "./Button";
import { Card } from "./Card";

export function LoadingState({ message = "Loading..." }: { message?: string }) {
    return (
        <Card className="items-center justify-center py-10 text-center">
            <div className="flex flex-col items-center gap-3">
                <Loader2 className="h-7 w-7 animate-spin text-secondary" aria-hidden="true" />
                <p className="text-sm font-semibold text-muted">{message}</p>
            </div>
        </Card>
    );
}

interface EmptyStateProps {
    title: string;
    description: string;
    action?: ReactNode;
}

export function EmptyState({ title, description, action }: EmptyStateProps) {
    return (
        <Card className="py-10 text-center">
            <div className="mx-auto flex max-w-md flex-col items-center gap-3">
                <div className="flex h-12 w-12 items-center justify-center rounded-[3px] border-2 border-line bg-surface-alt">
                    <Inbox className="h-6 w-6 text-muted" aria-hidden="true" />
                </div>
                <h3 className="font-pixel text-xl font-bold text-fg">{title}</h3>
                <p className="text-sm text-muted">{description}</p>
                {action && <div className="mt-2">{action}</div>}
            </div>
        </Card>
    );
}

interface ErrorStateProps {
    title?: string;
    description: string;
    onRetry?: () => void;
}

export function ErrorState({
    title = "Could not load data",
    description,
    onRetry,
}: ErrorStateProps) {
    return (
        <Card className="border-danger py-8 text-center">
            <div className="mx-auto flex max-w-md flex-col items-center gap-3" role="alert">
                <AlertTriangle className="h-7 w-7 text-danger" aria-hidden="true" />
                <h3 className="font-pixel text-xl font-bold text-fg">{title}</h3>
                <p className="text-sm text-muted">{description}</p>
                {onRetry && (
                    <Button variant="secondary" size="sm" onClick={onRetry} className="mt-1">
                        <RefreshCw className="h-4 w-4" aria-hidden="true" />
                        <span>Retry</span>
                    </Button>
                )}
            </div>
        </Card>
    );
}