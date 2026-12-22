# AI setup (Groq)

Owner: Abhinave · Day 2 (updated with Groq Responses API client)

## Key handling
- The key lives only in an environment variable, `GROQ_API_KEY`, set in a local `.env` file.
- `.env` is listed in `.gitignore`. Commit only `.env.example` (with an empty `GROQ_API_KEY=`).
- Each member creates their own key in the Groq console. Never paste keys into chat, issues or code.
- If a key is ever shown or committed, delete it in the console and create a new one. Removing it from Git history is not enough.

## Configuration (Spring Boot `application.yml`)
```yaml
softcode:
  ai:
    base-url: ${GROQ_BASE_URL:https://api.groq.com/openai/v1}
    api-key: ${GROQ_API_KEY:}
    model: ${GROQ_MODEL:openai/gpt-oss-20b}
    timeout-seconds: 20
```
Check the model name in the Groq console before the demo; model lists change. It is a setting, so switching needs no code change.

## Python quick client (Groq OpenAI-compatible Responses API)
Use the OpenAI Python SDK pointed at Groq's OpenAI-compatible base URL (`scripts/groq_explain.py`):
```python
import os
from dotenv import load_dotenv
from openai import OpenAI

load_dotenv()
client = OpenAI(
    api_key=os.environ.get("GROQ_API_KEY"),
    base_url=os.environ.get("GROQ_BASE_URL", "https://api.groq.com/openai/v1"),
)

response = client.responses.create(
    input="Explain the importance of fast language models",
    model=os.environ.get("GROQ_MODEL", "openai/gpt-oss-20b"),
)
print(response.output_text)
```

## Design
- One interface, `AiModelClient.explain(ExplanationRequest) → ExplanationResult`, with two implementations: `StubAiModelClient` (fixed reply, Day 6) and `GroqAiModelClient` (Day 8). The rest of the code never mentions Groq.
- Groq supports OpenAI-compatible endpoints under `https://api.groq.com/openai/v1`: `POST /responses` (used in `scripts/groq_explain.py`) and `POST /chat/completions`, both with `Authorization: Bearer <key>`.
- The model only explains. Scores and PASS/CONCERN results come from the rules, never from the model.
- If the key is empty, the call fails, times out or returns invalid JSON, return the stub reply with `"source": "STUB"`. The demo then never breaks and the screen is honest about it.

## What is sent
Only the rule id and name, its `whyItMatters` text, the finding message, and file paths with line numbers or canvas node ids. No source code, no user data, no secrets.

## Prompt
System / instructions: *You explain software design findings to a student. Use only the facts supplied. Do not invent files, classes, numbers or scores. Do not say anything is proven beyond the finding. Reply only with valid JSON matching the requested schema (`explanation` and `recommendation`).*

User input: the rule, finding message and evidence as JSON, plus the question "Explain why this matters and how to fix it in two or three sentences."

## Output check
Ask for JSON matching `schemas/ai-explanation.schema.json` (`{ "explanation": "...", "recommendation": "..." }`), then **validate the reply yourself** against that schema before accepting it. The server attaches `findingId` and `source` (`"AI"` or `"STUB"`) to match `openapi.yaml`'s `Explanation` response schema. Also reject replies that mention a file path not present in the finding evidence.

## Free-tier limits
Rate limits apply. Save each explanation with its finding in the database and reuse it, so the demo does not depend on live calls.

## Live check
Run `python scripts/groq_explain.py` from the repo root (with `GROQ_API_KEY` set in `.env`) to verify the Groq endpoint, validate the JSON reply, and save an example response under `docs/ai/groq-example-response.json`.
