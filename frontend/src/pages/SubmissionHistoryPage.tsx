import { ArrowLeft, ArrowRight, FileSearch } from "lucide-react";
import { useEffect, useState } from "react";
import { Link } from "react-router";
import {
  Badge,
  Button,
  Card,
  EmptyState,
  ErrorState,
  LoadingState,
} from "../components/ui";
import { useAuth } from "../hooks/useAuth";
import { USE_MOCK_API } from "../lib/api";
import { fetchAnalysisHistory } from "../services/analysisService";
import type {
  AnalysisRunStatus,
  AnalysisRunSummary,
  AnalysisType,
} from "../types/dashboard";

function formatDate(iso: string): string {
  return new Date(iso).toLocaleString(undefined, {
    month: "short",
    day: "numeric",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}

function statusBadge(status: AnalysisRunStatus) {
  if (status === "COMPLETED") return { text: "Completed", tone: "success" as const };
  if (status === "FAILED") return { text: "Failed", tone: "danger" as const };
  if (status === "RUNNING") return { text: "Analyzing", tone: "info" as const };
  return { text: "Queued", tone: "neutral" as const };
}

export default function SubmissionHistoryPage() {
  const { user } = useAuth();
  const userId = user?.id;
  const [runs, setRuns] = useState<AnalysisRunSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [reloadKey, setReloadKey] = useState(0);

  const [typeFilter, setTypeFilter] = useState<"ALL" | AnalysisType>("ALL");
  const [statusFilter, setStatusFilter] = useState<"ALL" | AnalysisRunStatus>("ALL");

  const handleRetry = () => {
    setLoading(true);
    setError(null);
    setReloadKey((k) => k + 1);
  };

  useEffect(() => {
    let active = true;
    fetchAnalysisHistory(userId)
      .then((items) => {
        if (!active) return;
        setRuns(items);
        setError(null);
      })
      .catch(() => {
        if (!active) return;
        setError("We could not load your submission history. Please retry.");
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [userId, reloadKey]);

  const filtered = runs.filter((run) => {
    if (typeFilter !== "ALL" && run.type !== typeFilter) return false;
    if (statusFilter !== "ALL" && run.status !== statusFilter) return false;
    return true;
  });

  return (
    <div className="flex flex-col gap-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <Link
          to="/dashboard"
          className="inline-flex items-center gap-1.5 text-sm font-bold text-secondary hover:underline"
        >
          <ArrowLeft className="h-4 w-4" aria-hidden="true" />
          <span>Back to dashboard</span>
        </Link>
        <Link to="/questions">
          <Button variant="primary" size="sm">
            <FileSearch className="h-4 w-4" aria-hidden="true" />
            <span>Browse questions</span>
          </Button>
        </Link>
      </div>

      <div className="flex flex-col gap-2">
        <div className="flex flex-wrap items-center gap-2">
          {USE_MOCK_API && <Badge tone="practice">Mock data</Badge>}
          <span className="text-xs font-semibold text-muted">
            Past reports remain unchanged for traceability
          </span>
        </div>
        <h1 className="font-pixel text-3xl font-bold text-fg sm:text-4xl">
          Submission history
        </h1>
        <p className="text-sm text-muted">
          Review previous analysis runs, check finding statuses, and reopen reports.
        </p>
      </div>

      {/* Filters */}
      <Card padding="sm">
        <div className="flex flex-wrap items-end justify-between gap-3">
          <div className="flex flex-wrap gap-3">
            <label className="flex flex-col gap-1 text-left">
              <span className="text-xs font-bold text-fg">Type</span>
              <select
                value={typeFilter}
                onChange={(e) => setTypeFilter(e.target.value as "ALL" | AnalysisType)}
                className="pixel-input bg-surface px-3 py-1.5 text-sm text-fg"
              >
                <option value="ALL">All types</option>
                <option value="CODE">Code (ZIP)</option>
                <option value="DESIGN">Design</option>
              </select>
            </label>

            <label className="flex flex-col gap-1 text-left">
              <span className="text-xs font-bold text-fg">Status</span>
              <select
                value={statusFilter}
                onChange={(e) =>
                  setStatusFilter(e.target.value as "ALL" | AnalysisRunStatus)
                }
                className="pixel-input bg-surface px-3 py-1.5 text-sm text-fg"
              >
                <option value="ALL">All statuses</option>
                <option value="COMPLETED">Completed</option>
                <option value="RUNNING">Analyzing</option>
                <option value="PENDING">Queued</option>
                <option value="FAILED">Failed</option>
              </select>
            </label>
          </div>

          <span className="text-xs font-semibold text-muted">
            Showing {filtered.length} of {runs.length} run(s)
          </span>
        </div>
      </Card>

      {loading && <LoadingState message="Loading submission history..." />}

      {!loading && error && (
        <ErrorState description={error} onRetry={handleRetry} />
      )}

      {!loading && !error && runs.length === 0 && (
        <EmptyState
          title="No submissions yet"
          description="Submit a Spring Boot project ZIP to see your analysis history and reports here."
          action={
            <Link to="/questions">
              <Button variant="primary" size="sm">
                Browse questions
              </Button>
            </Link>
          }
        />
      )}

      {!loading && !error && runs.length > 0 && filtered.length === 0 && (
        <EmptyState
          title="No matching submissions"
          description="No runs match the selected type or status filter."
          action={
            <Button
              variant="ghost"
              size="sm"
              onClick={() => {
                setTypeFilter("ALL");
                setStatusFilter("ALL");
              }}
            >
              Clear filters
            </Button>
          }
        />
      )}

      {!loading && !error && filtered.length > 0 && (
        <div className="flex flex-col gap-3">
          {filtered.map((run) => {
            const st = statusBadge(run.status);
            return (
              <Card key={run.id} padding="sm">
                <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                  <div className="flex min-w-0 flex-col gap-2">
                    <div className="flex flex-wrap items-center gap-2">
                      <h2 className="font-pixel text-xl font-bold text-fg">
                        {run.challengeTitle}
                      </h2>
                      <Badge tone="neutral">
                        {run.type === "CODE" ? "Code" : "Design"}
                      </Badge>
                      <Badge tone={st.tone}>{st.text}</Badge>
                    </div>

                    <div className="flex flex-wrap items-center gap-2 text-xs text-muted">
                      <span>{formatDate(run.startedAt)}</span>
                      <Badge status="detected">
                        {run.summary.pass} Detected
                      </Badge>
                      <Badge status="potential_concern">
                        {run.summary.concern} Potential concern
                      </Badge>
                      {run.summary.unknown > 0 && (
                        <Badge status="unknown">
                          {run.summary.unknown} Unknown
                        </Badge>
                      )}
                    </div>
                  </div>

                  <div className="shrink-0">
                    {run.status === "COMPLETED" ? (
                      <Link to={`/results/${run.id}`}>
                        <Button variant="secondary" size="sm">
                          <span>Open report</span>
                          <ArrowRight className="h-3.5 w-3.5" aria-hidden="true" />
                        </Button>
                      </Link>
                    ) : (
                      <Link to={`/questions/${run.challengeId}/workspace`}>
                        <Button variant="ghost" size="sm">
                          <span>Resubmit</span>
                          <ArrowRight className="h-3.5 w-3.5" aria-hidden="true" />
                        </Button>
                      </Link>
                    )}
                  </div>
                </div>
              </Card>
            );
          })}
        </div>
      )}
    </div>
  );
}
