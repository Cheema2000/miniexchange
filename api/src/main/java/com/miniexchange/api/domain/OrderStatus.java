package com.miniexchange.api.domain;

public enum OrderStatus {
    /** In the book, nothing filled yet. */
    OPEN,
    /** In the book, some quantity already traded. */
    PARTIALLY_FILLED,
    /** Fully traded; no longer in the book. */
    FILLED,
    /** Removed by the client before it was fully traded. */
    CANCELLED;

    /** True while the order can still trade. */
    public boolean isActive() {
        return this == OPEN || this == PARTIALLY_FILLED;
    }

    public static OrderStatus fromQuantities(long quantity, long remainingQuantity) {
        if (remainingQuantity == 0) {
            return FILLED;
        }
        return remainingQuantity < quantity ? PARTIALLY_FILLED : OPEN;
    }
}
