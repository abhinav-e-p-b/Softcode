import {
  ArrowRight,
  CheckCircle2,
  ClipboardCheck,
  Code2,
  FileSearch,
  MessageSquareText,
  ShieldAlert,
} from "lucide-react";
import { useEffect, useState } from "react";
import { Link } from "react-router";
import { Badge, Button, Card } from "../components/ui";
import {
  AnalyzerDeck,
  PixelRunnerTrack,
  StarfieldBackdrop,
} from "../components/ui/AnalyzerDeck";
import { HeroBubbles } from "../components/ui/HeroBubbles";
import { useAuth } from "../hooks/useAuth";

const FEATURES = [
  {
    icon: <Code2 className="h-5 w-5 text-secondary" aria-hidden="true" />,
    title: "Design & Fix-It challenges",
    description:
      "Realistic Spring Boot tasks solved in your own IDE and uploaded via ZIP.",
  },
  {
    icon: <ClipboardCheck className="h-5 w-5 text-primary" aria-hidden="true" />,
    title: "Deterministic rule checks",
    description:
      "Repeatable JavaParser AST and configuration checks like ARCH-01 & ARCH-02.",
  },
  {
    icon: <FileSearch className="h-5 w-5 text-success" aria-hidden="true" />,
    title: "Evidence-linked reports",
    description:
      "Every finding points to exact file paths, line numbers, or design nodes.",
  },
  {
    icon: (
      <MessageSquareText className="h-5 w-5 text-secondary" aria-hidden="true" />
    ),
    title: "Advisory AI explanations",
    description:
      "Beginner-friendly explanations kept strictly separate from rule results.",
  },
];

const STEPS = [
  "1. Register & pick",
  "2. Fix in your IDE",
  "3. Submit ZIP",
  "4. Read report",
];

const LAYERS = [
  {
    name: "Controller",
    note: "@RestController",
    cls: "bg-secondary text-[#050818] border-[#0c4a6e]",
  },
  {
    name: "Service",
    note: "@Service",
    cls: "bg-primary text-[#111111] border-[#854d0e]",
  },
  {
    name: "Repository",
    note: "JpaRepository",
    cls: "bg-success text-[#111111] border-[#365314]",
  },
  {
    name: "Database",
    note: "Schema / config",
    cls: "bg-surface-alt text-fg border-line",
  },
];

const ANIMATED_QUOTES = [
  "Static evidence first. AI explains second.",
  "Read the code. Prove the design.",
  "No black-box scores. Only real findings.",
  "Configured is not the same as running.",
];

