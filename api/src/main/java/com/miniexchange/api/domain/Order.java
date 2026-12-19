package com.miniexchange.api.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * An order as stored in the database. Prices and quantities are long values in
 * minor units (for example cents), never double.
 */
public record Order(
        long id,
        Side side,
        long price,
        long quantity,
        long remainingQuantity,
        OrderStatus status,
        Instant createdAt) {

    public Order {
        Objects.requireNonNull(side, "side");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
        if (price <= 0) {
            throw new IllegalArgumentException("price must be positive");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        if (remainingQuantity < 0 || remainingQuantity > quantity) {
            throw new IllegalArgumentException("remainingQuantity must be between 0 and quantity");
        }
    }

    public long filledQuantity() {
        return quantity - remainingQuantity;
    }
}
