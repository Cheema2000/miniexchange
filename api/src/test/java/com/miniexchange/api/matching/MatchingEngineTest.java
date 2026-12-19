package com.miniexchange.api.matching;

import com.miniexchange.api.domain.Order;
import com.miniexchange.api.domain.OrderStatus;
import com.miniexchange.api.domain.Side;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MatchingEngineTest {

    private final MatchingEngine engine = new MatchingEngine();

    private static Order resting(long id, Side side, long price, long remaining, long secondsAfterStart) {
        return new Order(id, side, price, remaining, remaining, OrderStatus.OPEN,
                Instant.parse("2026-12-19T10:00:00Z").plusSeconds(secondsAfterStart));
    }

    @Test
    void noFillWhenPricesDoNotCross() {
        MatchResult result = engine.match(Side.BUY, 99, 10, List.of(resting(1, Side.SELL, 100, 10, 0)));

        assertThat(result.fills()).isEmpty();
        assertThat(result.remainingQuantity()).isEqualTo(10);
    }

    @Test
    void equalQuantitiesFillCompletely() {
        MatchResult result = engine.match(Side.BUY, 100, 10, List.of(resting(1, Side.SELL, 100, 10, 0)));

        assertThat(result.fills()).singleElement().satisfies(fill -> {
            assertThat(fill.quantity()).isEqualTo(10);
            assertThat(fill.restingRemainingAfter()).isZero();
        });
        assertThat(result.remainingQuantity()).isZero();
    }

    @Test
    void incomingOrderPartlyFilledKeepsRemainder() {
        MatchResult result = engine.match(Side.BUY, 100, 10, List.of(resting(1, Side.SELL, 100, 4, 0)));

        assertThat(result.fills()).singleElement().extracting(Fill::quantity).isEqualTo(4L);
        assertThat(result.remainingQuantity()).isEqualTo(6);
    }

    @Test
    void restingOrderPartlyFilled() {
        MatchResult result = engine.match(Side.SELL, 100, 3, List.of(resting(1, Side.BUY, 100, 10, 0)));

        assertThat(result.fills()).singleElement().extracting(Fill::restingRemainingAfter).isEqualTo(7L);
        assertThat(result.remainingQuantity()).isZero();
    }

    @Test
    void tradesAtTheRestingOrdersPrice() {
        MatchResult buy = engine.match(Side.BUY, 105, 5, List.of(resting(1, Side.SELL, 100, 5, 0)));
        MatchResult sell = engine.match(Side.SELL, 95, 5, List.of(resting(2, Side.BUY, 100, 5, 0)));

        assertThat(buy.fills().getFirst().price()).isEqualTo(100);
        assertThat(sell.fills().getFirst().price()).isEqualTo(100);
    }

    @Test
    void buyTakesCheapestAskFirst() {
        List<Order> asks = List.of(
                resting(1, Side.SELL, 102, 5, 0),
                resting(2, Side.SELL, 101, 5, 1));

        MatchResult result = engine.match(Side.BUY, 110, 5, asks);

        assertThat(result.fills()).singleElement().extracting(f -> f.resting().id()).isEqualTo(2L);
    }

    @Test
    void sellTakesHighestBidFirst() {
        List<Order> bids = List.of(
                resting(1, Side.BUY, 99, 5, 0),
                resting(2, Side.BUY, 101, 5, 1));

        MatchResult result = engine.match(Side.SELL, 90, 5, bids);

        assertThat(result.fills()).singleElement().extracting(f -> f.resting().id()).isEqualTo(2L);
    }

    @Test
    void earlierOrderWinsAtSamePrice() {
        // Listed later-first on purpose, so the test cannot pass just because of list order.
        List<Order> asks = List.of(
                resting(2, Side.SELL, 100, 5, 20),
                resting(1, Side.SELL, 100, 5, 10));

        MatchResult result = engine.match(Side.BUY, 100, 5, asks);

        assertThat(result.fills()).singleElement().extracting(f -> f.resting().id()).isEqualTo(1L);
    }

    @Test
    void sweepsSeveralLevelsAndStopsAtLimit() {
        List<Order> asks = List.of(
                resting(1, Side.SELL, 100, 3, 0),
                resting(2, Side.SELL, 101, 3, 1),
                resting(3, Side.SELL, 105, 3, 2));

        MatchResult result = engine.match(Side.BUY, 101, 10, asks);

        assertThat(result.fills()).extracting(Fill::price).containsExactly(100L, 101L);
        assertThat(result.remainingQuantity()).isEqualTo(4);
    }

    @Test
    void skipsInactiveOrders() {
        Order cancelled = new Order(1, Side.SELL, 100, 5, 5, OrderStatus.CANCELLED, Instant.EPOCH);

        MatchResult result = engine.match(Side.BUY, 100, 5, List.of(cancelled));

        assertThat(result.fills()).isEmpty();
    }

    @Test
    void rejectsRestingOrderOnSameSide() {
        assertThatThrownBy(() -> engine.match(Side.BUY, 100, 5, List.of(resting(1, Side.BUY, 100, 5, 0))))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsNonPositiveQuantity() {
        assertThatThrownBy(() -> engine.match(Side.BUY, 100, 0, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void statusFollowsQuantities() {
        assertThat(OrderStatus.fromQuantities(10, 10)).isEqualTo(OrderStatus.OPEN);
        assertThat(OrderStatus.fromQuantities(10, 4)).isEqualTo(OrderStatus.PARTIALLY_FILLED);
        assertThat(OrderStatus.fromQuantities(10, 0)).isEqualTo(OrderStatus.FILLED);
    }
}
