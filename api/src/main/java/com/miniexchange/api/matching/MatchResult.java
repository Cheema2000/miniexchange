package com.miniexchange.api.matching;

import java.util.List;

/**
 * What happened when an incoming order was matched.
 *
 * @param fills             the trades, in the order they happened
 * @param remainingQuantity what is left of the incoming order (rests in the book if > 0)
 */
public record MatchResult(List<Fill> fills, long remainingQuantity) {

    public MatchResult {
        fills = List.copyOf(fills);
    }
}
