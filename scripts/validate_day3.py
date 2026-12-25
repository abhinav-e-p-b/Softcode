"""Validate Day 3 SoftCode rules, pass/fail/unknown examples, and score formula."""

from __future__ import annotations

import json
import sys
from pathlib import Path
from typing import Any

from jsonschema import Draft202012Validator, FormatChecker

ROOT = Path(__file__).resolve().parent.parent
RULES_DIR = ROOT / "knowledge-base" / "rules"
EXAMPLES_DIR = ROOT / "knowledge-base" / "examples"
SCHEMAS_DIR = ROOT / "schemas"

EXPECTED_RULES = ("ARCH-01", "ARCH-02", "SCALE-01", "SCALE-02")
EXPECTED_CASES = ("pass", "fail", "unknown")


def load_json(path: Path) -> Any:
    with path.open("r", encoding="utf-8") as f:
        return json.load(f)


def compute_score(findings: list[dict[str, Any]]) -> int | None:
    """Phase 1 score formula: 100 - 30*HIGH - 15*MEDIUM, min 0, null if none evaluated."""
    evaluated = [f for f in findings if f["status"] in ("PASS", "CONCERN")]
    if not evaluated:
        return None
    penalty = 0
    for f in findings:
        if f["status"] == "CONCERN":
            if f["severity"] == "HIGH":
                penalty += 30
            elif f["severity"] == "MEDIUM":
                penalty += 15
    return max(0, 100 - penalty)


def eval_arch_01(arch: dict[str, Any]) -> str:
    components = {c["id"]: c for c in arch["components"]}
    lower_layers = [c for c in arch["components"] if c["type"] in ("SERVICE", "REPOSITORY")]
    if not lower_layers:
        return "UNKNOWN"
    for rel in arch["relationships"]:
        src = components.get(rel["from"])
        dst = components.get(rel["to"])
        if src and dst and src["type"] in ("SERVICE", "REPOSITORY") and dst["type"] == "CONTROLLER":
            return "CONCERN"
    return "PASS"


def eval_arch_02(arch: dict[str, Any]) -> str:
    components = {c["id"]: c for c in arch["components"]}
    controllers = [c for c in arch["components"] if c["type"] == "CONTROLLER"]
    if not controllers:
        return "UNKNOWN"
    for rel in arch["relationships"]:
        src = components.get(rel["from"])
        dst = components.get(rel["to"])
        if src and dst and src["type"] == "CONTROLLER" and dst["type"] == "REPOSITORY":
            return "CONCERN"
    return "PASS"


def eval_scale_01(design: dict[str, Any]) -> str:
    nodes = {n["id"]: n for n in design["nodes"]}
    lbs = [n for n in design["nodes"] if n["type"] == "LOAD_BALANCER"]
    if not lbs:
        return "UNKNOWN"
    for lb in lbs:
        apps = {
            e["target"]
            for e in design["edges"]
            if e["source"] == lb["id"] and nodes.get(e["target"], {}).get("type") == "APP_INSTANCE"
        }
        if len(apps) < 2:
            return "CONCERN"
    return "PASS"


def eval_scale_02(design: dict[str, Any]) -> str:
    nodes = {n["id"]: n for n in design["nodes"]}
    dbs = [n for n in design["nodes"] if n["type"] == "DATABASE"]
    shared_dbs: list[tuple[str, set[str]]] = []
    for db in dbs:
        apps = {
            e["source"]
            for e in design["edges"]
            if e["target"] == db["id"] and nodes.get(e["source"], {}).get("type") == "APP_INSTANCE"
        }
        if len(apps) >= 2:
            shared_dbs.append((db["id"], apps))
    if not shared_dbs:
        return "UNKNOWN"
    for _, apps in shared_dbs:
        caches = {
            e["target"]
            for e in design["edges"]
            if e["source"] in apps and nodes.get(e["target"], {}).get("type") == "CACHE"
        }
        if any(
            not any(
                e["source"] == app
                and nodes.get(e["target"], {}).get("type") == "CACHE"
                for e in design["edges"]
            )
            for app in apps
        ):
            return "CONCERN"
    return "PASS"


EVALUATORS = {
    "ARCH-01": eval_arch_01,
    "ARCH-02": eval_arch_02,
    "SCALE-01": eval_scale_01,
    "SCALE-02": eval_scale_02,
}


