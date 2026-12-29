import {
  ArrowRight,
  CheckCircle2,
  Code2,
  Layers,
  ShieldAlert,
} from "lucide-react";
import { Link } from "react-router";
import { Badge, Button, Card } from "../components/ui";
import { useAuth } from "../hooks/useAuth";
import type { ResultStatus } from "../types/common";

const PIPELINE = [
  "Work on a realistic Java Spring Boot challenge locally in your own IDE and upload a ZIP archive (max 10 MB).",
  "JavaParser parses Java source code into an Abstract Syntax Tree (AST) without executing submitted code.",
  "SoftCode normalizes extracted classes, annotations, dependencies, and configuration clues into a structured architecture model.",
  "Deterministic rules evaluate layering, dependency direction, and design patterns with exact file, line, or node evidence.",
  "Optional AI explanations translate findings into beginner-friendly guidance while staying strictly separate from rule results.",
];

const CHALLENGES = [
  {
    icon: <Code2 className="h-5 w-5 text-secondary" aria-hidden="true" />,
    title: "Fix-It Challenges",
    description:
      "Inspect and improve an existing Spring Boot codebase locally, then verify whether structural violations are resolved through static evidence.",
  },
  {
    icon: <Layers className="h-5 w-5 text-primary" aria-hidden="true" />,
    title: "Design Challenges",
    description:
      "Model core system architecture components and evaluate structural trade-offs against deterministic rules and documented engineering concepts.",
  },
];

const RESULT_DEFINITIONS: Array<{ status: ResultStatus; meaning: string }> = [
  { status: "detected", meaning: "The required structural evidence was found." },
  {
    status: "not_detected",
    meaning: "The expected evidence was not found in the inspected files.",
  },
  {
    status: "potential_concern",
    meaning: "A known risk pattern exists, though not a proven runtime failure.",
  },
  {
    status: "unknown",
    meaning: "The submitted files do not contain enough information to decide.",
  },
  {
    status: "contradictory",
    meaning: "Different files disagree and require human review.",
  },
];

export default function AboutPage() {
  const { user } = useAuth();
  const actionTo = user
    ? user.role === "ADMIN"
      ? "/admin"
      : "/dashboard"
    : "/login";

  return (
    <div className="mx-auto flex max-w-4xl flex-col gap-6 pb-6">
      <div className="flex flex-col gap-2">
        <Badge tone="neutral" className="w-fit">
          Static Architecture Analysis Platform
        </Badge>
        <h1 className="font-pixel text-4xl font-bold text-fg">About SoftCode</h1>
        <p className="text-base leading-relaxed text-muted">
          SoftCode is a project-centric software engineering platform built to
          evaluate how real Java Spring Boot codebases are structured. Instead
          of relying on isolated algorithm puzzles or written explanations
          alone, it inspects observable code and configuration to produce
          repeatable, evidence-linked reports.
        </p>
      </div>

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
        {CHALLENGES.map((item) => (
          <Card key={item.title} className="gap-2">
            <div className="mb-3 inline-flex h-10 w-10 items-center justify-center rounded-[3px] border-2 border-line bg-surface-alt">
              {item.icon}
            </div>
            <h2 className="font-pixel text-xl font-bold text-fg">
              {item.title}
            </h2>
            <p className="mt-1 text-sm leading-relaxed text-muted">
              {item.description}
            </p>
          </Card>
        ))}
      </div>

      <Card header="How analysis works">
        <ol className="flex flex-col gap-2.5 text-sm text-fg">
          {PIPELINE.map((step, index) => (
            <li key={step} className="flex items-start gap-2.5">
              <CheckCircle2
                className="mt-0.5 h-4 w-4 shrink-0 text-success"
                aria-hidden="true"
              />
              <span>
                <strong className="mr-1.5 font-mono text-xs text-muted">
                  0{index + 1}
                </strong>
                {step}
              </span>
            </li>
          ))}
        </ol>
      </Card>

      <Card header="How results are reported">
        <ul className="flex flex-col gap-2.5">
          {RESULT_DEFINITIONS.map((item) => (
            <li
              key={item.status}
              className="flex flex-col gap-1.5 rounded-[3px] border-2 border-line-subtle bg-surface-alt/40 px-3 py-2.5 sm:flex-row sm:items-center sm:gap-3"
            >
              <Badge status={item.status} className="w-fit shrink-0" />
              <span className="text-sm text-muted">{item.meaning}</span>
            </li>
          ))}
        </ul>
      </Card>

      <Card header="Scope & honesty guarantees" className="border-primary">
        <div className="flex items-start gap-3 text-sm text-fg">
          <ShieldAlert
            className="mt-0.5 h-5 w-5 shrink-0 text-primary"
            aria-hidden="true"
          />
          <ul className="flex list-disc flex-col gap-1.5 pl-4 text-muted">
            <li>Submitted code is treated as untrusted input and never executed.</li>
            <li>
              Static code analysis cannot prove live production performance,
              running instance counts, or target user capacity.
            </li>
            <li>
              SoftCode clearly separates <strong>configured</strong> evidence
              from verified <strong>running</strong> behaviour.
            </li>
            <li>
              AI-generated explanations are strictly advisory and never replace
              deterministic rule results.
            </li>
          </ul>
        </div>
      </Card>

      <div className="flex flex-wrap items-center gap-3 pt-1">
        <Link to={actionTo}>
          <Button variant="secondary" size="md">
            <span>{user ? "Go to dashboard" : "Log in"}</span>
            <ArrowRight className="h-4 w-4" aria-hidden="true" />
          </Button>
        </Link>
        <Link to="/">
          <Button variant="ghost" size="md">
            Back to home
          </Button>
        </Link>
      </div>
    </div>
  );
}
