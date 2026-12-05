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



}
