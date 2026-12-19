import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
public class OrderBook {
   private final List<Order> buyOrders;
    private final List<Order> sellOrders;

    public OrderBook() {
        this.buyOrders = new ArrayList<>();
        this.sellOrders = new ArrayList<>();
    }
    public void addOrder(Order order) {
        if (order.getSide() == Side.buy) {
            buyOrders.add(order);
        } else {
            sellOrders.add(order);
        }
        
    }
     public List<Order> getBuyOrders() {
      return Collections.unmodifiableList(buyOrders);
        
    }
    public List<Order> getSellOrders() {
       return Collections.unmodifiableList(sellOrders);
    }
    public Order getBestBuyOrder() {
        if (buyOrders.isEmpty()) {
            return null;
        }
        return buyOrders.stream()
                .max((o1, o2) -> {
                    if (o1.getPrice() == o2.getPrice()) {
                        return Long.compare(o2.getTimestamp(), o1.getTimestamp());
                    } else {
                        return Long.compare(o1.getPrice(), o2.getPrice());
                    }
                })
                .orElse(null);
    }
    public Order getBestSellOrder() {
        if (sellOrders.isEmpty()) {
            return null;
        }
        return sellOrders.stream()
                .min((o1, o2) -> {
                    if (o1.getPrice() == o2.getPrice()) {
                        return Long.compare(o1.getTimestamp(), o2.getTimestamp());
                    } else {
                        return Long.compare(o1.getPrice(), o2.getPrice());
                    }
                })
            
                .orElse(null);}

    /**
     * Matches crossing orders using price-time priority.
     * While the best bid price is >= the best ask price, the two orders trade.
     * The trade price is the price of the order that was in the book first
     * (the "resting" order). A partly filled order stays in the book with its
     * remaining quantity; a fully filled order is removed.
     */
    public List<Trade> match() {
        List<Trade> trades = new ArrayList<>();
        Order bid = getBestBuyOrder();
        Order ask = getBestSellOrder();
        while (bid != null && ask != null && bid.getPrice() >= ask.getPrice()) {
            long quantity = Math.min(bid.getQuantity(), ask.getQuantity());
            long price = bid.getTimestamp() <= ask.getTimestamp() ? bid.getPrice() : ask.getPrice();
            trades.add(new Trade(bid.getId(), ask.getId(), price, quantity));

            buyOrders.remove(bid);
            sellOrders.remove(ask);
            if (bid.getQuantity() > quantity) {
                buyOrders.add(bid.withQuantity(bid.getQuantity() - quantity));
            }
            if (ask.getQuantity() > quantity) {
                sellOrders.add(ask.withQuantity(ask.getQuantity() - quantity));
            }
            bid = getBestBuyOrder();
            ask = getBestSellOrder();
        }
        return trades;
    }
}
