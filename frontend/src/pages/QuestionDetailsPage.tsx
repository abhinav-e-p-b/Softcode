import {
  ArrowLeft,
  ArrowRight,
  CheckSquare,
  Download,
  ExternalLink,
  ShieldAlert,
} from "lucide-react";
import { useEffect, useState } from "react";
import { Link, useParams } from "react-router";
import {
  Badge,
  Button,
  Card,
  ErrorState,
  LoadingState,
} from "../components/ui";
import { USE_MOCK_API } from "../lib/api";
import { fetchChallengeById } from "../services/challengeService";
import type { ChallengeDetail, ChallengeDifficulty } from "../types/dashboard";

function difficultyTone(difficulty: ChallengeDifficulty) {
  if (difficulty === "EASY") return "success" as const;
  if (difficulty === "MEDIUM") return "warning" as const;
  return "danger" as const;
}

export default function QuestionDetailsPage() {
  const { id = "" } = useParams();
  const [challenge, setChallenge] = useState<ChallengeDetail | null>(null);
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
    fetchChallengeById(id)
      .then((detail) => {
        if (!active) return;
        setChallenge(detail);
        setError(null);
      })
      .catch(() => {
        if (!active) return;
        setError("We could not find or load this challenge.");
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [id, reloadKey]);

  return (
    <div className="flex flex-col gap-6">
      <div>
        <Link
          to="/questions"
          className="inline-flex items-center gap-1.5 text-sm font-bold text-secondary hover:underline"
        >
          <ArrowLeft className="h-4 w-4" aria-hidden="true" />
          <span>Back to catalogue</span>
        </Link>
      </div>

      {loading && <LoadingState message="Loading challenge details..." />}

      {!loading && error && (
        <ErrorState
          title="Challenge unavailable"
          description={error}
          onRetry={handleRetry}
        />
      )}

      {!loading && !error && challenge && (
        <>
          <div className="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
            <div>
              <div className="mb-2 flex flex-wrap items-center gap-2">
                {USE_MOCK_API && <Badge tone="practice">Mock data</Badge>}
                <Badge tone={difficultyTone(challenge.difficulty)}>
                  {challenge.difficulty}
                </Badge>
                <Badge tone="neutral">
                  {challenge.category === "SYSTEM_DESIGN" ? "Design" : "Fix-It"}
                </Badge>
                {challenge.category === "ARCHITECTURE" && (
                  <Badge tone="info">Java 21 · Spring Boot</Badge>
                )}
              </div>
              <h1 className="font-pixel text-3xl font-bold text-fg sm:text-4xl">
                {challenge.title}
              </h1>
            </div>

            <Link to={`/questions/${challenge.id}/workspace`} className="shrink-0">
              <Button variant="primary" size="md">
                <span>Start Challenge</span>
                <ArrowRight className="h-4 w-4" aria-hidden="true" />
              </Button>
            </Link>
          </div>

          <div className="grid grid-cols-1 gap-4 lg:grid-cols-3">
            <div className="flex flex-col gap-4 lg:col-span-2">
              <Card header="Problem overview">
                <p className="text-sm leading-relaxed text-fg">
                  {challenge.description}
                </p>
              </Card>

              <Card header="Instructions">
                <p className="text-sm leading-relaxed text-fg">
                  {challenge.instructions}
                </p>
              </Card>

              <Card header="Acceptance criteria">
                <ul className="flex flex-col gap-2.5 text-sm text-fg">
                  {challenge.acceptanceCriteria.map((criterion) => (
                    <li key={criterion} className="flex items-start gap-2.5">
                      <CheckSquare
                        className="mt-0.5 h-4 w-4 shrink-0 text-success"
                        aria-hidden="true"
                      />
                      <span>{criterion}</span>
                    </li>
                  ))}
                </ul>
              </Card>
            </div>

            <div className="flex flex-col gap-4">
              {challenge.starterUrl && (
                <Card header="Starter project">
                  <p className="text-sm text-muted">
                    Download the starter repository, fix the issue in your own IDE,
                    then upload a ZIP (max 10 MB) in the workspace.
                  </p>
                  {(() => {
                    const isPlaceholder = challenge.starterUrl!.includes("example.com");
                    const href = isPlaceholder
                      ? "/downloads/taskflow-starter.zip"
                      : challenge.starterUrl!;
                    return (
                      <a
                        href={href}
                        download={isPlaceholder ? "taskflow-starter.zip" : undefined}
                        target={isPlaceholder ? undefined : "_blank"}
                        rel={isPlaceholder ? undefined : "noreferrer"}
                        className="mt-4 inline-flex w-full"
                      >
                        <Button variant="secondary" size="sm" fullWidth>
                          <Download className="h-4 w-4" aria-hidden="true" />
                          <span>Get starter ZIP</span>
                          {!isPlaceholder && (
                            <ExternalLink className="h-3.5 w-3.5" aria-hidden="true" />
                          )}
                        </Button>
                      </a>
                    );
                  })()}
                </Card>
              )}

              <Card header="How analysis works">
                <div className="flex items-start gap-2.5 text-sm text-muted">
                  <ShieldAlert
                    className="mt-0.5 h-5 w-5 shrink-0 text-primary"
                    aria-hidden="true"
                  />
                  <p className="leading-relaxed">
                    SoftCode runs <strong>static analysis only</strong>. It inspects
                    Java source and config files and never executes your code or
                    claims live runtime performance.
                  </p>
                </div>
              </Card>
            </div>
          </div>
        </>
      )}
    </div>
  );
}
