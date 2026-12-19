# MiniExchange API

A Spring Boot REST API for the MiniExchange order-matching engine. It stores orders and trades in
**Oracle Database Free 23ai** (Oracle's free edition, the successor to Oracle XE), and calculates
daily trade totals with a **PL/SQL stored procedure**.

This is a learning project, not a real exchange.

## Stack

| Part | Choice |
|------|--------|
| Language | Java 21 |
| Framework | Spring Boot 4.2 (Spring MVC, JDBC `JdbcClient`, Validation, Actuator) |
| Database | Oracle Database Free 23ai in Docker (`gvenzl/oracle-free`) |
| Schema | Flyway migrations (`src/main/resources/db/migration`) |
| PL/SQL | `calc_daily_trade_totals` procedure, called with Spring `SimpleJdbcCall` |
| Tests | JUnit 5 + AssertJ, `@WebMvcTest` + Mockito, Testcontainers (real Oracle) |
| Build | Maven wrapper (`./mvnw`, no Maven install needed) |

## How matching works

- **Price-time priority.** A BUY trades with the cheapest SELL orders first; a SELL trades with
  the highest BUY orders first. At the same price, the earlier order goes first.
- **Trade price = resting order's price.** The order already in the book sets the price.
- **Partial fills.** Whatever is not filled stays in the book as `PARTIALLY_FILLED` / `OPEN`.
- **One transaction per order.** The new order, every trade and every resting-order update are
  saved together or not at all (`@Transactional`).
- **Row locks.** The matching query uses `SELECT ... FOR UPDATE`, so two requests at the same time
  cannot fill the same resting order twice.
- **Money as `long` minor units.** `10050` means 100.50. Never `double`.
- **UTC everywhere.** Timestamps are stored in UTC; "a day" in reports means a UTC day.

The algorithm lives in `matching/MatchingEngine.java` and has no Spring or database code, so it
is unit tested on its own.

## Run it locally

```bash
cd api
docker compose up -d                 # start Oracle; first start takes 1-2 minutes
docker compose ps                    # wait until STATUS shows "healthy"
./mvnw spring-boot:run               # Flyway creates the tables and procedure on startup
```

Then, in another terminal:

```bash
# Place a sell, then a buy that crosses it
curl -s -X POST localhost:8080/api/orders -H 'Content-Type: application/json' \
     -d '{"side":"SELL","price":10000,"quantity":10}'
curl -s -X POST localhost:8080/api/orders -H 'Content-Type: application/json' \
     -d '{"side":"BUY","price":10100,"quantity":4}'

curl -s localhost:8080/api/book                      # order book (price levels)
curl -s localhost:8080/api/trades                    # today's trades
curl -s localhost:8080/api/reports/daily-totals      # PL/SQL daily totals
curl -s localhost:8080/actuator/health               # health check
```

## Endpoints

| Method | Path | What it does |
|--------|------|--------------|
| POST | `/api/orders` | Place a limit order `{"side","price","quantity"}`. Returns 201, the order and any trades |
| GET | `/api/orders?status=OPEN` | List orders, optionally by status |
| GET | `/api/orders/{id}` | One order and its trades (404 if missing) |
| DELETE | `/api/orders/{id}` | Cancel an active order (409 if already filled or cancelled) |
| GET | `/api/book?depth=10` | Bids and asks grouped by price, best first |
| GET | `/api/trades?date=2026-12-19` | Trades on a UTC day (default today) |
| GET | `/api/reports/daily-totals?date=2026-12-19` | Count, quantity, notional, low, high, from PL/SQL |
| GET | `/actuator/health` | Health check (includes the database) |

Errors use RFC 9457 problem-details JSON, e.g. `{"status":404,"detail":"Order 42 not found"}`.

## The PL/SQL procedure

`V2__calc_daily_trade_totals.sql` defines:

```sql
calc_daily_trade_totals(p_trade_date IN DATE,
                        p_trade_count OUT NUMBER, p_total_quantity OUT NUMBER,
                        p_total_notional OUT NUMBER, p_low_price OUT NUMBER, p_high_price OUT NUMBER)
```

It filters with a half-open range (`executed_at >= day AND executed_at < day + 1`) instead of
`TRUNC(executed_at) = day`, so Oracle can use the index on `executed_at`. It raises
`ORA-20001` if the date is null. Try it directly:

```bash
docker compose exec oracle sqlplus miniexchange/miniexchange@FREEPDB1
```

```sql
VARIABLE n NUMBER; VARIABLE q NUMBER; VARIABLE v NUMBER; VARIABLE lo NUMBER; VARIABLE hi NUMBER;
EXEC calc_daily_trade_totals(TRUNC(SYSDATE), :n, :q, :v, :lo, :hi);
PRINT n q v lo hi
```

## Tests

```bash
./mvnw test                                        # everything
./mvnw test -Dtest=MatchingEngineTest              # matching rules only, no Docker needed
./mvnw test -Dtest=OrderControllerTest             # web layer with a mocked service
./mvnw test -Dtest=ExchangeApiIntegrationTest      # real Oracle in Docker via Testcontainers
```

The integration test is skipped when Docker is not running. The first run downloads the Oracle
image (about 1.5 GB), so it is slow once.

## Code map

```
src/main/java/com/miniexchange/api/
  domain/       Order, Trade, Side, OrderStatus (immutable records and enums)
  matching/     MatchingEngine (pure price-time priority), Fill, MatchResult
  repository/   OrderRepository, TradeRepository (SQL via JdbcClient), ReportRepository (PL/SQL call)
  service/      ExchangeService (transactions, ties matching to the database)
  web/          OrderController, MarketController, request DTO, error handler
src/main/resources/db/migration/
  V1__create_orders_and_trades.sql   tables, constraints, indexes
  V2__calc_daily_trade_totals.sql    the PL/SQL procedure
```

## Ideas to extend it yourself

- A second procedure that `MERGE`s each day's totals into a `daily_trade_summary` table.
- A wash-trade check (same owner on both sides): add an `account_id` column first.
- Market orders (no limit price) and an order-expiry job with `@Scheduled`.
