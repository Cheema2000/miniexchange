# MiniExchange Progress

## Phases
| # | Phase | Status |
|---|-------|--------|
| 1 | Linux, Git, Java setup | Done (4/4 sessions) |
| 2 | Matching engine + JUnit | In progress (5/12) |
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

### 2026-11-03 to 2026-11-04 — Phase 1, Session 2
- Topic: Git basics (status, staged vs untracked vs committed, commit messages).
- Result: DONE. Found `src/*.java` were already committed via SourceTree
  under message "code update" (bad message, flagged as an anti-pattern).
  `CLAUDE.md` + `PROGRESS.md` committed separately as "adding mentor files".
  Working tree clean.
- Lessons learned:
  - 3 file states: untracked / staged / committed. `git status` only shows
    the first two — a file with no diff against HEAD shows up nowhere.
  - Commit messages should describe WHAT changed, not "code update"/"wip".
  - `.gitignore` is the correct tool for "don't track this file" — not just
    leaving it perpetually untracked. (Discussed, not used — decided to
    commit CLAUDE.md and PROGRESS.md after all.)
  - Caught myself running `git add` on the student's behalf — corrected per
    the "terminal, not the run button" rule; student typed the commit.
- Still owed: why money should not use `double` (1-2 sentence answer), what
  storing `500` for $5.00 as a `long` avoids.

### 2026-11-04 to 2026-11-05 — Phase 1, Session 3
- Topic: Linux command line for log analysis — grep, wc -l, grep -c, cut,
  sort, uniq -c. Practiced against a sample exchange log (`sample.log`).
- Result: DONE. Built a full pipeline from scratch:
  `grep ERROR sample.log | cut -d' ' -f6 | sort | uniq -c` to count
  rejection reasons — directly relevant to market-surveillance-style
  log analysis.
- Lessons learned:
  - `cut -d' ' -fN` fields are counted from 1; miscounted once (said field 3
    for an id that was actually field 5), corrected by counting the line
    by hand.
  - `grep X | cut` restricts to lines containing X *before* cut ever runs —
    can't recover other values after that filter. Confused once, corrected.
  - `sort` does NOT count — it only groups identical lines together.
    `uniq -c` is what counts, but only over *adjacent* identical lines.
    Verified by running `uniq -c` without `sort` first and seeing `1,1,1`
    instead of `2,1`. This clicked after seeing the real output.
- Still owed: why money should not use `double` (1-2 sentence answer), what
  storing `500` for $5.00 as a `long` avoids.

### 2026-11-11 to 2026-11-14 — Phase 2, Session 1-2
- Topic: JUnit 5 setup (standalone console jar, no build tool yet) and first
  real tests for `Order`'s constructor validation.
- Result: DONE. 3 passing tests in `OrderTest.java`: negative price throws,
  zero/negative quantity throws, valid order stores all 5 fields correctly.
- Lessons learned:
  - JUnit 6.x console launcher CLI changed from `--scan-classpath` alone to
    needing the `execute` subcommand first — docs online may show the old form.
  - Edit -> compile -> run, every time. Ran stale `.class` output twice after
    editing source without recompiling first; looked like "nothing changed."
  - A method missing `@Test` is NOT a compile error — it's just an ordinary
    method JUnit never discovers or calls. Silent skip, not a loud failure.
- Still owed: why money should not use `double` (now understood, not yet
  restated in own words in one sentence), explain-it-back on why missing
  `@Test` doesn't trigger a compiler error.

### 2026-11-16 to 2026-11-20 — Phase 2, Session 3
- Topic: `OrderBook` skeleton — two lists (buy/sell), `addOrder` routing,
  encapsulation around the getters, plus `OrderBookTest`.
- Result: DONE. 4 passing tests total project-wide. `OrderBook` has
  `private final` buy/sell lists, `addOrder(Order)` routes by side, getters
  return `Collections.unmodifiableList(...)` (a live view, not a snapshot)
  so external code can't mutate internal state directly.
