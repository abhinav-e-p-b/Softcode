"""Validate Day 1 & Day 2 SoftCode artifacts against schemas and OpenAPI."""

from __future__ import annotations

import copy
import json
import sys
from pathlib import Path
from typing import Any

import yaml
from jsonschema import Draft202012Validator, Draft7Validator, FormatChecker, validate
from referencing import Registry, Resource

ROOT = Path(__file__).resolve().parent.parent
OPENAPI_PATH = ROOT / "docs" / "api" / "openapi.yaml"
MOCKS_DIR = ROOT / "docs" / "api" / "mocks"
RULES_DIR = ROOT / "knowledge-base" / "rules"
SCHEMAS_DIR = ROOT / "schemas"


def load_json(path: Path) -> Any:
    with path.open("r", encoding="utf-8") as f:
        return json.load(f)


def openapi_to_jsonschema(spec_node: Any) -> Any:
    """Convert OpenAPI 3.0 nullable fields and $ref targets for Draft 7 validation."""
    if isinstance(spec_node, list):
        return [openapi_to_jsonschema(item) for item in spec_node]
    if not isinstance(spec_node, dict):
        return spec_node

    node = {k: openapi_to_jsonschema(v) for k, v in spec_node.items() if k != "nullable"}
    if "$ref" in node and node["$ref"].startswith("#/components/schemas/"):
        name = node["$ref"].split("/")[-1]
        node["$ref"] = f"#/$defs/{name}"
    if spec_node.get("nullable") is True:
        if "type" in node:
            node["type"] = [node["type"], "null"]
        elif "allOf" in node:
            node = {"anyOf": [node, {"type": "null"}]}
    return node


def build_openapi_validator(openapi_doc: dict[str, Any], schema_obj: dict[str, Any]) -> Draft7Validator:
    raw_schemas = openapi_doc["components"]["schemas"]
    defs = {k: openapi_to_jsonschema(v) for k, v in raw_schemas.items()}
    root_schema = openapi_to_jsonschema(copy.deepcopy(schema_obj))
    root_schema["$defs"] = defs
    return Draft7Validator(root_schema, format_checker=FormatChecker())


def compute_score(items: list[dict[str, Any]]) -> int | None:
    evaluated = [f for f in items if f["status"] in ("PASS", "CONCERN")]
    if not evaluated:
        return None
    score = 100
    for f in items:
        if f["status"] == "CONCERN":
            if f["severity"] == "HIGH":
                score -= 30
            elif f["severity"] == "MEDIUM":
                score -= 15
    return max(0, score)