def main() -> int:
    errors: list[str] = []

    arch_validator = Draft202012Validator(load_json(SCHEMAS_DIR / "architecture-v0.schema.json"))
    design_validator = Draft202012Validator(load_json(SCHEMAS_DIR / "design.schema.json"))
    finding_validator = Draft202012Validator(
        load_json(SCHEMAS_DIR / "finding.schema.json"),
        format_checker=FormatChecker(),
    )

    rules = {id_: load_json(RULES_DIR / f"{id_}.json") for id_ in EXPECTED_RULES}

    # 1. Validate every rule's pass / fail / unknown fixtures
    for rule_id in EXPECTED_RULES:
        rule = rules[rule_id]
        input_validator = arch_validator if rule["appliesTo"] == "CODE" else design_validator
        evaluator = EVALUATORS[rule_id]

        for case in EXPECTED_CASES:
            path = EXAMPLES_DIR / rule_id / f"{case}.json"
            if not path.exists():
                errors.append(f"Missing fixture: {path.relative_to(ROOT)}")
                continue

            fixture = load_json(path)
            rel_path = path.relative_to(ROOT)

            if fixture.get("ruleId") != rule_id:
                errors.append(f"{rel_path}: ruleId mismatch ({fixture.get('ruleId')} != {rule_id})")
                continue

            in_errs = list(input_validator.iter_errors(fixture["input"]))
            if in_errs:
                errors.append(f"{rel_path}: invalid input: {in_errs[0].message}")
                continue

            finding = fixture["expectedFinding"]
            f_errs = list(finding_validator.iter_errors(finding))
            if f_errs:
                errors.append(f"{rel_path}: invalid expectedFinding: {f_errs[0].message}")
                continue

            if finding["ruleId"] != rule_id:
                errors.append(f"{rel_path}: expectedFinding.ruleId {finding['ruleId']} != {rule_id}")
                continue

            if finding["severity"] != rule["severity"]:
                errors.append(f"{rel_path}: severity {finding['severity']} != rule {rule['severity']}")
                continue

            if finding["status"] != fixture["expectedStatus"]:
                errors.append(f"{rel_path}: expectedFinding.status != expectedStatus")
                continue

            # Check reference nodeIds / component ids integrity
            if rule["appliesTo"] == "DESIGN":
                node_ids = {n["id"] for n in fixture["input"]["nodes"]}
                for edge in fixture["input"]["edges"]:
                    if edge["source"] not in node_ids or edge["target"] not in node_ids:
                        errors.append(f"{rel_path}: edge references missing node {edge}")
                for ev in finding["evidence"]:
                    for nid in ev.get("nodeIds", []):
                        if nid not in node_ids:
                            errors.append(f"{rel_path}: evidence references unknown nodeId {nid}")
            else:
                comp_ids = {c["id"] for c in fixture["input"]["components"]}
                for rel in fixture["input"]["relationships"]:
                    if rel["from"] not in comp_ids or rel["to"] not in comp_ids:
                        errors.append(f"{rel_path}: relationship references missing component {rel}")

            actual_status = evaluator(fixture["input"])
            if actual_status != fixture["expectedStatus"]:
                errors.append(f"{rel_path}: evaluator returned {actual_status}, expected {fixture['expectedStatus']}")
                continue

            actual_score = compute_score([finding])
            if actual_score != fixture["expectedScore"]:
                errors.append(f"{rel_path}: computed score {actual_score}, expected {fixture['expectedScore']}")
                continue

            print(f"[OK] {rel_path}: status={actual_status}, score={actual_score}")

    # 2. Verify score formula edge cases
    edge_cases = [
        ("all pass", [{"status": "PASS", "severity": "HIGH"}, {"status": "PASS", "severity": "MEDIUM"}], 100),
        ("one HIGH concern", [{"status": "PASS", "severity": "HIGH"}, {"status": "CONCERN", "severity": "HIGH"}], 70),
        ("one MEDIUM concern", [{"status": "PASS", "severity": "HIGH"}, {"status": "CONCERN", "severity": "MEDIUM"}], 85),
        ("HIGH + MEDIUM concern", [{"status": "CONCERN", "severity": "HIGH"}, {"status": "CONCERN", "severity": "MEDIUM"}], 55),
        ("two HIGH concerns", [{"status": "CONCERN", "severity": "HIGH"}, {"status": "CONCERN", "severity": "HIGH"}], 40),
        ("clamped at 0", [{"status": "CONCERN", "severity": "HIGH"}] * 4, 0),
        ("all UNKNOWN -> null", [{"status": "UNKNOWN", "severity": "HIGH"}, {"status": "UNKNOWN", "severity": "MEDIUM"}], None),
        ("PASS + UNKNOWN -> 100", [{"status": "PASS", "severity": "HIGH"}, {"status": "UNKNOWN", "severity": "MEDIUM"}], 100),
        ("LOW/INFO deduct 0", [{"status": "CONCERN", "severity": "LOW"}, {"status": "CONCERN", "severity": "INFO"}], 100),
    ]
    for label, findings, expected in edge_cases:
        actual = compute_score(findings)
        if actual != expected:
            errors.append(f"Score edge case '{label}': got {actual}, expected {expected}")
        else:
            print(f"[OK] Score edge case '{label}' -> {actual}")

    if errors:
        print("\nDAY 3 VALIDATION FAILED:")
        for err in errors:
            print(f"  - {err}")
        return 1

    print("\nALL DAY 3 VALIDATIONS PASSED.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