- Lessons learned:
  - Mispredicted 3 `addOrder` calls would produce size 6 total (each call
    only ever adds to ONE list, not both) — corrected.
  - First getter fix only added `final` to fields but still returned the
    live mutable list — `final` stops reassignment, not content mutation.
    Had to be told twice to actually wrap the return in
    `Collections.unmodifiableList`.
  - `assertthrows` (lowercase) is not a compile error from the method
    itself existing wrong-case — it's "cannot find symbol," since Java
    method names are case-sensitive and static imports don't fuzzy-match.
  - Noted for later: one test method doing 5 unrelated assertions makes
    failures harder to localize; prefer one behavior per test going forward.
- Next up: the actual price-time priority matching algorithm in `OrderBook`.

### 2026-11-20 to 2026-11-25 — Phase 2, Session 4
- Topic: top of book — `getBestBuyOrder` (highest price) and
  `getBestSellOrder` (lowest price), earlier timestamp wins ties
  (price-time priority). Plus a root `.gitignore` and a proper commit.
- Result: DONE. 7 passing tests. Committed as ca89339 "Add OrderBook with
  best bid/ask, JUnit tests, Dockerfile and .gitignore".
- Lessons learned:
  - Used streams `.max()` / `.min()` with a comparator instead of a manual
    loop — good initiative. Got the timestamp direction right on both sides
    (reversed for `.max()`, natural for `.min()`).
  - First version of the sell side had no tie-break at all.
  - A failing test can mean the TEST is wrong: expected the later buy order
    to win, but the code was right (earlier wins).
  - Tie-break tests first added the earlier order first, so they could pass
    by accident. Fixed by adding the later order first.
  - `.gitignore` belongs in the repo root; first put it in `src/`. Wrote
    `Out/` — only matched because macOS git has `core.ignorecase=true`;
    would fail on Linux/CI. Fixed to `out/`.
  - `git add .` before saving `.gitignore` left it unstaged; `MM` status
    means staged, then modified again.
- Still owed: empty-book decision (`null` vs `IllegalStateException`) with a
  reason. First answer said returning null "handles the exception" — it
  doesn't; no exception is thrown.
- Known issue: `docker build` is broken — the Dockerfile compiles
  `src/*.java` without the JUnit jar, and test files now live in `src/`.
- Next up: matching — when best bid >= best ask, produce a trade.

### 2026-12-19 — Phase 2, Session 5 + side project: Spring Boot / Oracle API
- Mentor rules were removed from CLAUDE.md; on request, Claude WROTE this
  session's code (not typed by me). I must be able to explain every file
  before putting it on a resume or talking about it in an interview.
- Core engine (`src/`):
  - `OrderBook.match()` — trades while best bid >= best ask, at the resting
    (earlier) order's price; partial fills stay in the book.
  - New immutable `Trade`; `Order.withQuantity()` returns a copy instead of
    mutating. 8 new tests in `MatchingTest` (15 total, all passing).
  - Dockerfile fixed: copies `lib/` and compiles with the JUnit jar.
  - `Main` now demonstrates a real match; no more duplicate ids.
- New `api/` project: Spring Boot 4.2 REST API on Oracle Database Free 23ai
  (successor to Oracle XE), Flyway migrations, PL/SQL procedure
  `calc_daily_trade_totals`, `SELECT ... FOR UPDATE` row locking,
  `@Transactional` order placement, problem-details errors, Actuator health.
  Targets: ResMed and CIBC Java applications (Java backend + Oracle + PL/SQL).
- Verified: 22 API tests pass (13 matching-engine unit tests, 9 web-layer
  tests with a mocked service).
- NOT verified yet: the 5 Oracle integration tests and running the API
  against a real database — the Mac disk was full (527 MB free), so Docker
  could not pull the Oracle image. Re-run `./mvnw test` in `api/` after
  freeing ~5 GB.
- To study next (in this order): `MatchingEngine` → `ExchangeService`
  (why one transaction, why FOR UPDATE) → `V2__calc_daily_trade_totals.sql`
  (OUT params, half-open date range vs TRUNC) → `ReportRepository`
  (SimpleJdbcCall) → `OrderControllerTest` (@WebMvcTest + @MockitoBean).
- Still owed: empty-book decision (`null` vs exception) with a reason.

## Hard concepts
- Silent-failure traps (stale bytecode, missing annotations) over loud
  compiler errors — needs repetition to become a reflex check.
- Encapsulation leaks via getters returning live mutable internals — took
  two passes to land; watch for this recurring in future classes.
