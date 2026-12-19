# MiniExchange

**A small stock-exchange order-matching engine in Java: Spring Boot REST API, Oracle Database, PL/SQL, Docker, and 42 automated tests.**

MiniExchange accepts buy and sell orders, matches them by **price-time priority** (the same core rule real exchanges use), records every trade in Oracle, and produces a daily trading report with a PL/SQL stored procedure.

> This is a personal learning project, built to learn how trading systems work from the inside. It is not a production exchange.

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-brightgreen)
![Oracle](https://img.shields.io/badge/Oracle-Database%2023ai%20Free-red)
![PL/SQL](https://img.shields.io/badge/PL%2FSQL-stored%20procedure-red)
![Tests](https://img.shields.io/badge/tests-42%20passing-success)
![Docker](https://img.shields.io/badge/Docker-Testcontainers-blue)

---

## Highlights

- **Matching engine.** Price-time priority, partial fills, trades priced at the resting order's price, and large orders that sweep several price levels.
- **REST API (Spring Boot 4).** Place, query and cancel orders; view the live order book; list trades; get daily reports. Errors come back as standard RFC 9457 problem-details JSON.
- **Oracle + PL/SQL.** The schema is versioned with Flyway. A stored procedure, `calc_daily_trade_totals`, returns trade count, volume, notional value, and the low and high price for any day.
- **Safe under concurrency.** Each order is one database transaction, and `SELECT … FOR UPDATE` row locks stop two requests from filling the same order twice.
- **Correct money handling.** Prices are `long` values in minor units (cents), never `double`, so there are no floating-point rounding errors.
- **Tested at three levels.** Pure unit tests for the matching rules, web-layer tests with Mockito, and integration tests against a **real Oracle database in Docker** (Testcontainers).
- **Operations-friendly.** Grep-able structured logs (`ORDER_ACCEPTED`, `TRADE`), an Actuator health endpoint, and Docker Compose for local setup.

---

## Architecture

```mermaid
flowchart LR
    Client[Client / curl] -->|JSON over HTTP| C[REST Controllers<br/>validation, errors]
    C --> S[ExchangeService<br/>@Transactional]
    S -->|1. lock matching orders<br/>SELECT ... FOR UPDATE| R[(Oracle Database 23ai Free)]
    S -->|2. match| E[MatchingEngine<br/>pure Java, price-time priority]
    S -->|3. save order, trades,<br/>update resting orders| R
    C -->|daily report| P[ReportRepository<br/>SimpleJdbcCall]
    P -->|CALL| PL[[PL/SQL<br/>calc_daily_trade_totals]]
    PL --- R
```

| Layer | What it does |
|-------|--------------|
| `web/` | REST endpoints, request validation (`@Valid`, `@Positive`), problem-details errors |
| `service/` | One transaction per operation: lock, match, persist |
| `matching/` | The matching algorithm, with no framework or database code, so it is easy to test |
| `repository/` | Plain SQL with Spring `JdbcClient`; PL/SQL call with `SimpleJdbcCall` |
| `db/migration/` | Flyway scripts: tables, constraints, indexes, the stored procedure |

---

## Demo

This output is from a real run against Oracle. Two sell orders rest in the book, then one buy order for 12 shares sweeps both price levels:

```bash
curl -X POST localhost:8080/api/orders -H 'Content-Type: application/json' \
     -d '{"side":"SELL","price":10000,"quantity":10}'      # 10 @ 100.00
curl -X POST localhost:8080/api/orders -H 'Content-Type: application/json' \
     -d '{"side":"SELL","price":10050,"quantity":5}'       #  5 @ 100.50
curl -X POST localhost:8080/api/orders -H 'Content-Type: application/json' \
     -d '{"side":"BUY","price":10050,"quantity":12}'       # buy 12, up to 100.50
```

```json
{
  "order":  { "id": 3, "side": "BUY", "price": 10050, "quantity": 12,
              "remainingQuantity": 0, "status": "FILLED" },
  "trades": [
    { "buyOrderId": 3, "sellOrderId": 1, "price": 10000, "quantity": 10 },
    { "buyOrderId": 3, "sellOrderId": 2, "price": 10050, "quantity": 2 }
  ]
}
```

The cheapest seller is filled first, and each trade uses the seller's price. 3 shares at 100.50 stay in the book:

```bash
curl localhost:8080/api/book
# {"bids":[],"asks":[{"price":10050,"quantity":3,"orderCount":1}]}

curl localhost:8080/api/reports/daily-totals      # calculated by the PL/SQL procedure
# {"date":"2026-12-19","tradeCount":2,"totalQuantity":12,
#  "totalNotional":120100,"lowPrice":10000,"highPrice":10050}
```

And the application log, ready for `grep`:

```
ORDER_ACCEPTED id=3 side=BUY price=10050 quantity=12
TRADE id=1 buyOrderId=3 sellOrderId=1 price=10000 quantity=10
TRADE id=2 buyOrderId=3 sellOrderId=2 price=10050 quantity=2
```

---

## API

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/orders` | Place a limit order. It matches right away; the rest stays in the book |
| `GET` | `/api/orders?status=OPEN` | List orders, optionally filtered by status |
| `GET` | `/api/orders/{id}` | One order and its trades (`404` if not found) |
| `DELETE` | `/api/orders/{id}` | Cancel an active order (`409` if already filled or cancelled) |
| `GET` | `/api/book?depth=10` | Order book: bids and asks grouped by price |
| `GET` | `/api/trades?date=YYYY-MM-DD` | Trades for a day (UTC) |
| `GET` | `/api/reports/daily-totals?date=YYYY-MM-DD` | Daily totals from the PL/SQL procedure |
| `GET` | `/actuator/health` | Health check, including the database connection |

---

## The PL/SQL procedure

```sql
CREATE OR REPLACE PROCEDURE calc_daily_trade_totals (
    p_trade_date     IN  DATE,
    p_trade_count    OUT NUMBER,
    p_total_quantity OUT NUMBER,
    p_total_notional OUT NUMBER,
    p_low_price      OUT NUMBER,
    p_high_price     OUT NUMBER
) AS ...
```

Design choices:
- **Index-friendly date filter.** `executed_at >= day AND executed_at < day + 1` instead of `TRUNC(executed_at) = day`, which would stop Oracle from using the index.
- **Input validation.** A null date raises `ORA-20001` with `RAISE_APPLICATION_ERROR`.
- **Sensible empty results.** Zero totals and `NULL` low and high on days with no trades.
- **Data integrity in the database.** `CHECK` constraints and foreign keys back up the Java validation.

Full source: [`api/src/main/resources/db/migration/V2__calc_daily_trade_totals.sql`](api/src/main/resources/db/migration/V2__calc_daily_trade_totals.sql)

---

## Testing

| Suite | Tests | What it proves |
|-------|------:|----------------|
| `MatchingEngineTest` | 13 | Price priority, time priority, partial fills, multi-level sweeps, edge cases |
| `OrderControllerTest` | 9 | HTTP status codes, validation, error JSON (`@WebMvcTest` + Mockito) |
| `ExchangeApiIntegrationTest` | 5 | Full flow on **real Oracle** in Docker: migrations, locking, PL/SQL results |
| Core engine (`src/`) | 15 | The original plain-Java order book and matching (JUnit 6) |
| **Total** | **42** | All passing |

```bash
cd api && ./mvnw test          # needs Docker running for the Oracle tests
```

---

## Run it yourself

Requirements: Java 21+ and Docker. No Maven install is needed, because the project includes the Maven wrapper.

```bash
git clone https://github.com/Cheema2000/miniexchange.git
cd miniexchange/api
docker compose up -d            # starts Oracle Database Free (about 1 minute the first time)
./mvnw spring-boot:run          # Flyway creates the schema; API on http://localhost:8080
```

More detail, including how to call the procedure from SQL*Plus, is in [`api/README.md`](api/README.md).

---

## Project structure

```
miniexchange/
├── src/          Core engine in plain Java: Order, OrderBook, Trade + JUnit tests
├── lib/          JUnit standalone jar for the core engine (no build tool there)
├── Dockerfile    Runs the core engine in a Linux container
├── sample.log    Practice exchange log for Linux log analysis (grep/cut/sort/uniq)
└── api/          Spring Boot + Oracle REST API
    ├── src/main/java/com/miniexchange/api/   domain, matching, repository, service, web
    ├── src/main/resources/db/migration/      Flyway SQL + PL/SQL
    ├── src/test/java/...                     unit, web and integration tests
    └── compose.yaml                          local Oracle database
```

---

## What I learned

**Trading-system concepts**
- How an order book works: bids, asks, best bid and offer, and why the spread exists.
- **Price-time priority.** The better price always goes first, and at the same price, the earlier order goes first.
- Why the trade price is the *resting* order's price, and how partial fills and multi-level sweeps work.
- Notional value and daily volume, the building blocks of market reporting and surveillance.

**Java and software design**
- Immutable objects (`private final` fields, no setters, validation in constructors), and returning a *copy* when state changes.
- Why money must never be a `double`: use `long` minor units.
- Encapsulation leaks: a `final` list field can still be changed through its getter unless you return `Collections.unmodifiableList`.
- Keeping business logic (the matching engine) free of frameworks so it can be tested in milliseconds.

**Spring Boot and databases**
- Layered REST design (controller → service → repository), bean validation, and consistent error responses.
- **Transactions.** Saving an order, its trades and the updates to matched orders all together, or not at all.
- **Concurrency.** Row-level locking with `SELECT … FOR UPDATE` to prevent double-fills.
- Writing and calling a **PL/SQL stored procedure** with IN and OUT parameters, and why the date filter must be index-friendly.
- Versioning a schema with Flyway, and storing times consistently in UTC.

**Testing and debugging**
- Testing at the right level: pure unit tests, web-slice tests with mocks, and integration tests against the real database.
- A test that was written in the "lucky" order can pass by accident. I re-ordered inputs to prove that time priority really works.
- Silent failures: stale `.class` files after an edit, or a missing `@Test` annotation, cause no error but nothing runs.
- Root-causing a Docker failure: a full disk made Docker's storage read-only and corrupted a partial image download.

**Linux, Git and tooling**
- Log analysis pipelines such as `grep ERROR app.log | cut -d' ' -f6 | sort | uniq -c`, and why `uniq` needs `sort` first.
- Git staging (`MM` means staged, then changed again), meaningful commit messages, and `.gitignore`.
- Mac vs Linux differences: macOS Git ignores filename case by default, so `Out/` matched `out/` on my Mac but would fail on Linux CI.
- Running Java in Docker, and using Testcontainers to start a throwaway database for tests.

---

## Roadmap

- [ ] GitHub Actions CI to run all tests on every push
- [ ] Deploy to AWS (EC2 + RDS) with CloudWatch monitoring
- [ ] Market surveillance: detect wash trades and spoofing with SQL and Python
- [ ] Python and shell scripts for health checks and daily reports
- [ ] Market orders and order expiry
