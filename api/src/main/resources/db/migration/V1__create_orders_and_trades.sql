-- Orders and trades for MiniExchange.
-- Prices and quantities are whole numbers in minor units (e.g. cents): NUMBER(19) = Java long.
-- Timestamps are stored in UTC.

CREATE TABLE orders (
    id                 NUMBER(19)   GENERATED ALWAYS AS IDENTITY,
    side               VARCHAR2(4)  NOT NULL,
    price              NUMBER(19)   NOT NULL,
    quantity           NUMBER(19)   NOT NULL,
    remaining_quantity NUMBER(19)   NOT NULL,
    status             VARCHAR2(16) NOT NULL,
    created_at         TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_orders           PRIMARY KEY (id),
    CONSTRAINT ck_orders_side      CHECK (side IN ('BUY', 'SELL')),
    CONSTRAINT ck_orders_price     CHECK (price > 0),
    CONSTRAINT ck_orders_quantity  CHECK (quantity > 0),
    CONSTRAINT ck_orders_remaining CHECK (remaining_quantity BETWEEN 0 AND quantity),
    CONSTRAINT ck_orders_status    CHECK (status IN ('OPEN', 'PARTIALLY_FILLED', 'FILLED', 'CANCELLED'))
);

-- Supports the matching query: active orders on one side, in price-time order.
CREATE INDEX ix_orders_book ON orders (side, status, price, created_at, id);

CREATE TABLE trades (
    id            NUMBER(19)   GENERATED ALWAYS AS IDENTITY,
    buy_order_id  NUMBER(19)   NOT NULL,
    sell_order_id NUMBER(19)   NOT NULL,
    price         NUMBER(19)   NOT NULL,
    quantity      NUMBER(19)   NOT NULL,
    executed_at   TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_trades          PRIMARY KEY (id),
    CONSTRAINT fk_trades_buy      FOREIGN KEY (buy_order_id)  REFERENCES orders (id),
    CONSTRAINT fk_trades_sell     FOREIGN KEY (sell_order_id) REFERENCES orders (id),
    CONSTRAINT ck_trades_price    CHECK (price > 0),
    CONSTRAINT ck_trades_quantity CHECK (quantity > 0)
);

-- Supports daily reports, which filter trades by a time range.
CREATE INDEX ix_trades_executed_at ON trades (executed_at);
