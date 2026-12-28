import {
  ArrowLeft,
  FileCode2,
  GitBranch,
  ShieldCheck,
  Upload,
} from "lucide-react";
import { useEffect, useState } from "react";
import type { ChangeEvent, FormEvent } from "react";
import { Link, useNavigate, useParams, useSearchParams } from "react-router";
import {
  Badge,
  Button,
  Card,
  ErrorState,
  LoadingState,
} from "../components/ui";
import { useToast } from "../hooks/useToast";
import { ApiError, USE_MOCK_API } from "../lib/api";
import { TASKFLOW_EXPECTED_FILES } from "../mocks/dashboardMock";
import { fetchChallengeById, submitCodeZip } from "../services/challengeService";
import {
  fetchGitHubOAuthStatus,
  startGitHubOAuth,
} from "../services/githubService";
import type { GitHubConnectionStatus } from "../services/githubService";
import type { ChallengeDetail } from "../types/dashboard";

const MAX_ZIP_BYTES = 10 * 1024 * 1024; // 10 MB (matches backend application.properties)

export default function SubmissionWorkspacePage() {
  const { id = "" } = useParams();
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const { showToast } = useToast();

  const [challenge, setChallenge] = useState<ChallengeDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [reloadKey, setReloadKey] = useState(0);

  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  const [notes, setNotes] = useState("");
  const [submitError, setSubmitError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const [githubStatus, setGithubStatus] =
    useState<GitHubConnectionStatus | null>(null);
  const [githubState, setGithubState] = useState<
    "not_connected" | "connecting" | "connected" | "denied" | "failed"
  >("not_connected");
  const [githubError, setGithubError] = useState<string | null>(null);

  const handleRetry = () => {
    setLoading(true);
    setLoadError(null);
    setReloadKey((k) => k + 1);
  };

  useEffect(() => {
    let active = true;
    fetchChallengeById(id)
      .then((detail) => {
        if (!active) return;
        setChallenge(detail);
        setLoadError(null);
      })
      .catch(() => {
        if (!active) return;
        setLoadError("We could not load this challenge workspace.");
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [id, reloadKey]);

  useEffect(() => {
    let active = true;
    const callbackOutcome = searchParams.get("github");

    fetchGitHubOAuthStatus()
      .then((status) => {
        if (!active) return;
        setGithubStatus(status);
        if (status.connected && status.user) {
          setGithubState("connected");
          setGithubError(null);
        } else if (callbackOutcome === "denied") {
          setGithubState("denied");
          setGithubError("GitHub authorization was denied.");
        } else if (callbackOutcome === "error") {
          setGithubState("failed");
          setGithubError("GitHub authorization failed. Please try again.");
        } else if (callbackOutcome === "success") {
          setGithubState("failed");
          setGithubError(
            "GitHub authorization returned, but the backend did not confirm an active connection.",
          );
        } else {
          setGithubState("not_connected");
          setGithubError(null);
        }
      })
      .catch((err: unknown) => {
        if (!active) return;
        setGithubState("failed");
        setGithubError(
          err instanceof ApiError
            ? err.payload.message
            : "Could not check GitHub connection status.",
        );
      });

    return () => {
      active = false;
    };
  }, [searchParams]);

  const handleConnectGitHub = async () => {
    setGithubError(null);
    setGithubState("connecting");
    try {
      const result = await startGitHubOAuth(challenge?.id ?? id);
      window.location.assign(result.authorizationUrl);
    } catch (err) {
      setGithubState("failed");
      setGithubError(
        err instanceof ApiError
          ? err.payload.message
          : "Failed to start GitHub authorization.",
      );
    }
  };

  const handleFileChange = (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0] ?? null;
    setSubmitError(null);
    if (!file) {
      setSelectedFile(null);
      return;
    }
    if (!file.name.toLowerCase().endsWith(".zip")) {
      setSelectedFile(null);
      setSubmitError("Wrong file format. Please upload a .zip archive.");
      return;
    }
    if (file.size === 0) {
      setSelectedFile(null);
      setSubmitError("The selected ZIP file is empty.");
      return;
    }
    if (file.size > MAX_ZIP_BYTES) {
      setSelectedFile(null);
      setSubmitError("ZIP file is too large. Maximum allowed size is 10 MB.");
      return;
    }
    setSelectedFile(file);
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (submitting || !challenge) return;

    if (!selectedFile) {
      setSubmitError("Please select a .zip project archive before submitting.");
      return;
    }

    setSubmitError(null);
    setSubmitting(true);
    try {
      const run = await submitCodeZip(challenge.id, selectedFile);
      showToast("Project submitted for static analysis.", "success");
      navigate(
        run.status === "COMPLETED"
          ? `/results/${run.id}`
          : `/submissions/${run.id}/progress`,
      );
    } catch (err) {
      if (err instanceof ApiError) {
        setSubmitError(err.payload.message);
      } else {
        setSubmitError(
          "Upload failed. Your selection is kept — please try again.",
        );
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="flex flex-col gap-6">
      <div>
        <Link
          to={`/questions/${id}`}
          className="inline-flex items-center gap-1.5 text-sm font-bold text-secondary hover:underline"
        >
          <ArrowLeft className="h-4 w-4" aria-hidden="true" />
          <span>Back to challenge details</span>
        </Link>
      </div>

      {loading && <LoadingState message="Loading workspace..." />}

      {!loading && loadError && (
        <ErrorState description={loadError} onRetry={handleRetry} />
      )}

      {!loading && !loadError && challenge && (
        <>
          <div className="flex flex-col gap-2">
            <div className="flex flex-wrap items-center gap-2">
              {USE_MOCK_API && <Badge tone="practice">Mock data</Badge>}
              <Badge tone="neutral">
                {challenge.category === "SYSTEM_DESIGN" ? "Design" : "Fix-It"}
              </Badge>
              <Badge tone="info">No in-browser editor — work in your own IDE</Badge>
            </div>
            <h1 className="font-pixel text-3xl font-bold text-fg sm:text-4xl">
              Workspace: {challenge.title}
            </h1>
            <p className="text-sm text-muted">{challenge.instructions}</p>
          </div>

          <div className="grid grid-cols-1 gap-4 lg:grid-cols-5">
            {/* Left column: instructions + expected files */}
            <div className="flex flex-col gap-4 lg:col-span-3">
              <Card header="Expected project files">
                {challenge.category === "ARCHITECTURE" ? (
                  <ul className="flex flex-col gap-2.5">
                    {TASKFLOW_EXPECTED_FILES.map((file) => (
                      <li
                        key={file.path}
                        className="flex items-start gap-2.5 rounded-[3px] border-2 border-line-subtle bg-surface-alt/50 px-3 py-2"
                      >
                        <FileCode2
                          className="mt-0.5 h-4 w-4 shrink-0 text-secondary"
                          aria-hidden="true"
                        />
                        <div className="min-w-0">
                          <p className="break-all font-mono text-xs font-semibold text-fg">
                            {file.path}
                          </p>
                          <p className="text-xs text-muted">{file.note}</p>
                        </div>
                      </li>
                    ))}
                  </ul>
                ) : (
                  <p className="text-sm text-muted">
                    This is a System Design challenge. The interactive architecture
                    canvas submission will be connected in the next phase.
                  </p>
                )}
              </Card>

              <Card header="Static analysis notice">
                <div className="flex items-start gap-2.5 text-sm text-muted">
                  <ShieldCheck
                    className="mt-0.5 h-5 w-5 shrink-0 text-success"
                    aria-hidden="true"
                  />
                  <p className="leading-relaxed">
                    SoftCode parses your Java files and configuration statically. It
                    never executes submitted code and does not claim live runtime
                    performance from source code alone.
                  </p>
                </div>
              </Card>
            </div>

            {/* Right column: ZIP upload + GitHub placeholder */}
            <div className="flex flex-col gap-4 lg:col-span-2">
              <Card header="Submit ZIP archive">
                <form onSubmit={handleSubmit} className="flex flex-col gap-4">
                  {submitError && (
                    <div
                      role="alert"
                      className="rounded-[3px] border-2 border-danger bg-danger/15 px-3 py-2 text-xs font-semibold text-fg"
                    >
                      {submitError}
                    </div>
                  )}

                  <label className="flex cursor-pointer flex-col items-center gap-2 rounded-[3px] border-2 border-dashed border-line bg-surface-alt/60 px-4 py-6 text-center hover:bg-surface-alt">
                    <Upload className="h-6 w-6 text-primary" aria-hidden="true" />
                    <span className="text-sm font-bold text-fg">
                      {selectedFile ? selectedFile.name : "Choose a .zip file"}
                    </span>
                    <span className="text-xs text-muted">
                      {selectedFile
                        ? `${(selectedFile.size / 1024).toFixed(1)} KB selected`
                        : "Java Spring Boot project, max 10 MB"}
                    </span>
                    <input
                      type="file"
                      accept=".zip,application/zip"
                      onChange={handleFileChange}
                      className="sr-only"
                    />
                  </label>

                  <label className="flex flex-col gap-1.5 text-left">
                    <span className="text-sm font-bold text-fg">
                      Optional notes{" "}
                      <span className="text-xs font-normal text-muted">
                        (local only in Phase 1)
                      </span>
                    </span>
                    <textarea
                      rows={3}
                      placeholder="Summarize what you changed..."
                      value={notes}
                      onChange={(e) => setNotes(e.target.value)}
                      className="pixel-input w-full bg-surface px-3 py-2 text-sm text-fg placeholder:text-muted/80 focus-visible:outline-2 focus-visible:outline-primary"
                    />
                  </label>

                  <Button
                    type="submit"
                    variant="primary"
                    fullWidth
                    disabled={
                      submitting ||
                      !selectedFile ||
                      challenge.category === "SYSTEM_DESIGN"
                    }
                  >
                    {submitting ? "Uploading & analysing..." : "Submit project"}
                  </Button>
                </form>
              </Card>

              <Card header="GitHub repository">
                <div className="flex flex-col gap-3">
                  <div className="flex items-start gap-2.5 text-sm text-muted">
                    <GitBranch
                      className="mt-0.5 h-5 w-5 shrink-0 text-secondary"
                      aria-hidden="true"
                    />
                    <div className="flex flex-col gap-1 text-xs leading-relaxed">
                      {githubState === "connected" && githubStatus?.user ? (
                        <>
                          <div className="flex flex-wrap items-center gap-2">
                            <Badge tone="success">Connected</Badge>
                            <a
                              href={githubStatus.user.htmlUrl}
                              target="_blank"
                              rel="noreferrer"
                              className="font-bold text-secondary hover:underline"
                            >
                              @{githubStatus.user.login}
                            </a>
                          </div>
                          <p className="text-muted">
                            {githubStatus.persistenceNote}
                          </p>
                        </>
                      ) : githubState === "connecting" ? (
                        <p className="font-semibold text-fg">
                          Redirecting to GitHub for authorization...
                        </p>
                      ) : (
                        <>
                          <p>
                            Connect your GitHub account with OAuth to link
                            repositories. You can continue using ZIP upload
                            above at any time.
                          </p>
                          {githubStatus && !githubStatus.configured && (
                            <p className="text-xs text-muted">
                              OAuth credentials not configured yet (
                              {githubStatus.missingConfiguration.join(", ")}).
                            </p>
                          )}
                        </>
                      )}
                    </div>
                  </div>

                  {(githubState === "denied" || githubState === "failed") &&
                    githubError && (
                      <div
                        role="alert"
                        className="rounded-[3px] border-2 border-danger bg-danger/15 px-3 py-2 text-xs font-semibold text-fg"
                      >
                        {githubError}
                      </div>
                    )}

                  {githubState !== "connected" && (
                    <Button
                      type="button"
                      variant="secondary"
                      fullWidth
                      disabled={
                        githubState === "connecting" ||
                        (githubStatus !== null && !githubStatus.configured)
                      }
                      onClick={handleConnectGitHub}
                    >
                      {githubState === "connecting"
                        ? "Connecting to GitHub..."
                        : "Connect GitHub"}
                    </Button>
                  )}
                </div>
              </Card>
            </div>
          </div>
        </>
      )}
    </div>
  );
}
