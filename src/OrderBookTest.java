import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;
public class OrderBookTest {
    @Test
    public void testAddOrder() {
        OrderBook orderBook = new OrderBook();
        Order order1 = new Order(1, Side.buy, 100, 10, 1);
        Order order2 = new Order(2, Side.buy, 200, 5, 2);
        Order order3 = new Order(3, Side.sell, 150, 8, 3);
        orderBook.addOrder(order1);
        orderBook.addOrder(order2);
        orderBook.addOrder(order3);
        assertEquals(2, orderBook.getBuyOrders().size());
        assertEquals(1, orderBook.getSellOrders().size());
        assertEquals(order1, orderBook.getBuyOrders().get(0));
        assertEquals(order3, orderBook.getSellOrders().get(0));

     }
     @Test
    public void testGetBuyOrdersReturnsUnmodifiableList() {
        OrderBook orderBook = new OrderBook();
        Order order1 = new Order(1, Side.buy, 100, 10, 1);
        orderBook.addOrder(order1);
        List<Order> buyOrders = orderBook.getBuyOrders();
        assertThrows(UnsupportedOperationException.class, () -> {
            buyOrders.add(new Order(2, Side.buy, 200, 5, 2));
        });}
    @Test
    public void testSellOrdersSamePriceDifferentTimestamp() {
        OrderBook orderBook = new OrderBook();
        Order order1 = new Order(1, Side.sell, 100, 10, 1);
        Order order2 = new Order(2, Side.sell, 100, 5, 2);
        orderBook.addOrder(order2);
        orderBook.addOrder(order1);
        assertEquals(order1, orderBook.getBestSellOrder());
    }
    @Test
    public void testBuyOrdersSamePriceDifferentTimestamp() {
        OrderBook orderBook = new OrderBook();
        Order order1 = new Order(1, Side.buy, 100, 10, 1);
        Order order2 = new Order(2, Side.buy, 100, 5, 2);
        orderBook.addOrder(order2);
        orderBook.addOrder(order1);
        assertEquals(order1, orderBook.getBestBuyOrder()); }     

}
