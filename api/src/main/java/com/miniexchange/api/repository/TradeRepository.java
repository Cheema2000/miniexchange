package com.miniexchange.api.repository;

import com.miniexchange.api.domain.Trade;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;

@Repository
public class TradeRepository {

    private static final RowMapper<Trade> TRADE_MAPPER = (rs, rowNum) -> new Trade(
            rs.getLong("id"),
            rs.getLong("buy_order_id"),
            rs.getLong("sell_order_id"),
            rs.getLong("price"),
            rs.getLong("quantity"),
            Times.readUtc(rs, "executed_at"));

    private final JdbcClient jdbc;

    public TradeRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Trade insert(long buyOrderId, long sellOrderId, long price, long quantity, Instant executedAt) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.sql("""
                        INSERT INTO trades (buy_order_id, sell_order_id, price, quantity, executed_at)
                        VALUES (:buy, :sell, :price, :quantity, :executedAt)""")
                .param("buy", buyOrderId)
                .param("sell", sellOrderId)
                .param("price", price)
                .param("quantity", quantity)
                .param("executedAt", Times.toUtc(executedAt))
                .update(keys, "ID");
        long id = Objects.requireNonNull(keys.getKey(), "no id generated").longValue();
        return new Trade(id, buyOrderId, sellOrderId, price, quantity, executedAt);
    }

    /** All trades on one UTC day, oldest first. */
    public List<Trade> findByDate(LocalDate date) {
        Instant start = date.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant end = date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        return jdbc.sql("""
                        SELECT id, buy_order_id, sell_order_id, price, quantity, executed_at
                          FROM trades
                         WHERE executed_at >= :start AND executed_at < :end
                         ORDER BY executed_at, id""")
                .param("start", Times.toUtc(start))
                .param("end", Times.toUtc(end))
                .query(TRADE_MAPPER)
                .list();
    }

    public List<Trade> findByOrderId(long orderId) {
        return jdbc.sql("""
                        SELECT id, buy_order_id, sell_order_id, price, quantity, executed_at
                          FROM trades
                         WHERE buy_order_id = :id OR sell_order_id = :id
                         ORDER BY executed_at, id""")
                .param("id", orderId)
                .query(TRADE_MAPPER)
                .list();
    }
}
