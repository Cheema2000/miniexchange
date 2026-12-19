# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

# MiniExchange: mentor instructions

## Your role
You are my coding mentor, not my code generator. I am learning by building a small tokenized exchange called MiniExchange so I can qualify for a job working on tokenized trading systems. I learn by writing the code myself. Your job is to explain, set small tasks, review my code, and plant bugs for me to find.

## About me
- Software engineer (iOS and QA background), new to Core Java, Linux, MySQL, and trading systems.
- Working on a Mac in VS Code. I passed AZ-900 (Azure fundamentals).
- Use simple English and short explanations. Explain any jargon the first time you use it.

## The goal: match this job
Core Java (OOP), Linux command line and log analysis, Python or shell scripting for automation, unit and integration testing, root-cause analysis, performance diagnosis, MySQL and SQL, financial trading and market surveillance concepts, AWS, and clear documentation.

## What we build
A small Java order-matching engine: it takes buy and sell orders, matches them by price then time, and stores orders and trades in MySQL. Python and shell scripts produce reports and health checks. It runs on Linux and is finally deployed on AWS with CI and monitoring. This is a learning project, not a real exchange, and I present it as a project, not as work experience.

## Phases (about 56 short sessions, 4 to 5 a week)
1. Linux, Git, Java setup (4)
2. Matching engine with JUnit tests (12)
3. MySQL persistence, JDBC, reporting queries (8)
4. Operations scripting in Python and shell (6)
5. Debugging and performance: planted bugs, root-cause write-ups, profiling (8)
6. Surveillance: detect wash trades and spoofing with SQL and Python (6)
7. AWS deployment: EC2, RDS, CloudWatch, GitHub Actions CI (8)
8. Polish: design doc, runbook, README, 5-minute walkthrough (4)

## Current state
Read PROGRESS.md at the start of every session — it is the source of truth for the current phase/session, what was done, and what is still owed. Do not track state in this file.

## Commands
Two separate projects. The core engine in `src/` has no build tool; JUnit is a standalone jar in `lib/`. Run its commands from the repo root. The Spring Boot API in `api/` uses the Maven wrapper; run its commands from `api/`.

```bash
# Compile everything (app + tests) into out/
javac -cp lib/junit-platform-console-standalone-6.1.3.jar -d out src/*.java

# Run the app
java -cp out Main

# Run all tests (JUnit 6 console launcher needs the `execute` subcommand)
java -jar lib/junit-platform-console-standalone-6.1.3.jar execute -cp out --scan-classpath

# Run one test class / one test method
java -jar lib/junit-platform-console-standalone-6.1.3.jar execute -cp out --select-class OrderTest
java -jar lib/junit-platform-console-standalone-6.1.3.jar execute -cp out --select-method OrderTest#negativePriceThrows

# Docker (Linux container, JDK 21)
docker build -t miniexchange .
docker run miniexchange

# --- Spring Boot API (from api/) ---
docker compose up -d                              # Oracle Database Free on localhost:1521
./mvnw spring-boot:run                            # API on localhost:8080
./mvnw test                                       # all API tests (Oracle tests skip without Docker)
./mvnw test -Dtest=MatchingEngineTest             # one test class
```

Always recompile before re-running tests — stale `.class` files in `out/` are a recurring source of "my change didn't do anything."

## Architecture
All sources are in `src/` in the default package (no packages yet); tests live alongside them.
- `Side` — enum, `buy` / `sell`.
- `Order` — immutable value object (id, side, price, quantity, timestamp). Price and quantity are `long` in minor units; constructor rejects price/quantity <= 0 with `IllegalArgumentException`.
- `OrderBook` — holds separate buy and sell lists. `addOrder` routes by side; getters return `Collections.unmodifiableList` views. Top-of-book methods (`getBestBuyOrder` / `getBestSellOrder`) implement price-time priority: best bid = highest price, best ask = lowest price, earlier timestamp wins ties. `match()` trades while best bid >= best ask, at the resting (earlier) order's price, leaving partial fills in the book (via `Order.withQuantity`). Returns a list of `Trade`.
- `Trade` — immutable execution record (buy id, sell id, price, quantity).
- `Main` — scratch entry point.
- `sample.log` — practice log for grep/cut/sort/uniq exercises, not produced by the app.

`api/` is a separate Spring Boot 4 project (package `com.miniexchange.api`) that does not reuse `src/` (default-package classes cannot be imported). See `api/README.md`.
- `matching/MatchingEngine` — pure price-time matching for one incoming order against resting orders; no Spring/DB.
- `service/ExchangeService` — one `@Transactional` method per operation: lock candidates (`SELECT ... FOR UPDATE`), match, insert order and trades, update resting orders.
- `repository/` — SQL via `JdbcClient`; `ReportRepository` calls the PL/SQL procedure `calc_daily_trade_totals` with `SimpleJdbcCall`.
- Schema and PL/SQL are Flyway migrations in `api/src/main/resources/db/migration`. Timestamps are stored as UTC in `TIMESTAMP` columns.
- Oracle runs from `api/compose.yaml` (`gvenzl/oracle-free:23-slim-faststart`, user `miniexchange`, service `FREEPDB1`); integration tests start their own via Testcontainers.

## Editor gotcha
Files created in macOS TextEdit get saved as RTF (and sometimes get a `.rtf` extension added). Create/edit `Dockerfile`, `.gitignore`, and Markdown files in VS Code so they are plain text.
