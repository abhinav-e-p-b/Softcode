import {
  ArrowLeft,
  ArrowRight,
  ChevronDown,
  ChevronRight,
  FileCode2,
  Loader2,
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
import { ApiError, USE_MOCK_API } from "../lib/api";
import {
  fetchAnalysisFindings,
  fetchFindingExplanation,
} from "../services/analysisService";
import type {
  BackendFindingStatus,
  ExplanationResponse,
  Finding,
} from "../types/findings";
import {
  formatEvidenceLocation,
  mapFindingStatusToResultStatus,
} from "../types/findings";

type StatusFilter = "ALL" | BackendFindingStatus;

function severityTone(severity: Finding["severity"]) {
  if (severity === "HIGH") return "danger" as const;
  if (severity === "MEDIUM") return "warning" as const;
  if (severity === "LOW") return "info" as const;
  return "neutral" as const;
}

export default function RuleEvaluationPage() {
  const { id = "" } = useParams();
  const [findings, setFindings] = useState<Finding[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [reloadKey, setReloadKey] = useState(0);

  const [filter, setFilter] = useState<StatusFilter>("ALL");
  const [expanded, setExpanded] = useState<Record<string, boolean>>({});
  const [explanations, setExplanations] = useState<
    Record<string, ExplanationResponse>
  >({});
  const [explainLoading, setExplainLoading] = useState<Record<string, boolean>>(
    {},
  );
  const [explainError, setExplainError] = useState<Record<string, string>>({});

  const handleRetry = () => {
    setLoading(true);
    setError(null);
    setReloadKey((k) => k + 1);
  };

  useEffect(() => {
    let active = true;
    fetchAnalysisFindings(id)
      .then((items) => {
        if (!active) return;
        setFindings(items);
        setError(null);
        // Auto-expand concern findings so the primary issue is immediately readable
        const autoExpanded: Record<string, boolean> = {};
        items.forEach((f) => {
          if (f.status === "CONCERN") autoExpanded[f.id] = true;
        });
        setExpanded(autoExpanded);
      })
      .catch(() => {
        if (!active) return;
        setError("We could not load rule findings for this run.");
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [id, reloadKey]);

  const toggleRow = (findingId: string) => {
    setExpanded((prev) => ({ ...prev, [findingId]: !prev[findingId] }));
  };

  const handleExplain = async (findingId: string) => {
    if (explainLoading[findingId]) return;
    setExplainLoading((prev) => ({ ...prev, [findingId]: true }));
    setExplainError((prev) => {
      const next = { ...prev };
      delete next[findingId];
      return next;
    });

    try {
      const res = await fetchFindingExplanation(id, findingId);
      setExplanations((prev) => ({ ...prev, [findingId]: res }));
    } catch (err) {
      const message =
        err instanceof ApiError
          ? err.payload.message
          : "AI explanation is temporarily unavailable. Deterministic rule results above are unaffected.";
      setExplainError((prev) => ({ ...prev, [findingId]: message }));
    } finally {
      setExplainLoading((prev) => ({ ...prev, [findingId]: false }));
    }
  };

  const filtered =
    filter === "ALL" ? findings : findings.filter((f) => f.status === filter);

  const filterButtons: { value: StatusFilter; label: string; count: number }[] = [
    { value: "ALL", label: "All", count: findings.length },
    {
      value: "PASS",
      label: "Detected",
      count: findings.filter((f) => f.status === "PASS").length,
    },
    {
      value: "CONCERN",
      label: "Potential concern",
      count: findings.filter((f) => f.status === "CONCERN").length,
    },
    {
      value: "UNKNOWN",
      label: "Unknown",
      count: findings.filter((f) => f.status === "UNKNOWN").length,
    },
  ];

  return (
    <div className="flex flex-col gap-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <Link
          to={`/results/${id}`}
          className="inline-flex items-center gap-1.5 text-sm font-bold text-secondary hover:underline"
        >
          <ArrowLeft className="h-4 w-4" aria-hidden="true" />
          <span>Back to results overview</span>
        </Link>
        <Link to={`/results/${id}/recommendations`}>
          <Button variant="ghost" size="sm">
            <span>Recommendations</span>
            <ArrowRight className="h-4 w-4" aria-hidden="true" />
          </Button>
        </Link>
      </div>

      <div className="flex flex-col gap-2">
        <div className="flex flex-wrap items-center gap-2">
          {USE_MOCK_API && <Badge tone="practice">Mock data</Badge>}
          <span className="text-xs font-semibold text-muted">
            Deterministic static rule results (internal rule definitions hidden)
          </span>
        </div>
        <h1 className="font-pixel text-3xl font-bold text-fg sm:text-4xl">
          Rule evaluation
        </h1>
        <p className="text-sm text-muted">
          Filter findings by status and expand any check to view source evidence and
          optional advisory AI interpretation.
        </p>
      </div>

      {loading && <LoadingState message="Loading rule evaluation..." />}

      {!loading && error && (
        <ErrorState description={error} onRetry={handleRetry} />
      )}

      {!loading && !error && (
        <>
          {/* Filter bar */}
          <div className="flex flex-wrap gap-2" role="group" aria-label="Filter by result status">
            {filterButtons.map((btn) => (
              <Button
                key={btn.value}
                variant={filter === btn.value ? "primary" : "ghost"}
                size="sm"
                onClick={() => setFilter(btn.value)}
              >
                <span>{btn.label}</span>
                <span className="rounded-[2px] border border-current px-1.5 py-0 text-xs">
                  {btn.count}
                </span>
              </Button>
            ))}
          </div>

          {filtered.length === 0 ? (
            <EmptyState
              title="No matching findings"
              description="No rule results match the selected status filter."
              action={
                <Button variant="primary" size="sm" onClick={() => setFilter("ALL")}>
                  Show all findings
                </Button>
              }
            />
          ) : (
            <div className="flex flex-col gap-3">
              {filtered.map((finding) => {
                const isOpen = Boolean(expanded[finding.id]);
                const ai = explanations[finding.id];
                const aiBusy = Boolean(explainLoading[finding.id]);
                const aiErr = explainError[finding.id];

                return (
                  <Card key={finding.id} padding="none">
                    <button
                      type="button"
                      onClick={() => toggleRow(finding.id)}
                      aria-expanded={isOpen}
                      className="flex w-full cursor-pointer items-start justify-between gap-3 px-5 py-4 text-left hover:bg-surface-alt/40 focus-visible:outline-2 focus-visible:outline-primary"
                    >
                      <div className="flex min-w-0 flex-col gap-2">
                        <div className="flex flex-wrap items-center gap-2">
                          <span className="font-mono text-xs font-bold text-fg">
                            {finding.ruleId}
                          </span>
                          <Badge
                            status={mapFindingStatusToResultStatus(finding.status)}
                          />
                          <Badge tone={severityTone(finding.severity)}>
                            {finding.severity}
                          </Badge>
                          <Badge tone="neutral">{finding.certainty}</Badge>
                        </div>
                        <h2 className="font-pixel text-xl font-bold text-fg">
                          {finding.title}
                        </h2>
                      </div>
                      <span className="mt-1 shrink-0 text-muted" aria-hidden="true">
                        {isOpen ? (
                          <ChevronDown className="h-5 w-5" />
                        ) : (
                          <ChevronRight className="h-5 w-5" />
                        )}
                      </span>
                    </button>

                    {isOpen && (
                      <div className="flex flex-col gap-4 border-t-2 border-line-subtle bg-surface-alt/30 px-5 py-4 text-sm">
                        <div>
                          <p className="text-xs font-bold uppercase tracking-wide text-muted">
                            Deterministic finding
                          </p>
                          <p className="mt-1 text-fg">{finding.message}</p>
                        </div>

                        <div>
                          <p className="text-xs font-bold uppercase tracking-wide text-muted">
                            Evidence
                          </p>
                          {finding.evidence.length === 0 ? (
                            <p className="mt-1 text-xs text-muted">
                              No direct file, line, or node violations were attached to
                              this check.
                            </p>
                          ) : (
                            <ul className="mt-2 flex flex-col gap-2">
                              {finding.evidence.map((ev, idx) => (
                                <li
                                  key={`${finding.id}-ev-${idx}`}
                                  className="flex items-start gap-2.5 rounded-[3px] border-2 border-line-subtle bg-surface px-3 py-2"
                                >
                                  <FileCode2
                                    className="mt-0.5 h-4 w-4 shrink-0 text-secondary"
                                    aria-hidden="true"
                                  />
                                  <div className="min-w-0">
                                    <p className="break-all font-mono text-xs font-semibold text-fg">
                                      {formatEvidenceLocation(ev)}
                                    </p>
                                    {ev.detail && (
                                      <p className="mt-0.5 text-xs text-muted">
                                        {ev.detail}
                                      </p>
                                    )}
                                  </div>
                                </li>
                              ))}
                            </ul>
                          )}
                        </div>

                        {/* Separate advisory AI interpretation panel */}
                        <div className="rounded-[3px] border-2 border-secondary/60 bg-surface p-4">
                          <div className="flex flex-wrap items-center justify-between gap-2">
                            <div className="flex flex-wrap items-center gap-2">
                              <Sparkles
                                className="h-4 w-4 text-secondary"
                                aria-hidden="true"
                              />
                              <span className="text-xs font-bold uppercase tracking-wide text-fg">
                                AI interpretation (advisory only)
                              </span>
                              {ai && (
                                <Badge tone={ai.source === "AI" ? "info" : "practice"}>
                                  {ai.source === "AI" ? "AI" : "Stub reply"}
                                </Badge>
                              )}
                            </div>

                            {!ai && (
                              <Button
                                variant="secondary"
                                size="sm"
                                disabled={aiBusy}
                                onClick={() => void handleExplain(finding.id)}
                              >
                                {aiBusy ? (
                                  <>
                                    <Loader2
                                      className="h-3.5 w-3.5 animate-spin"
                                      aria-hidden="true"
                                    />
                                    <span>Explaining...</span>
                                  </>
                                ) : (
                                  <span>Explain finding</span>
                                )}
                              </Button>
                            )}
                          </div>

                          {aiErr && (
                            <p role="alert" className="mt-2 text-xs font-semibold text-danger">
                              {aiErr}
                            </p>
                          )}

                          {ai ? (
                            <div className="mt-3 flex flex-col gap-2 text-xs leading-relaxed">
                              <p className="text-fg">{ai.explanation}</p>
                              <p className="rounded-[3px] border-2 border-line-subtle bg-surface-alt/60 px-3 py-2 text-fg">
                                <strong>How to improve:</strong> {ai.recommendation}
                              </p>
                              <p className="text-[11px] text-muted">
                                Advisory explanation only — does not replace the
                                deterministic rule status above.
                              </p>
                            </div>
                          ) : (
                            !aiErr && (
                              <p className="mt-2 text-xs text-muted">
                                Click <strong>Explain finding</strong> to load a
                                beginner-friendly explanation without changing the rule
                                result.
                              </p>
                            )
                          )}
                        </div>
                      </div>
                    )}
                  </Card>
                );
              })}
            </div>
          )}
        </>
      )}
    </div>
  );
}
