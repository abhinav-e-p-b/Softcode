# Literature Survey: Platform Comparison

Day 5 (25 December 2026) · Owner: Abhinave · Phase 1 deliverable

This one-page comparison positions **SoftCode** alongside established coding practice, static analysis, and system-design platforms. It supports both Interim Evaluation 1 (novelty & scope) and the Guide's literature survey mark.

---

## Comparison Table

| Dimension | LeetCode / HackerRank | CodeSignal / Codility | SonarQube | ArchUnit | System-Design Prep (ByteByteGo / Excalidraw) | **SoftCode (Phase 1)** |
| --- | --- | --- | --- | --- | --- | --- |
| **Primary focus** | Algorithmic problem solving (DSA) | Automated hiring tests & project tasks | Code quality, bugs, security smells | Java architecture unit-test rules | Visual learning & freehand diagrams | Architecture & design evaluation for Spring Boot projects |
| **Input accepted** | Single-file code snippet | Single/multi-file repo in browser IDE | Full repository / CI scan | Compiled Java bytecode (`.class`) | Manual diagram (no machine grading) | Spring Boot **ZIP upload** + structured **canvas graph** |
| **Checks layering / architecture** | No | Rarely (usually I/O tests) | Partial (dependency smells / cycles) | **Yes** (code-level rules in Java) | Manual / rubric-based | **Yes** (deterministic `ARCH-01`, `ARCH-02`) |
| **Checks system design diagrams** | No (text/MCQ on some plans) | No | No | No | No automated rule checking | **Yes** (deterministic `SCALE-01`, `SCALE-02`) |
| **Evidence / traceability** | Test case pass/fail output | Test case / rubric score | File & line issue highlights | Failing class/member list | None (self-review) | **File + line range** (`CODE`) and **`nodeIds`** (`DESIGN`) |
| **Explainable scoring** | Pass ratio / runtime percentile | Proprietary score | Quality Gate (A–E ratings) | Pass / fail assertion | None | **Explicit formula** (`100 − 30×HIGH − 15×MEDIUM`, min `0`, `UNKNOWN` shown separately) |
| **AI explanations** | Hints/chat (select paid tiers) | Limited / proprietary | Optional remediation hints | No | External tools only | Grounded, **optional explanation** tied to a single deterministic finding (stub + Groq) |
| **Setup cost for candidates** | Zero (browser) | Zero (browser) | Server/CI configuration | Must write Java test code | Freeform drawing | Edit in local IDE, upload ZIP, draw 4-node canvas |

---

## Key Gaps SoftCode Addresses

1. **Algorithms vs. architecture:** Coding platforms verify *output correctness* on isolated functions, not whether a Spring Boot project respects clean layered architecture (`Controller → Service → Repository`).
2. **Quality tools vs. learning feedback:** Static analyzers like SonarQube and ArchUnit target production CI pipelines and require developer setup or hand-written test rules. SoftCode packages architecture rules as guided challenges with candidate-friendly scores.
3. **Unchecked system-design diagrams:** Popular system-design tools let candidates draw diagrams, but offer no deterministic rule checking or traceability back to specific nodes (`nodeIds`).
4. **Grounded AI instead of black-box grading:** Rather than asking an LLM to invent a score, SoftCode runs deterministic rules first (`PASS` / `CONCERN` / `UNKNOWN`) and uses AI only to *explain* a specific finding with evidence.

---

## Phase 1 Limitations & Honest Positioning

- SoftCode Phase 1 covers **4 rules** (`ARCH-01`, `ARCH-02`, `SCALE-01`, `SCALE-02`), **4 canvas node types**, and **ZIP upload** (no GitHub sync, sandbox execution, or browser editor yet).
- The score weights (`30` for `HIGH`, `15` for `MEDIUM`) are project design choices, not empirically calibrated benchmarks.
- Rule precision and recall evaluation against labelled test projects is planned for Phase 3.

---

## References (to cite in final report)

- **LeetCode** — *https://leetcode.com* (algorithmic coding & interview preparation)
- **HackerRank** — *https://www.hackerrank.com* (technical assessments & coding challenges)
- **CodeSignal** — *https://codesignal.com* (skills-based engineering assessments)
- **SonarQube** — *https://www.sonarsource.com/products/sonarqube/* (static code analysis & quality gates)
- **ArchUnit** — *https://www.archunit.org* (Java architecture testing library)
- **ByteByteGo / Excalidraw** — *https://bytebytego.com*, *https://excalidraw.com* (system-design learning & diagramming)
