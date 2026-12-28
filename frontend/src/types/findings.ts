import type { ResultStatus } from "./common";

export type BackendFindingStatus = "PASS" | "CONCERN" | "UNKNOWN";
export type FindingSeverity = "INFO" | "LOW" | "MEDIUM" | "HIGH";
export type FindingCertainty = "OBSERVED" | "INFERRED" | "POTENTIAL";

export interface FindingEvidence {
  file?: string;
  startLine?: number;
  endLine?: number;
  detail?: string;
  nodeIds?: string[];
}

export interface Finding {
  id: string;
  ruleId: string;
  title: string;
  status: BackendFindingStatus;
  severity: FindingSeverity;
  certainty: FindingCertainty;
  message: string;
  evidence: FindingEvidence[];
}

export interface FindingsListResponse {
  total: number;
  items: Finding[];
}

export type ExplanationSource = "AI" | "STUB";

export interface ExplanationResponse {
  findingId: string;
  explanation: string;
  recommendation: string;
  source: ExplanationSource;
}

export function mapFindingStatusToResultStatus(
  status: BackendFindingStatus,
): ResultStatus {
  if (status === "PASS") return "detected";
  if (status === "CONCERN") return "potential_concern";
  return "unknown";
}

export function formatEvidenceLocation(ev: FindingEvidence): string {
  if (ev.file) {
    if (ev.startLine && ev.endLine && ev.endLine !== ev.startLine) {
      return `${ev.file}:${ev.startLine}-${ev.endLine}`;
    }
    if (ev.startLine) {
      return `${ev.file}:${ev.startLine}`;
    }
    return ev.file;
  }
  if (ev.nodeIds && ev.nodeIds.length > 0) {
    return `Nodes: ${ev.nodeIds.join(", ")}`;
  }
  return "No file or node location recorded";
}
