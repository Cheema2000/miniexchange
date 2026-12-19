package com.miniexchange.api.domain;

import java.time.Instant;

/** One execution between a buy order and a sell order. */
public record Trade(
        long id,
        long buyOrderId,
        long sellOrderId,
        long price,
        long quantity,
        Instant executedAt) {
}