def main() -> int:
    errors: list[str] = []

    # 1. Check all standalone JSON schemas
    for schema_path in sorted(SCHEMAS_DIR.glob("*.schema.json")):
        schema = load_json(schema_path)
        Draft202012Validator.check_schema(schema)
        print(f"[OK] Schema valid: {schema_path.relative_to(ROOT)}")

    rule_validator = Draft202012Validator(load_json(SCHEMAS_DIR / "rule.schema.json"))
    finding_validator = Draft202012Validator(load_json(SCHEMAS_DIR / "finding.schema.json"), format_checker=FormatChecker())
    design_validator = Draft202012Validator(load_json(SCHEMAS_DIR / "design.schema.json"))

    # 2. Validate rules
    rules: dict[str, dict[str, Any]] = {}
    for rule_path in sorted(RULES_DIR.glob("*.json")):
        rule = load_json(rule_path)
        errs = list(rule_validator.iter_errors(rule))
        if errs:
            errors.append(f"{rule_path.name}: {errs[0].message}")
        elif rule_path.stem != rule["id"]:
            errors.append(f"{rule_path.name}: filename does not match rule id {rule['id']}")
        else:
            rules[rule["id"]] = rule
            print(f"[OK] Rule valid: {rule_path.relative_to(ROOT)}")

    expected_rules = {"ARCH-01", "ARCH-02", "SCALE-01", "SCALE-02"}
    if set(rules.keys()) != expected_rules:
        errors.append(f"Expected rules {sorted(expected_rules)}, got {sorted(rules.keys())}")

    # 3. Parse OpenAPI
    with OPENAPI_PATH.open("r", encoding="utf-8") as f:
        openapi_doc = yaml.safe_load(f)
    print(f"[OK] OpenAPI parsed: {OPENAPI_PATH.relative_to(ROOT)} (v{openapi_doc['info']['version']}, {len(openapi_doc['paths'])} paths)")

    auth_schema = openapi_doc["components"]["responses"]["Auth"]["content"]["application/json"]["schema"]
    list_challenges_schema = openapi_doc["paths"]["/challenges"]["get"]["responses"]["200"]["content"]["application/json"]["schema"]
    list_findings_schema = openapi_doc["paths"]["/analyses/{runId}/findings"]["get"]["responses"]["200"]["content"]["application/json"]["schema"]

    mock_mapping: dict[str, dict[str, Any]] = {
        "auth-register-response.json": auth_schema,
        "auth-login-response.json": auth_schema,
        "auth-me-response.json": {"$ref": "#/components/schemas/User"},
        "challenges-list.json": list_challenges_schema,
        "challenge-detail-code.json": {"$ref": "#/components/schemas/Challenge"},
        "challenge-detail-design.json": {"$ref": "#/components/schemas/Challenge"},
        "analysis-code-starter.json": {"$ref": "#/components/schemas/AnalysisRun"},
        "analysis-code-corrected.json": {"$ref": "#/components/schemas/AnalysisRun"},
        "findings-code-starter.json": list_findings_schema,
        "findings-code-corrected.json": list_findings_schema,
        "design-request.json": {"$ref": "#/components/schemas/Design"},
        "analysis-design.json": {"$ref": "#/components/schemas/AnalysisRun"},
        "findings-design.json": list_findings_schema,
        "explanation-stub.json": {"$ref": "#/components/schemas/Explanation"},
        "error-validation.json": {"$ref": "#/components/schemas/Error"},
    }

    mock_files = sorted(p.name for p in MOCKS_DIR.glob("*.json"))
    if len(mock_files) != 15 or set(mock_files) != set(mock_mapping.keys()):
        errors.append(f"Expected 15 mapped mocks, found {len(mock_files)}: {mock_files}")

    for name, schema_obj in mock_mapping.items():
        path = MOCKS_DIR / name
        data = load_json(path)
        validator = build_openapi_validator(openapi_doc, schema_obj)
        errs = sorted(validator.iter_errors(data), key=lambda e: list(e.path))
        if errs:
            errors.append(f"{name}: {errs[0].message} at {list(errs[0].path)}")
        else:
            print(f"[OK] Mock matches OpenAPI: {path.relative_to(ROOT)}")

        if name.startswith("findings-"):
            if data["total"] != len(data["items"]):
                errors.append(f"{name}: total ({data['total']}) != len(items) ({len(data['items'])})")
            for item in data["items"]:
                f_errs = list(finding_validator.iter_errors(item))
                if f_errs:
                    errors.append(f"{name} item {item.get('id')}: {f_errs[0].message}")
                if item["ruleId"] not in rules:
                    errors.append(f"{name}: unknown ruleId {item['ruleId']}")

        if name == "design-request.json":
            d_errs = list(design_validator.iter_errors(data))
            if d_errs:
                errors.append(f"{name}: {d_errs[0].message}")
            node_ids = {n["id"] for n in data["nodes"]}
            for edge in data["edges"]:
                if edge["source"] not in node_ids or edge["target"] not in node_ids:
                    errors.append(f"{name}: edge references missing node {edge}")

    # 4. Cross-check scores & references
    pairs = [
        ("findings-code-starter.json", "analysis-code-starter.json", 70),
        ("findings-code-corrected.json", "analysis-code-corrected.json", 100),
        ("findings-design.json", "analysis-design.json", 85),
    ]
    all_finding_ids: set[str] = set()
    for findings_name, analysis_name, expected_score in pairs:
        f_doc = load_json(MOCKS_DIR / findings_name)
        a_doc = load_json(MOCKS_DIR / analysis_name)
        for item in f_doc["items"]:
            all_finding_ids.add(item["id"])
        calc = compute_score(f_doc["items"])
        if calc != expected_score or a_doc["score"] != expected_score:
            errors.append(f"Score mismatch for {analysis_name}: computed={calc}, file={a_doc['score']}, expected={expected_score}")
        else:
            print(f"[OK] Score consistent: {analysis_name} -> {calc}")

    stub = load_json(MOCKS_DIR / "explanation-stub.json")
    if stub["findingId"] not in all_finding_ids:
        errors.append(f"explanation-stub.json findingId {stub['findingId']} not found in mock findings")
    else:
        print(f"[OK] Explanation findingId cross-reference valid: {stub['findingId']}")

    design = load_json(MOCKS_DIR / "design-request.json")
    design_node_ids = {n["id"] for n in design["nodes"]}
    findings_design = load_json(MOCKS_DIR / "findings-design.json")
    for item in findings_design["items"]:
        for ev in item["evidence"]:
            for nid in ev.get("nodeIds", []):
                if nid not in design_node_ids:
                    errors.append(f"findings-design.json references unknown nodeId {nid}")
    print("[OK] Design finding nodeIds match design-request.json")

    if errors:
        print("\nVALIDATION FAILED:")
        for err in errors:
            print(f"  - {err}")
        return 1

    print("\nALL DAY 1 & DAY 2 VALIDATIONS PASSED.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