export default function LandingPage() {
  const { user } = useAuth();
  const [quoteIndex, setQuoteIndex] = useState(0);

  const getStartedTo = user
    ? user.role === "ADMIN"
      ? "/admin"
      : "/dashboard"
    : "/login";

  useEffect(() => {
    const timer = window.setInterval(() => {
      setQuoteIndex((prev) => (prev + 1) % ANIMATED_QUOTES.length);
    }, 3400);
    return () => window.clearInterval(timer);
  }, []);

  return (
    <div className="flex flex-col gap-14 pb-6">
      {/* Hero section — dark backdrop with floating bubbles */}
      <section className="sc-hero-dark px-6 py-10 sm:px-10 sm:py-14">
        <HeroBubbles />
        <div className="relative z-10 grid grid-cols-1 items-center gap-10 lg:grid-cols-2">
          <div className="flex flex-col items-start gap-5 text-left">
            <Badge
              tone="neutral"
              className="border-[#3d4d6b] bg-[#131a2b] text-[#f5f7fa]"
            >
              Static analysis · Java Spring Boot
            </Badge>

            <h1 className="sc-heading-glow font-pixel text-4xl font-bold leading-tight sm:text-5xl">
              Understand the code.
              <br />
              Engineer the solution.
            </h1>

            <p className="max-w-xl text-base leading-relaxed text-[#9aa6bf]">
              SoftCode analyses Spring Boot projects statically, checks
              architecture rules, and delivers evidence-linked reports without
              running submitted code.
            </p>

            {/* The ONLY Get Started button on the Landing page */}
            <div className="flex flex-wrap items-center gap-3 pt-1">
              <Link to={getStartedTo}>
                <Button variant="primary" size="lg" className="sc-btn-zoom">
                  <span>Get Started</span>
                  <ArrowRight className="h-5 w-5" aria-hidden="true" />
                </Button>
              </Link>
              <Link to="/about">
                <Button variant="secondary" size="lg" className="sc-btn-zoom">
                  Learn more
                </Button>
              </Link>
            </div>
          </div>

          {/* Right column: original SoftCode Architecture Blueprint stack */}
          <div className="flex justify-center">
            <div className="w-full max-w-md rounded-[3px] border-2 border-[#3d4d6b] bg-[#1e2637] p-5 shadow-[0_3px_0_0_#02040c] sm:p-6">
              <div className="mb-4 flex items-center justify-between border-b-2 border-[#2a364d] pb-3">
                <span className="font-mono text-xs font-bold text-[#9aa6bf]">
                  ARCHITECTURE BLUEPRINT
                </span>
                <Badge status="detected" className="text-[#f5f7fa]" />
              </div>

              <div className="flex flex-col gap-2">
                {LAYERS.map((layer, index) => (
                  <div key={layer.name} className="flex flex-col items-center">
                    <div className="flex w-full items-center justify-between gap-3 rounded-[3px] border-2 border-[#2a364d] bg-[#131a2b] px-3 py-2.5">
                      <div className="flex items-center gap-3">
                        <span
                          className={`rounded-[3px] border-2 px-2.5 py-1 font-mono text-xs font-bold ${
                            layer.name === "Database"
                              ? "border-[#3d4d6b] bg-[#1e2637] text-[#f5f7fa]"
                              : layer.cls
                          }`}
                        >
                          {layer.name}
                        </span>
                        <span className="font-mono text-xs text-[#9aa6bf]">
                          {layer.note}
                        </span>
                      </div>
                      <CheckCircle2
                        className="h-4 w-4 shrink-0 text-[#84cc16]"
                        aria-hidden="true"
                      />
                    </div>
                    {index < LAYERS.length - 1 && (
                      <div
                        className="h-3 w-0.5 bg-[#3d4d6b]"
                        aria-hidden="true"
                      />
                    )}
                  </div>
                ))}
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Core features */}
      <section aria-labelledby="features-heading" className="flex flex-col gap-5">
        <h2
          id="features-heading"
          className="font-pixel text-3xl font-bold text-fg"
        >
          Core Features
        </h2>
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          {FEATURES.map((feature) => (
            <Card key={feature.title} className="sc-feature-card gap-2">
              <div className="mb-3 inline-flex h-10 w-10 items-center justify-center rounded-[3px] border-2 border-line bg-surface-alt">
                {feature.icon}
              </div>
              <h3 className="font-pixel text-xl font-bold text-fg">
                {feature.title}
              </h3>
              <p className="mt-1 text-sm leading-relaxed text-muted">
                {feature.description}
              </p>
            </Card>
          ))}
        </div>
      </section>

      {/* How it works */}
      <section aria-labelledby="how-heading" className="flex flex-col gap-5">
        <h2 id="how-heading" className="font-pixel text-3xl font-bold text-fg">
          How it works
        </h2>
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
          {STEPS.map((step, index) => (
            <div key={step} className="flex items-center gap-3">
              <Card
                padding="sm"
                className={`sc-flow-step sc-flow-delay-${index} w-full text-center font-pixel text-lg font-bold text-fg`}
              >
                {step}
              </Card>
              {index < STEPS.length - 1 && (
                <ArrowRight
                  className={`sc-flow-arrow sc-flow-delay-${index} hidden h-5 w-5 shrink-0 text-muted lg:block`}
                  aria-hidden="true"
                />
              )}
            </div>
          ))}
        </div>
      </section>

      {/* Result words + honesty callout */}
      <section aria-labelledby="results-heading">
        <Card padding="lg" className="sc-preview-card">
          <div className="relative z-10 mb-4">
            <Badge tone="practice">Example preview</Badge>
          </div>
          <div className="relative z-10 grid grid-cols-1 items-start gap-6 lg:grid-cols-2">
            <div className="flex flex-col gap-4">
              <h2
                id="results-heading"
                className="font-pixel text-3xl font-bold text-fg"
              >
                Honest, evidence-first results
              </h2>
              <p className="text-sm text-muted">
                Every rule check reports its status clearly in both words and
                colour — never hidden behind an opaque score.
              </p>
              <div className="flex flex-wrap gap-2">
                <Badge status="detected" className="sc-badge-wave sc-badge-d0" />
                <Badge
                  status="not_detected"
                  className="sc-badge-wave sc-badge-d1"
                />
                <Badge
                  status="potential_concern"
                  className="sc-badge-wave sc-badge-d2"
                />
                <Badge status="unknown" className="sc-badge-wave sc-badge-d3" />
                <Badge
                  status="contradictory"
                  className="sc-badge-wave sc-badge-d4"
                />
              </div>
            </div>

            <div className="rounded-[3px] border-2 border-line bg-surface-alt/70 p-4">
              <div className="flex items-center gap-2 text-sm font-bold text-fg">
                <ShieldAlert
                  className="h-4 w-4 shrink-0 text-primary"
                  aria-hidden="true"
                />
                <span>What SoftCode does NOT claim</span>
              </div>
              <ul className="mt-3 flex list-disc flex-col gap-2 pl-5 text-sm text-muted">
                <li>Never executes submitted code</li>
                <li>Never claims live runtime performance from code alone</li>
                <li>AI commentary never replaces rule results</li>
              </ul>
            </div>
          </div>
        </Card>
      </section>

      {/* Separate dark starry bottom animation section */}
      <section
        aria-label="Static analyzer preview"
        className="sc-star-stage flex flex-col items-center gap-7 px-6 pt-12 text-center sm:pt-16"
      >
        <StarfieldBackdrop />

        <div className="relative z-10 flex flex-col items-center gap-6 pb-4">
          <AnalyzerDeck />

          <div
            aria-live="polite"
            className="flex min-h-[3.5rem] max-w-2xl items-center justify-center px-2"
          >
            <p
              key={quoteIndex}
              className="sc-quote-stage font-pixel text-2xl font-bold text-[#f5f7fa] sm:text-3xl"
            >
              {ANIMATED_QUOTES[quoteIndex]}
              <span
                aria-hidden="true"
                className="sc-cursor-blink ml-1 inline-block text-[#facc15]"
              >
                _
              </span>
            </p>
          </div>

          <div className="flex flex-wrap items-center justify-center gap-4 pt-1">
            <Link to="/learn">
              <Button variant="secondary" size="sm">
                Explore Learn
              </Button>
            </Link>
            <Link
              to="/about"
              className="px-2 py-1.5 text-sm font-bold text-[#f5f7fa] hover:text-[#facc15] hover:underline"
            >
              About SoftCode
            </Link>
          </div>
        </div>

        {/* Full-width bottom edge pixel runner */}
        <div className="relative z-10 -mx-6 w-[calc(100%+3rem)]">
          <PixelRunnerTrack />
        </div>
      </section>
    </div>
  );
}
