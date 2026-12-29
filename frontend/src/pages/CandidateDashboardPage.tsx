import {
  ArrowRight,
  CheckCircle2,
  Clock,
  Compass,
  FileSearch,
  History,
  ShieldCheck,
} from "lucide-react";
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
import { fetchDashboardData } from "../services/dashboardService";
import type {
  AnalysisRunStatus,
  AnalysisRunSummary,
  ChallengeDifficulty,
  DashboardData,
} from "../types/dashboard";

function formatDate(iso: string): string {
  return new Date(iso).toLocaleString(undefined, {
    month: "short",
    day: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}

function difficultyTone(difficulty: ChallengeDifficulty) {
  if (difficulty === "EASY") return "success" as const;
  if (difficulty === "MEDIUM") return "warning" as const;
  return "danger" as const;
}

function formatCategory(category: string) {
  return category === "SYSTEM_DESIGN" ? "System Design" : "Architecture";
}

function runStatusLabel(status: AnalysisRunStatus) {
  if (status === "COMPLETED") return { text: "Completed", tone: "success" as const };
  if (status === "FAILED") return { text: "Failed", tone: "danger" as const };
  if (status === "RUNNING") return { text: "Analyzing", tone: "info" as const };
  return { text: "Queued", tone: "neutral" as const };
}

function RunAction({ run }: { run: AnalysisRunSummary }) {
  if (run.status === "COMPLETED") {
    return (
      <Link to={`/results/${run.id}`}>
        <Button variant="secondary" size="sm">
          <span>Open report</span>
          <ArrowRight className="h-3.5 w-3.5" aria-hidden="true" />
        </Button>
      </Link>
    );
  }
  return (
    <Link to={`/submissions/${run.id}/progress`}>
      <Button variant="ghost" size="sm">
        <span>Track analysis</span>
        <ArrowRight className="h-3.5 w-3.5" aria-hidden="true" />
      </Button>
    </Link>
  );
}

export default function CandidateDashboardPage() {
  const { user } = useAuth();
  const userId = user?.id;
  const [data, setData] = useState<DashboardData | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [reloadKey, setReloadKey] = useState(0);

  const handleRetry = () => {
    setLoading(true);
    setError(null);
    setReloadKey((k) => k + 1);
  };

  useEffect(() => {
    let active = true;
    fetchDashboardData(userId)
      .then((result) => {
        if (!active) return;
        setData(result);
        setError(null);
      })
      .catch(() => {
        if (!active) return;
        setError(
          "We could not load your dashboard right now. Your saved work is safe — please retry.",
        );
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [userId, reloadKey]);

  const recentRuns = data?.recentRuns ?? [];
  const challenges = data?.challenges ?? [];

  const inProgressCount = recentRuns.filter(
    (r) => r.status === "PENDING" || r.status === "RUNNING",
  ).length;
  const completedCount = recentRuns.filter((r) => r.status === "COMPLETED").length;
  const totalChecks = recentRuns.reduce(
    (sum, r) => sum + r.summary.pass + r.summary.concern + r.summary.unknown,
    0,
  );

  return (
    <div className="flex flex-col gap-6">
      {/* Header */}
      <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <div className="mb-2 flex flex-wrap items-center gap-2">
            {USE_MOCK_API && <Badge tone="practice">Mock data</Badge>}
            <span className="text-xs font-semibold text-muted">
              {USE_MOCK_API
                ? "Phase 1 preview — rule results shown without overall score"
                : "Static rule results shown without overall score"}
            </span>
          </div>
          <h1 className="font-pixel text-3xl font-bold text-fg sm:text-4xl">
            Welcome back{user?.name ? `, ${user.name}` : ""}
          </h1>
          <p className="mt-1 text-sm text-muted">
            Pick a Spring Boot challenge, track static analysis, and review evidence reports.
          </p>
        </div>

        <div className="flex flex-wrap gap-2">
          <Link to="/questions">
            <Button variant="primary" size="sm">
              <Compass className="h-4 w-4" aria-hidden="true" />
              <span>Browse questions</span>
            </Button>
          </Link>
          <Link to="/history">
            <Button variant="ghost" size="sm">
              <History className="h-4 w-4" aria-hidden="true" />
              <span>History</span>
            </Button>
          </Link>
        </div>
      </div>

      {loading && <LoadingState message="Loading your dashboard..." />}

      {!loading && error && (
        <ErrorState description={error} onRetry={handleRetry} />
      )}

      {!loading && !error && data && (
        <>
          {/* Stat cards */}
          <section aria-label="Progress summary" className="grid grid-cols-1 gap-4 sm:grid-cols-3">
            <Card>
              <div className="flex items-center justify-between">
                <p className="text-xs font-bold uppercase tracking-wide text-muted">
                  In progress
                </p>
                <Clock className="h-5 w-5 text-secondary" aria-hidden="true" />
              </div>
              <p className="mt-2 font-pixel text-4xl font-bold text-fg">{inProgressCount}</p>
              <p className="mt-1 text-xs text-muted">Queued or currently analyzing</p>
            </Card>

            <Card>
              <div className="flex items-center justify-between">
                <p className="text-xs font-bold uppercase tracking-wide text-muted">
                  Completed
                </p>
                <CheckCircle2 className="h-5 w-5 text-success" aria-hidden="true" />
              </div>
              <p className="mt-2 font-pixel text-4xl font-bold text-fg">{completedCount}</p>
              <p className="mt-1 text-xs text-muted">Evidence reports ready to view</p>
            </Card>

            <Card>
              <div className="flex items-center justify-between">
                <p className="text-xs font-bold uppercase tracking-wide text-muted">
                  Rule checks run
                </p>
                <ShieldCheck className="h-5 w-5 text-primary" aria-hidden="true" />
              </div>
              <p className="mt-2 font-pixel text-4xl font-bold text-fg">{totalChecks}</p>
              <p className="mt-1 text-xs text-muted">Static checks across recent runs</p>
            </Card>
          </section>

          {/* Suggested questions */}
          <section aria-labelledby="suggested-heading" className="flex flex-col gap-3">
            <div className="flex items-center justify-between gap-2">
              <h2 id="suggested-heading" className="font-pixel text-2xl font-bold text-fg">
                Suggested challenges
              </h2>
              <Link
                to="/questions"
                className="text-sm font-bold text-secondary hover:underline"
              >
                View all
              </Link>
            </div>

            <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
              {challenges.map((challenge) => (
                <Card
                  key={challenge.id}
                  footer={
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-xs font-semibold text-muted">
                        {formatCategory(challenge.category)}
                      </span>
                      <Link to={`/questions/${challenge.id}`}>
                        <Button variant="secondary" size="sm">
                          <span>Open challenge</span>
                          <ArrowRight className="h-3.5 w-3.5" aria-hidden="true" />
                        </Button>
                      </Link>
                    </div>
                  }
                >
                  <div className="flex flex-wrap items-center gap-2">
                    <Badge tone={difficultyTone(challenge.difficulty)}>
                      {challenge.difficulty}
                    </Badge>
                    <Badge tone="neutral">
                      {challenge.category === "SYSTEM_DESIGN" ? "Design" : "Fix-It"}
                    </Badge>
                  </div>
                  <h3 className="mt-3 font-pixel text-xl font-bold text-fg">
                    {challenge.title}
                  </h3>
                  <p className="mt-1 text-sm text-muted">
                    {challenge.category === "SYSTEM_DESIGN"
                      ? "Design a service architecture and review scaling evidence."
                      : "Fix an architectural layering issue locally and inspect rule findings."}
                  </p>
                </Card>
              ))}
            </div>
          </section>

          {/* Recent activity */}
          <section aria-labelledby="activity-heading" className="flex flex-col gap-3">
            <div className="flex items-center justify-between gap-2">
              <h2 id="activity-heading" className="font-pixel text-2xl font-bold text-fg">
                Recent activity
              </h2>
              {recentRuns.length > 0 && (
                <Link
                  to="/history"
                  className="text-sm font-bold text-secondary hover:underline"
                >
                  All submissions
                </Link>
              )}
            </div>

            {recentRuns.length === 0 ? (
              <EmptyState
                title="No submissions yet"
                description="Start your first Spring Boot challenge to see static analysis progress and evidence-linked reports here."
                action={
                  <Link to="/questions">
                    <Button variant="primary" size="sm">
                      <FileSearch className="h-4 w-4" aria-hidden="true" />
                      <span>Browse questions</span>
                    </Button>
                  </Link>
                }
              />
            ) : (
              <div className="flex flex-col gap-3">
                {recentRuns.map((run) => {
                  const statusBadge = runStatusLabel(run.status);
                  return (
                    <Card key={run.id} padding="sm">
                      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                        <div className="flex min-w-0 flex-col gap-2">
                          <div className="flex flex-wrap items-center gap-2">
                            <h3 className="font-pixel text-lg font-bold text-fg">
                              {run.challengeTitle}
                            </h3>
                            <Badge tone="neutral">
                              {run.type === "CODE" ? "Code" : "Design"}
                            </Badge>
                            <Badge tone={statusBadge.tone}>{statusBadge.text}</Badge>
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
                          <RunAction run={run} />
                        </div>
                      </div>
                    </Card>
                  );
                })}
              </div>
            )}
          </section>
        </>
      )}
    </div>
  );
}