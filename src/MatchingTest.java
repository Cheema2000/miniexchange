import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;

public class MatchingTest {

    @Test
    void noTradeWhenBidBelowAsk() {
        OrderBook book = new OrderBook();
        book.addOrder(new Order(1, Side.buy, 99, 10, 1));
        book.addOrder(new Order(2, Side.sell, 100, 10, 2));

        assertTrue(book.match().isEmpty());
        assertEquals(1, book.getBuyOrders().size());
        assertEquals(1, book.getSellOrders().size());
    }

    @Test
    void equalQuantitiesFillBothOrders() {
        OrderBook book = new OrderBook();
        book.addOrder(new Order(1, Side.buy, 100, 10, 1));
        book.addOrder(new Order(2, Side.sell, 100, 10, 2));

        List<Trade> trades = book.match();

        assertEquals(1, trades.size());
        assertEquals(10, trades.get(0).getQuantity());
        assertTrue(book.getBuyOrders().isEmpty());
        assertTrue(book.getSellOrders().isEmpty());
    }

    @Test
    void partialFillLeavesRemainderInBook() {
        OrderBook book = new OrderBook();
        book.addOrder(new Order(1, Side.buy, 100, 10, 1));
        book.addOrder(new Order(2, Side.sell, 100, 4, 2));

        book.match();

        assertEquals(1, book.getBuyOrders().size());
        assertEquals(6, book.getBuyOrders().get(0).getQuantity());
        assertTrue(book.getSellOrders().isEmpty());
    }

    @Test
    void tradePriceIsTheRestingOrdersPrice() {
        OrderBook book = new OrderBook();
        book.addOrder(new Order(1, Side.sell, 100, 5, 1)); // resting, arrived first
        book.addOrder(new Order(2, Side.buy, 105, 5, 2));  // aggressive, arrived later

        assertEquals(100, book.match().get(0).getPrice());
    }

    @Test
    void bestPriceMatchesFirst() {
        OrderBook book = new OrderBook();
        book.addOrder(new Order(1, Side.sell, 102, 5, 1));
        book.addOrder(new Order(2, Side.sell, 101, 5, 2));
        book.addOrder(new Order(3, Side.buy, 110, 5, 3));

        Trade trade = book.match().get(0);

        assertEquals(2, trade.getSellOrderId());
        assertEquals(101, trade.getPrice());
    }

    @Test
    void earlierOrderMatchesFirstAtSamePrice() {
        OrderBook book = new OrderBook();
        book.addOrder(new Order(2, Side.sell, 100, 5, 20)); // later
        book.addOrder(new Order(1, Side.sell, 100, 5, 10)); // earlier
        book.addOrder(new Order(3, Side.buy, 100, 5, 30));

        assertEquals(1, book.match().get(0).getSellOrderId());
    }

    @Test
    void largeOrderSweepsSeveralLevels() {
        OrderBook book = new OrderBook();
        book.addOrder(new Order(1, Side.sell, 100, 3, 1));
        book.addOrder(new Order(2, Side.sell, 101, 3, 2));
        book.addOrder(new Order(3, Side.sell, 105, 3, 3));
        book.addOrder(new Order(4, Side.buy, 101, 10, 4));

        List<Trade> trades = book.match();

        assertEquals(2, trades.size());
        assertEquals(100, trades.get(0).getPrice());
        assertEquals(101, trades.get(1).getPrice());
        assertEquals(4, book.getBuyOrders().get(0).getQuantity()); // 10 - 3 - 3
        assertEquals(1, book.getSellOrders().size());              // only the 105 left
    }

    @Test
    void tradeRejectsZeroQuantity() {
        assertThrows(IllegalArgumentException.class, () -> new Trade(1, 2, 100, 0));
    }
}
