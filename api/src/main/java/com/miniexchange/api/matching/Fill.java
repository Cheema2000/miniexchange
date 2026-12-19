package com.miniexchange.api.matching;

import com.miniexchange.api.domain.Order;

/**
 * One match between the incoming order and a resting order.
 *
 * @param resting  the resting order before this fill
 * @param price    execution price (always the resting order's price)
 * @param quantity how much traded
 */
public record Fill(Order resting, long price, long quantity) {

    public long restingRemainingAfter() {
        return resting.remainingQuantity() - quantity;
    }
}
