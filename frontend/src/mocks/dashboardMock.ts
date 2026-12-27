import type {
  AnalysisRunSummary,
  ChallengeDetail,
  ChallengeSummary,
} from "../types/dashboard";

export const DEMO_USER_ID = "11111111-0000-4000-8000-000000000001";

export const MOCK_CHALLENGES: ChallengeSummary[] = [
  {
    id: "cccccccc-0000-4000-8000-000000000001",
    title: "TaskFlow Layering Review",
    difficulty: "EASY",
    category: "ARCHITECTURE",
  },
  {
    id: "cccccccc-0000-4000-8000-000000000002",
    title: "Scalable Web Service Design",
    difficulty: "MEDIUM",
    category: "SYSTEM_DESIGN",
  },
];

export const MOCK_CHALLENGE_DETAILS: Record<string, ChallengeDetail> = {
  "cccccccc-0000-4000-8000-000000000001": {
    id: "cccccccc-0000-4000-8000-000000000001",
    title: "TaskFlow Layering Review",
    difficulty: "EASY",
    category: "ARCHITECTURE",
    description:
      "Review a small Spring Boot TaskFlow API for clean Controller -> Service -> Repository layering.",
    instructions:
      "Download the starter project, fix any layering violations locally in your IDE, zip the project (max 10 MB), and upload it for analysis.",
    acceptanceCriteria: [
      "No service or repository depends on a controller (ARCH-01).",
      "No controller depends directly on a repository (ARCH-02).",
    ],
    starterUrl: "https://example.com/softcode/taskflow-starter.zip",
  },
  "cccccccc-0000-4000-8000-000000000002": {
    id: "cccccccc-0000-4000-8000-000000000002",
    title: "Scalable Web Service Design",
    difficulty: "MEDIUM",
    category: "SYSTEM_DESIGN",
    description:
      "Draw a fault-tolerant web service architecture using load balancers, app instances, databases, and cache nodes.",
    instructions:
      "Place components on the canvas, connect traffic and data edges, and submit your design for deterministic rule checks.",
    acceptanceCriteria: [
      "A load balancer routes traffic to at least two app instances (SCALE-01).",
      "When two or more app instances share a database, include a cache layer (SCALE-02).",
    ],
  },
};

export interface ExpectedFile {
  path: string;
  note: string;
}

export const TASKFLOW_EXPECTED_FILES: ExpectedFile[] = [
  { path: "pom.xml", note: "Maven build file (Java 21, Spring Boot)" },
  {
    path: "src/main/java/com/taskflow/TaskFlowApplication.java",
    note: "Spring Boot entry point",
  },
  {
    path: "src/main/java/com/taskflow/controller/TaskController.java",
    note: "REST controller layer",
  },
  {
    path: "src/main/java/com/taskflow/service/TaskService.java",
    note: "Service layer",
  },
  {
    path: "src/main/java/com/taskflow/repository/TaskRepository.java",
    note: "JPA repository interface",
  },
  {
    path: "src/main/java/com/taskflow/entity/Task.java",
    note: "JPA entity model",
  },
];

export const MOCK_RECENT_RUNS: AnalysisRunSummary[] = [
  {
    id: "aaaaaaaa-0000-4000-8000-000000000001",
    challengeId: "cccccccc-0000-4000-8000-000000000001",
    challengeTitle: "TaskFlow Layering Review",
    type: "CODE",
    status: "COMPLETED",
    startedAt: "2026-12-22T09:10:00Z",
    completedAt: "2026-12-22T09:10:02Z",
    failureMessage: null,
    score: 70,
    summary: { pass: 1, concern: 1, unknown: 0 },
  },
  {
    id: "aaaaaaaa-0000-4000-8000-000000000002",
    challengeId: "cccccccc-0000-4000-8000-000000000001",
    challengeTitle: "TaskFlow Layering Review",
    type: "CODE",
    status: "COMPLETED",
    startedAt: "2026-12-22T09:15:00Z",
    completedAt: "2026-12-22T09:15:02Z",
    failureMessage: null,
    score: 100,
    summary: { pass: 2, concern: 0, unknown: 0 },
  },
  {
    id: "aaaaaaaa-0000-4000-8000-000000000003",
    challengeId: "cccccccc-0000-4000-8000-000000000002",
    challengeTitle: "Scalable Web Service Design",
    type: "DESIGN",
    status: "COMPLETED",
    startedAt: "2026-12-22T09:20:00Z",
    completedAt: "2026-12-22T09:20:01Z",
    failureMessage: null,
    score: 85,
    summary: { pass: 1, concern: 1, unknown: 0 },
  },
];
