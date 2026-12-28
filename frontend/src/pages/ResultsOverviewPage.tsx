import {
  AlertTriangle,
  ArrowLeft,
  ArrowRight,
  CheckCircle2,
  HelpCircle,
  Printer,
  ShieldAlert,
  Sparkles,
} from "lucide-react";
import { useEffect, useState } from "react";
import { Link, useParams } from "react-router";
import {
  Badge,
  Button,
  Card,
  EmptyState,
  ErrorState,
  LoadingState,
} from "../components/ui";
import { USE_MOCK_API } from "../lib/api";
import {
  fetchAnalysisFindings,
  fetchAnalysisRun,
} from "../services/analysisService";
import type { AnalysisRunResponse } from "../types/dashboard";
import type { Finding } from "../types/findings";
import {
  formatEvidenceLocation,
  mapFindingStatusToResultStatus,
} from "../types/findings";

function formatDate(iso: string | null): string {
  if (!iso) return "—";
  return new Date(iso).toLocaleString(undefined, {
    month: "short",
    day: "numeric",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}

function severityTone(severity: Finding["severity"]) {
  if (severity === "HIGH") return "danger" as const;
  if (severity === "MEDIUM") return "warning" as const;
  if (severity === "LOW") return "info" as const;
  return "neutral" as const;
}

export default function ResultsOverviewPage() {
  const { id = "" } = useParams();
  const [run, setRun] = useState<AnalysisRunResponse | null>(null);
  const [findings, setFindings] = useState<Finding[]>([]);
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
    Promise.all([fetchAnalysisRun(id), fetchAnalysisFindings(id)])
      .then(([runData, findingItems]) => {
        if (!active) return;
        setRun(runData);
        setFindings(findingItems);
        setError(null);
      })
      .catch(() => {
        if (!active) return;
        setError(
          "We could not load this analysis report. Make sure the run ID is valid and try again.",
        );
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [id, reloadKey]);

  const strengths = findings.filter((f) => f.status === "PASS");
  const concerns = findings.filter((f) => f.status === "CONCERN");
  const unknowns = findings.filter((f) => f.status === "UNKNOWN");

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

        {!loading && !error && run && (
          <Button
            variant="ghost"
            size="sm"
            onClick={() => window.print()}
            className="print:hidden"
          >
            <Printer className="h-4 w-4" aria-hidden="true" />
            <span>Export PDF</span>
          </Button>
        )}
      </div>

      {loading && <LoadingState message="Loading analysis report..." />}

      {!loading && error && (
        <ErrorState
          title="Report unavailable"
          description={error}
          onRetry={handleRetry}
        />
      )}

      {!loading && !error && run && (
        <>
          <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
            <div>
              <div className="mb-2 flex flex-wrap items-center gap-2">
                {USE_MOCK_API && <Badge tone="practice">Mock data</Badge>}
                <Badge tone="neutral">
                  {run.type === "CODE" ? "Code analysis" : "Design analysis"}
                </Badge>
                <Badge
                  tone={
                    run.status === "COMPLETED"
                      ? "success"
                      : run.status === "FAILED"
                        ? "danger"
                        : "info"
                  }
                >
                  {run.status === "COMPLETED"
                    ? "Completed"
                    : run.status === "FAILED"
                      ? "Failed"
                      : "In progress"}
                </Badge>
              </div>
              <h1 className="font-pixel text-3xl font-bold text-fg sm:text-4xl">
                Results overview
              </h1>
              <p className="mt-1 font-mono text-xs text-muted">
                Run ID: {run.id} · Completed {formatDate(run.completedAt)}
              </p>
            </div>

            <Link to={`/results/${run.id}/rules`} className="shrink-0 print:hidden">
              <Button variant="primary" size="sm">
                <span>Inspect all rules</span>
                <ArrowRight className="h-4 w-4" aria-hidden="true" />
              </Button>
            </Link>
          </div>

          {run.status === "FAILED" && (
            <ErrorState
              title="Analysis failed"
              description={
                run.failureMessage ??
                "Static analysis could not complete for this submission."
              }
            />
          )}

          {/* Honesty banner: static evidence only, no score yet */}
          <Card className="border-primary bg-primary/10">
            <div className="flex items-start gap-3 text-sm text-fg">
              <ShieldAlert
                className="mt-0.5 h-5 w-5 shrink-0 text-primary"
                aria-hidden="true"
              />
              <div className="flex flex-col gap-1">
                <p className="font-bold">Static evidence only (configured vs running)</p>
                <p className="text-xs leading-relaxed text-muted">
                  Findings are based on deterministic checks over inspected code,
                  configuration, or submitted design nodes. They do not prove live
                  runtime instance counts, throughput, or user capacity. No overall
                  score is shown while the scoring decision remains open.
                </p>
              </div>
            </div>
          </Card>

          {/* Status count cards */}
          <section
            aria-label="Finding summary counts"
            className="grid grid-cols-1 gap-4 sm:grid-cols-3"
          >
            <Card>
              <div className="flex items-center justify-between">
                <Badge status="detected" />
                <CheckCircle2 className="h-5 w-5 text-success" aria-hidden="true" />
              </div>
              <p className="mt-3 font-pixel text-4xl font-bold text-fg">
                {strengths.length}
              </p>
              <p className="mt-1 text-xs text-muted">
                Required structural evidence matched
              </p>
            </Card>

            <Card>
              <div className="flex items-center justify-between">
                <Badge status="potential_concern" />
                <AlertTriangle className="h-5 w-5 text-primary" aria-hidden="true" />
              </div>
              <p className="mt-3 font-pixel text-4xl font-bold text-fg">
                {concerns.length}
              </p>
              <p className="mt-1 text-xs text-muted">
                Known pattern or layering risk found
              </p>
            </Card>

            <Card>
              <div className="flex items-center justify-between">
                <Badge status="unknown" />
                <HelpCircle className="h-5 w-5 text-secondary" aria-hidden="true" />
              </div>
              <p className="mt-3 font-pixel text-4xl font-bold text-fg">
                {unknowns.length}
              </p>
              <p className="mt-1 text-xs text-muted">
                Insufficient evidence in inspected files
              </p>
            </Card>
          </section>

          {findings.length === 0 ? (
            <EmptyState
              title="No findings available"
              description="No deterministic rule results were returned for this run yet."
            />
          ) : (
            <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
              {/* Concerns first so candidates see issues immediately */}
              <Card header={`Concerns (${concerns.length})`}>
                {concerns.length === 0 ? (
                  <p className="text-sm text-muted">
                    No concerns reported by the active rules for this run.
                  </p>
                ) : (
                  <ul className="flex flex-col gap-3">
                    {concerns.map((f) => (
                      <li
                        key={f.id}
                        className="rounded-[3px] border-2 border-primary/70 bg-surface-alt/50 p-3"
                      >
                        <div className="flex flex-wrap items-center gap-2">
                          <span className="font-mono text-xs font-bold text-fg">
                            {f.ruleId}
                          </span>
                          <Badge status={mapFindingStatusToResultStatus(f.status)} />
                          <Badge tone={severityTone(f.severity)}>{f.severity}</Badge>
                        </div>
                        <p className="mt-2 text-sm font-bold text-fg">{f.title}</p>
                        <p className="mt-1 text-xs text-muted">{f.message}</p>
                        {f.evidence[0] && (
                          <p className="mt-2 break-all font-mono text-[11px] text-secondary">
                            {formatEvidenceLocation(f.evidence[0])}
                          </p>
                        )}
                      </li>
                    ))}
                  </ul>
                )}
              </Card>

              <Card header={`Strengths / Detected (${strengths.length})`}>
                {strengths.length === 0 ? (
                  <p className="text-sm text-muted">
                    No passing checks recorded in this run.
                  </p>
                ) : (
                  <ul className="flex flex-col gap-3">
                    {strengths.map((f) => (
                      <li
                        key={f.id}
                        className="rounded-[3px] border-2 border-line-subtle bg-surface-alt/50 p-3"
                      >
                        <div className="flex flex-wrap items-center gap-2">
                          <span className="font-mono text-xs font-bold text-fg">
                            {f.ruleId}
                          </span>
                          <Badge status={mapFindingStatusToResultStatus(f.status)} />
                        </div>
                        <p className="mt-2 text-sm font-bold text-fg">{f.title}</p>
                        <p className="mt-1 text-xs text-muted">{f.message}</p>
                      </li>
                    ))}
                  </ul>
                )}
              </Card>
            </div>
          )}

          {unknowns.length > 0 && (
            <Card header={`Unknown / Insufficient evidence (${unknowns.length})`}>
              <ul className="flex flex-col gap-3">
                {unknowns.map((f) => (
                  <li
                    key={f.id}
                    className="rounded-[3px] border-2 border-secondary/70 bg-surface-alt/50 p-3"
                  >
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="font-mono text-xs font-bold text-fg">
                        {f.ruleId}
                      </span>
                      <Badge status="unknown" />
                    </div>
                    <p className="mt-2 text-sm font-bold text-fg">{f.title}</p>
                    <p className="mt-1 text-xs text-muted">{f.message}</p>
                  </li>
                ))}
              </ul>
            </Card>
          )}

          {/* Separate note pointing to advisory AI explanations in Rule Evaluation */}
          <Card header="AI explanations & next steps" className="print:hidden">
            <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
              <div className="flex items-start gap-2.5 text-sm text-muted">
                <Sparkles
                  className="mt-0.5 h-5 w-5 shrink-0 text-secondary"
                  aria-hidden="true"
                />
                <p className="text-xs leading-relaxed">
                  Open <strong>Rule evaluation</strong> to expand each finding, inspect
                  exact file/line evidence, and request an{" "}
                  <strong>advisory AI interpretation</strong> (kept strictly separate
                  from deterministic rule results).
                </p>
              </div>
              <div className="flex flex-wrap gap-2 shrink-0">
                <Link to={`/results/${run.id}/rules`}>
                  <Button variant="secondary" size="sm">
                    Rule evaluation
                  </Button>
                </Link>
                <Link to={`/results/${run.id}/architecture`}>
                  <Button variant="ghost" size="sm">
                    Architecture
                  </Button>
                </Link>
                <Link to={`/results/${run.id}/recommendations`}>
                  <Button variant="ghost" size="sm">
                    Recommendations
                  </Button>
                </Link>
              </div>
            </div>
          </Card>
        </>
      )}
    </div>
  );
}
