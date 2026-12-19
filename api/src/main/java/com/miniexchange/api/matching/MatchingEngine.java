package com.miniexchange.api.matching;

import com.miniexchange.api.domain.Order;
import com.miniexchange.api.domain.Side;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Price-time priority matching, with no database or Spring code so it is easy to unit test.
 *
 * <p>An incoming BUY trades with resting SELL orders priced at or below its limit, cheapest first.
 * An incoming SELL trades with resting BUY orders priced at or above its limit, highest first.
 * At the same price the earlier order wins. Every trade happens at the resting order's price.
 */
public class MatchingEngine {

    /** Best ask first: lowest price, then earliest time, then lowest id. */
    static final Comparator<Order> ASK_PRIORITY = Comparator
            .comparingLong(Order::price)
            .thenComparing(Order::createdAt)
            .thenComparingLong(Order::id);

    /** Best bid first: highest price, then earliest time, then lowest id. */
    static final Comparator<Order> BID_PRIORITY = Comparator
            .comparingLong(Order::price).reversed()
            .thenComparing(Order::createdAt)
            .thenComparingLong(Order::id);

    public MatchResult match(Side side, long limitPrice, long quantity, List<Order> restingOrders) {
        if (limitPrice <= 0 || quantity <= 0) {
            throw new IllegalArgumentException("limitPrice and quantity must be positive");
        }

        List<Order> candidates = new ArrayList<>(restingOrders);
        candidates.sort(side == Side.BUY ? ASK_PRIORITY : BID_PRIORITY);

        List<Fill> fills = new ArrayList<>();
        long remaining = quantity;
        for (Order resting : candidates) {
            if (remaining == 0) {
                break;
            }
            if (resting.side() == side) {
                throw new IllegalArgumentException("resting order " + resting.id() + " is on the same side");
            }
            if (!resting.status().isActive() || resting.remainingQuantity() == 0) {
                continue;
            }
            if (!crosses(side, limitPrice, resting.price())) {
                break; // sorted best-first, so no later order can cross either
            }
            long traded = Math.min(remaining, resting.remainingQuantity());
            fills.add(new Fill(resting, resting.price(), traded));
            remaining -= traded;
        }
        return new MatchResult(fills, remaining);
    }

    private static boolean crosses(Side incomingSide, long limitPrice, long restingPrice) {
        return incomingSide == Side.BUY ? restingPrice <= limitPrice : restingPrice >= limitPrice;
    }
}
