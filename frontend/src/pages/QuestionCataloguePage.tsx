import { ArrowRight, Search } from "lucide-react";
import { useEffect, useState } from "react";
import { Link } from "react-router";
import {
  Badge,
  Button,
  Card,
  EmptyState,
  ErrorState,
  Input,
  LoadingState,
} from "../components/ui";
import { USE_MOCK_API } from "../lib/api";
import { fetchChallenges } from "../services/challengeService";
import type {
  ChallengeCategory,
  ChallengeDifficulty,
  ChallengeSummary,
} from "../types/dashboard";

type SortOption = "default" | "title" | "difficulty";

const DIFFICULTY_RANK: Record<ChallengeDifficulty, number> = {
  EASY: 1,
  MEDIUM: 2,
  HARD: 3,
};

function difficultyTone(difficulty: ChallengeDifficulty) {
  if (difficulty === "EASY") return "success" as const;
  if (difficulty === "MEDIUM") return "warning" as const;
  return "danger" as const;
}

export default function QuestionCataloguePage() {
  const [challenges, setChallenges] = useState<ChallengeSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [reloadKey, setReloadKey] = useState(0);

  const [query, setQuery] = useState("");
  const [category, setCategory] = useState<"ALL" | ChallengeCategory>("ALL");
  const [difficulty, setDifficulty] = useState<"ALL" | ChallengeDifficulty>("ALL");
  const [sortBy, setSortBy] = useState<SortOption>("default");

  const handleRetry = () => {
    setLoading(true);
    setError(null);
    setReloadKey((k) => k + 1);
  };

  const clearFilters = () => {
    setQuery("");
    setCategory("ALL");
    setDifficulty("ALL");
    setSortBy("default");
  };

  useEffect(() => {
    let active = true;
    fetchChallenges()
      .then((items) => {
        if (!active) return;
        setChallenges(items);
        setError(null);
      })
      .catch(() => {
        if (!active) return;
        setError("We could not load challenges right now. Please retry.");
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [reloadKey]);

  const normalized = query.trim().toLowerCase();
  const filtered = challenges
    .filter((item) => {
      if (category !== "ALL" && item.category !== category) return false;
      if (difficulty !== "ALL" && item.difficulty !== difficulty) return false;
      if (normalized && !item.title.toLowerCase().includes(normalized)) return false;
      return true;
    })
    .sort((a, b) => {
      if (sortBy === "title") return a.title.localeCompare(b.title);
      if (sortBy === "difficulty") {
        return DIFFICULTY_RANK[a.difficulty] - DIFFICULTY_RANK[b.difficulty];
      }
      return 0;
    });

  return (
    <div className="flex flex-col gap-6">
      <div className="flex flex-col gap-2">
        <div className="flex flex-wrap items-center gap-2">
          {USE_MOCK_API && <Badge tone="practice">Mock data</Badge>}
          <span className="text-xs font-semibold text-muted">
            Published challenges only
          </span>
        </div>
        <h1 className="font-pixel text-3xl font-bold text-fg sm:text-4xl">
          Challenge catalogue
        </h1>
        <p className="text-sm text-muted">
          Choose a Fix-It Spring Boot challenge or a system design problem to analyse.
        </p>
      </div>

      {/* Filters */}
      <Card padding="sm">
        <div className="grid grid-cols-1 gap-3 md:grid-cols-4">
          <div className="relative md:col-span-2">
            <Input
              label="Search"
              placeholder="Search by title..."
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              className="pl-9"
            />
            <Search
              className="pointer-events-none absolute left-3 top-[38px] h-4 w-4 text-muted"
              aria-hidden="true"
            />
          </div>

          <label className="flex flex-col gap-1.5 text-left">
            <span className="text-sm font-bold text-fg">Type</span>
            <select
              value={category}
              onChange={(e) =>
                setCategory(e.target.value as "ALL" | ChallengeCategory)
              }
              className="pixel-input bg-surface px-3 py-2 text-sm text-fg focus-visible:outline-2 focus-visible:outline-primary"
            >
              <option value="ALL">All types</option>
              <option value="ARCHITECTURE">Fix-It (Architecture)</option>
              <option value="SYSTEM_DESIGN">Design (System Design)</option>
            </select>
          </label>

          <label className="flex flex-col gap-1.5 text-left">
            <span className="text-sm font-bold text-fg">Difficulty</span>
            <select
              value={difficulty}
              onChange={(e) =>
                setDifficulty(e.target.value as "ALL" | ChallengeDifficulty)
              }
              className="pixel-input bg-surface px-3 py-2 text-sm text-fg focus-visible:outline-2 focus-visible:outline-primary"
            >
              <option value="ALL">All difficulties</option>
              <option value="EASY">Easy</option>
              <option value="MEDIUM">Medium</option>
              <option value="HARD">Hard</option>
            </select>
          </label>
        </div>

        <div className="mt-3 flex flex-wrap items-center justify-between gap-2 border-t-2 border-line-subtle pt-3 text-xs">
          <span className="font-semibold text-muted">
            Showing {filtered.length} of {challenges.length} challenge(s)
          </span>
          <div className="flex items-center gap-2">
            <label className="flex items-center gap-2 font-semibold text-muted">
              <span>Sort:</span>
              <select
                value={sortBy}
                onChange={(e) => setSortBy(e.target.value as SortOption)}
                className="pixel-input bg-surface px-2 py-1 text-xs text-fg"
              >
                <option value="default">Default</option>
                <option value="title">Title (A–Z)</option>
                <option value="difficulty">Difficulty</option>
              </select>
            </label>
            <Button variant="ghost" size="sm" onClick={clearFilters}>
              Clear filters
            </Button>
          </div>
        </div>
      </Card>

      {loading && <LoadingState message="Loading challenges..." />}

      {!loading && error && (
        <ErrorState description={error} onRetry={handleRetry} />
      )}

      {!loading && !error && filtered.length === 0 && (
        <EmptyState
          title="No results"
          description="No challenges match your current search or filters."
          action={
            <Button variant="primary" size="sm" onClick={clearFilters}>
              Clear filters
            </Button>
          }
        />
      )}

      {!loading && !error && filtered.length > 0 && (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
          {filtered.map((challenge) => (
            <Card
              key={challenge.id}
              footer={
                <div className="flex items-center justify-between gap-2">
                  <span className="font-mono text-xs text-muted">
                    {challenge.category === "SYSTEM_DESIGN"
                      ? "System Design"
                      : "Java · Spring Boot"}
                  </span>
                  <Link to={`/questions/${challenge.id}`}>
                    <Button variant="secondary" size="sm">
                      <span>View details</span>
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
              <h2 className="mt-3 font-pixel text-2xl font-bold text-fg">
                {challenge.title}
              </h2>
              <p className="mt-1 text-sm text-muted">
                {challenge.category === "SYSTEM_DESIGN"
                  ? "Model architecture components and check scaling evidence."
                  : "Fix a Spring Boot project locally and run static layering checks."}
              </p>
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}
