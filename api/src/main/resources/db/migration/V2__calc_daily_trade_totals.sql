-- PL/SQL stored procedure: totals for all trades executed on one UTC calendar day.
--
-- Called from Java by ReportRepository (Spring SimpleJdbcCall). Try it in SQL*Plus / SQLcl:
--   VARIABLE n NUMBER; VARIABLE q NUMBER; VARIABLE v NUMBER; VARIABLE lo NUMBER; VARIABLE hi NUMBER;
--   EXEC calc_daily_trade_totals(DATE '2026-12-19', :n, :q, :v, :lo, :hi);
--   PRINT n q v lo hi

CREATE OR REPLACE PROCEDURE calc_daily_trade_totals (
    p_trade_date     IN  DATE,
    p_trade_count    OUT NUMBER,
    p_total_quantity OUT NUMBER,
    p_total_notional OUT NUMBER,
    p_low_price      OUT NUMBER,
    p_high_price     OUT NUMBER
) AS
    v_day_start TIMESTAMP;
BEGIN
    IF p_trade_date IS NULL THEN
        RAISE_APPLICATION_ERROR(-20001, 'p_trade_date must not be null');
    END IF;

    v_day_start := CAST(TRUNC(p_trade_date) AS TIMESTAMP);

    -- A half-open range [day start, next day start) instead of TRUNC(executed_at) = ...
    -- so Oracle can use the index on executed_at.
    SELECT COUNT(*),
           NVL(SUM(quantity), 0),
           NVL(SUM(price * quantity), 0),   -- notional = price x quantity, in minor units
           MIN(price),                      -- NULL when there were no trades
           MAX(price)
      INTO p_trade_count,
           p_total_quantity,
           p_total_notional,
           p_low_price,
           p_high_price
      FROM trades
     WHERE executed_at >= v_day_start
       AND executed_at <  v_day_start + INTERVAL '1' DAY;
END calc_daily_trade_totals;
/
