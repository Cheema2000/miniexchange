
public class Main {
    public static void main(String[] args) {
        System.out.println(new Order(0, Side.buy, 5, 1, 1));
        OrderBook orderBook = new OrderBook();
        orderBook.addOrder(new Order(0, Side.buy, 5, 1, 1));
        orderBook.addOrder(new Order(0, Side.sell, 5, 1, 1));
        System.out.println(orderBook.getBuyOrders());
        System.out.println(orderBook.getSellOrders());
    }

   
}
