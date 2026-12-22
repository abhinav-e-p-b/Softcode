"""Explain a SoftCode finding using the Groq API (OpenAI-compatible SDK).

Reads GROQ_API_KEY, GROQ_BASE_URL and GROQ_MODEL from environment / .env.
Validates the model reply against schemas/ai-explanation.schema.json and
falls back to a deterministic STUB explanation on any failure.
"""

from __future__ import annotations

import argparse
import datetime as dt
import json
import os
import re
import sys
from pathlib import Path
from typing import Any

from dotenv import load_dotenv
from jsonschema import Draft202012Validator
from openai import OpenAI

ROOT = Path(__file__).resolve().parent.parent
AI_SCHEMA_PATH = ROOT / "schemas" / "ai-explanation.schema.json"
RULES_DIR = ROOT / "knowledge-base" / "rules"
DEFAULT_FINDINGS_PATH = ROOT / "docs" / "api" / "mocks" / "findings-code-starter.json"
DEFAULT_OUTPUT_PATH = ROOT / "docs" / "ai" / "groq-example-response.json"

SYSTEM_INSTRUCTIONS = (
    "You explain software design findings to a student. "
    "Use only the facts supplied. Do not invent files, classes, numbers or scores. "
    "Do not say anything is proven beyond the finding. "
    "Reply ONLY with a valid JSON object matching this exact structure (no markdown fences): "
    '{"explanation": "<2-3 sentences explaining why this matters>", '
    '"recommendation": "<1-2 sentences explaining how to fix it>"}.'
)

FILE_PATH_RE = re.compile(r"(?:[A-Za-z0-9_.-]+/)+[A-Za-z0-9_.-]+\.[A-Za-z0-9]+")


def load_json(path: Path) -> Any:
    with path.open("r", encoding="utf-8") as f:
        return json.load(f)


def build_stub(finding: dict[str, Any], rule: dict[str, Any], reason: str | None = None) -> dict[str, Any]:
    result: dict[str, Any] = {
        "findingId": finding["id"],
        "explanation": f"{rule['whyItMatters']} {finding['message']}",
        "recommendation": f"Review the flagged evidence and update the code or design to satisfy {rule['id']}: {rule['description']}",
        "source": "STUB",
    }
    if reason:
        result["fallbackReason"] = reason
    return result


def build_user_prompt(finding: dict[str, Any], rule: dict[str, Any]) -> str:
    payload = {
        "rule": {
            "id": rule["id"],
            "name": rule["name"],
            "whyItMatters": rule["whyItMatters"],
        },
        "finding": {
            "status": finding["status"],
            "severity": finding["severity"],
            "message": finding["message"],
            "evidence": finding.get("evidence", []),
        },
    }
    return (
        f"{json.dumps(payload, indent=2)}\n\n"
        "Explain why this matters and how to fix it in two or three sentences."
    )


def strip_code_fences(text: str) -> str:
    stripped = text.strip()
    if stripped.startswith("```"):
        lines = stripped.splitlines()
        if lines and lines[0].startswith("```"):
            lines = lines[1:]
        if lines and lines[-1].strip() == "```":
            lines = lines[:-1]
        return "\n".join(lines).strip()
    return stripped


def has_unlisted_file_paths(reply_text: str, evidence: list[dict[str, Any]]) -> list[str]:
    allowed_paths = {item["file"] for item in evidence if isinstance(item, dict) and item.get("file")}
    mentioned = set(FILE_PATH_RE.findall(reply_text))
    return sorted(p for p in mentioned if p not in allowed_paths)


def explain_finding(finding: dict[str, Any], rule: dict[str, Any]) -> tuple[dict[str, Any], str]:
    load_dotenv(ROOT / ".env")
    api_key = os.environ.get("GROQ_API_KEY", "").strip()
    base_url = os.environ.get("GROQ_BASE_URL", "https://api.groq.com/openai/v1").strip()
    model = os.environ.get("GROQ_MODEL", "openai/gpt-oss-20b").strip()

    if not api_key:
        return build_stub(finding, rule, "GROQ_API_KEY is not set"), model

    schema = load_json(AI_SCHEMA_PATH)
    validator = Draft202012Validator(schema)

    try:
        client = OpenAI(api_key=api_key, base_url=base_url, timeout=20.0)
        response = client.responses.create(
            model=model,
            instructions=SYSTEM_INSTRUCTIONS,
            input=build_user_prompt(finding, rule),
        )
        raw_text = response.output_text or ""
        parsed = json.loads(strip_code_fences(raw_text))
    except Exception as exc:
        return build_stub(finding, rule, f"Groq API call or JSON parse failed: {exc}"), model

    errors = sorted(validator.iter_errors(parsed), key=lambda e: list(e.path))
    if errors:
        return build_stub(finding, rule, f"Schema validation failed: {errors[0].message}"), model

    combined_text = f"{parsed['explanation']} {parsed['recommendation']}"
    extra_paths = has_unlisted_file_paths(combined_text, finding.get("evidence", []))
    if extra_paths:
        return build_stub(finding, rule, f"Reply mentioned unlisted file path(s): {extra_paths}"), model

    return {
        "findingId": finding["id"],
        "explanation": parsed["explanation"],
        "recommendation": parsed["recommendation"],
        "source": "AI",
    }, model


def main() -> int:
    parser = argparse.ArgumentParser(description="Explain a SoftCode finding via Groq API.")
    parser.add_argument("--findings", type=Path, default=DEFAULT_FINDINGS_PATH)
    parser.add_argument("--rule-id", default="ARCH-02")
    parser.add_argument("--save", type=Path, default=None, help="Optional path to save example output JSON.")
    parser.add_argument("--smoke-test", action="store_true", help="Run the simple Groq Responses API prompt test.")
    args = parser.parse_args()

    load_dotenv(ROOT / ".env")
    if args.smoke_test:
        client = OpenAI(
            api_key=os.environ.get("GROQ_API_KEY"),
            base_url=os.environ.get("GROQ_BASE_URL", "https://api.groq.com/openai/v1"),
            timeout=20.0,
        )
        response = client.responses.create(
            input="Explain the importance of fast language models",
            model=os.environ.get("GROQ_MODEL", "openai/gpt-oss-20b"),
        )
        print(response.output_text)
        return 0

    findings_doc = load_json(args.findings)
    finding = next((f for f in findings_doc["items"] if f["ruleId"] == args.rule_id), None)
    if finding is None:
        print(f"No finding with ruleId={args.rule_id} in {args.findings}", file=sys.stderr)
        return 1

    rule = load_json(RULES_DIR / f"{args.rule_id}.json")
    result, model = explain_finding(finding, rule)

    print(json.dumps(result, indent=2))

    if args.save:
        record = {
            "recordedAt": dt.datetime.now(dt.timezone.utc).isoformat().replace("+00:00", "Z"),
            "provider": "Groq",
            "baseUrl": os.environ.get("GROQ_BASE_URL", "https://api.groq.com/openai/v1"),
            "model": model,
            "endpoint": "responses",
            "ruleId": rule["id"],
            "result": result,
        }
        args.save.parent.mkdir(parents=True, exist_ok=True)
        with args.save.open("w", encoding="utf-8") as f:
            json.dump(record, f, indent=2)
            f.write("\n")
        print(f"\nSaved record to {args.save}", file=sys.stderr)

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
