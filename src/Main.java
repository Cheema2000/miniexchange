public class Main {
    public static void main(String[] args) {
        OrderBook orderBook = new OrderBook();
        orderBook.addOrder(new Order(1, Side.sell, 101, 5, 1));
        orderBook.addOrder(new Order(2, Side.sell, 100, 5, 2));
        orderBook.addOrder(new Order(3, Side.buy, 101, 8, 3));

        System.out.println("Trades: " + orderBook.match());
        System.out.println("Bids left: " + orderBook.getBuyOrders());
        System.out.println("Asks left: " + orderBook.getSellOrders());
    }
}
