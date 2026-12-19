package com.miniexchange.api.repository;

import com.miniexchange.api.domain.Order;
import com.miniexchange.api.domain.OrderStatus;
import com.miniexchange.api.domain.Side;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
public class OrderRepository {

    private static final String COLUMNS =
            "id, side, price, quantity, remaining_quantity, status, created_at";

    private static final RowMapper<Order> ORDER_MAPPER = (rs, rowNum) -> new Order(
            rs.getLong("id"),
            Side.valueOf(rs.getString("side")),
            rs.getLong("price"),
            rs.getLong("quantity"),
            rs.getLong("remaining_quantity"),
            OrderStatus.valueOf(rs.getString("status")),
            Times.readUtc(rs, "created_at"));

    private final JdbcClient jdbc;

    public OrderRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Inserts a new order and returns its database-generated id. */
    public long insert(Side side, long price, long quantity, long remainingQuantity,
                       OrderStatus status, Instant createdAt) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.sql("""
                        INSERT INTO orders (side, price, quantity, remaining_quantity, status, created_at)
                        VALUES (:side, :price, :quantity, :remaining, :status, :createdAt)""")
                .param("side", side.name())
                .param("price", price)
                .param("quantity", quantity)
                .param("remaining", remainingQuantity)
                .param("status", status.name())
                .param("createdAt", Times.toUtc(createdAt))
                .update(keys, "ID");
        return Objects.requireNonNull(keys.getKey(), "no id generated").longValue();
    }

    public Optional<Order> findById(long id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM orders WHERE id = :id")
                .param("id", id)
                .query(ORDER_MAPPER)
                .optional();
    }

    /** Same as findById, but also locks the row until the transaction ends. */
    public Optional<Order> findByIdForUpdate(long id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM orders WHERE id = :id FOR UPDATE")
                .param("id", id)
                .query(ORDER_MAPPER)
                .optional();
    }

    public List<Order> findByStatus(OrderStatus status) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM orders WHERE status = :status ORDER BY id")
                .param("status", status.name())
                .query(ORDER_MAPPER)
                .list();
    }

    public List<Order> findAll() {
        return jdbc.sql("SELECT " + COLUMNS + " FROM orders ORDER BY id")
                .query(ORDER_MAPPER)
                .list();
    }

    /**
     * Active orders on the other side of the book that could trade with an incoming order at
     * {@code limitPrice}, best first. FOR UPDATE locks them, so two requests running at the same
     * time cannot both fill the same resting order.
     */
    public List<Order> findMatchableForUpdate(Side incomingSide, long limitPrice) {
        String sql = incomingSide == Side.BUY
                ? "SELECT " + COLUMNS + " FROM orders"
                  + " WHERE side = 'SELL' AND status IN ('OPEN', 'PARTIALLY_FILLED') AND price <= :limit"
                  + " ORDER BY price ASC, created_at ASC, id ASC FOR UPDATE"
                : "SELECT " + COLUMNS + " FROM orders"
                  + " WHERE side = 'BUY' AND status IN ('OPEN', 'PARTIALLY_FILLED') AND price >= :limit"
                  + " ORDER BY price DESC, created_at ASC, id ASC FOR UPDATE";
        return jdbc.sql(sql)
                .param("limit", limitPrice)
                .query(ORDER_MAPPER)
                .list();
    }

    public void updateFill(long id, long remainingQuantity, OrderStatus status) {
        jdbc.sql("UPDATE orders SET remaining_quantity = :remaining, status = :status WHERE id = :id")
                .param("remaining", remainingQuantity)
                .param("status", status.name())
                .param("id", id)
                .update();
    }

    public void updateStatus(long id, OrderStatus status) {
        jdbc.sql("UPDATE orders SET status = :status WHERE id = :id")
                .param("status", status.name())
                .param("id", id)
                .update();
    }

    /** Aggregated price levels for one side of the book: price, total quantity, number of orders. */
    public List<PriceLevel> findPriceLevels(Side side, int depth) {
        String order = side == Side.BUY ? "DESC" : "ASC";
        return jdbc.sql("""
                        SELECT price, SUM(remaining_quantity) AS quantity, COUNT(*) AS order_count
                          FROM orders
                         WHERE side = :side AND status IN ('OPEN', 'PARTIALLY_FILLED')
                         GROUP BY price
                         ORDER BY price %s
                         FETCH FIRST :depth ROWS ONLY""".formatted(order))
                .param("side", side.name())
                .param("depth", depth)
                .query((rs, rowNum) -> new PriceLevel(
                        rs.getLong("price"), rs.getLong("quantity"), rs.getInt("order_count")))
                .list();
    }

    public record PriceLevel(long price, long quantity, int orderCount) {
    }
}
