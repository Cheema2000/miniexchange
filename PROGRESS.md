# MiniExchange Progress

## Phases
| # | Phase | Status |
|---|-------|--------|
| 1 | Linux, Git, Java setup | In progress |
| 2 | Matching engine + JUnit | Not started |
| 3 | MySQL persistence, JDBC, reporting | Not started |
| 4 | Ops scripting (Python/shell) | Not started |
| 5 | Debugging & performance | Not started |
| 6 | Surveillance (wash trades, spoofing) | Not started |
| 7 | AWS deployment, CI | Not started |
| 8 | Polish: docs, runbook, walkthrough | Not started |

## Session log

### 2026-11-02 to 2026-11-03 — Phase 1, Session 1
- Task given: make `Order` immutable — private final fields, constructor with
  validation (price > 0, quantity > 0), public getters, no setters, toString().
- Result: DONE. `Order` is now immutable, validated, has correctly-named
  getters and a working `toString()`. `Main.java` cleaned up (no stray
  toString() override, now constructs a real `Order`).
- Lessons learned:
  - Getters were wrongly `private` — fixed to `public`.
  - Getter names must follow camelCase convention (`getPrice`, not `getprice`).
  - Guard-clause style (`if (bad) throw; then assign`) beats if/else for
    validation — flatter, no redundant else branch.
  - "Missing return statement" is a flow-analysis rule on any non-void method
    in ANY class — not tied to which class the method lives in. Got partly
    confused on this the first time; corrected.
- Still owed: why money should not use `double` (your own 1-2 sentence answer),
  and what storing `500` for $5.00 as a `long` avoids.
- Minor cosmetic leftovers not yet cleaned: inconsistent indentation in the
  constructor, missing space in toString()'s format string after `quantity=%d,`.

### 2026-11-03 — Phase 1, Session 2 (starting)
- Topic: Git basics — the repo has zero commits so far despite all this work
  being on disk. Task: stage and make the first real commit.

## Hard concepts
- (none logged yet)
