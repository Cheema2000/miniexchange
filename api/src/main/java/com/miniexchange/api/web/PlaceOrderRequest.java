package com.miniexchange.api.web;

import com.miniexchange.api.domain.Side;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * JSON body for POST /api/orders, e.g. {"side":"BUY","price":10050,"quantity":10}.
 * price is in minor units: 10050 means 100.50.
 * Boxed Long (not long) so a missing field is rejected instead of silently becoming 0.
 */
public record PlaceOrderRequest(
        @NotNull Side side,
        @NotNull @Positive Long price,
        @NotNull @Positive Long quantity) {
}
