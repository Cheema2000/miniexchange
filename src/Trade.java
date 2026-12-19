/**
 * One execution between a buy order and a sell order.
 * Immutable: price and quantity are long values in minor units (e.g. cents).
 */
public class Trade {
    private final long buyOrderId;
    private final long sellOrderId;
    private final long price;
    private final long quantity;

    public Trade(long buyOrderId, long sellOrderId, long price, long quantity) {
        if (price <= 0) {
            throw new IllegalArgumentException("price must be positive");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        this.buyOrderId = buyOrderId;
        this.sellOrderId = sellOrderId;
        this.price = price;
        this.quantity = quantity;
    }

    public long getBuyOrderId() {
        return buyOrderId;
    }

    public long getSellOrderId() {
        return sellOrderId;
    }

    public long getPrice() {
        return price;
    }

    public long getQuantity() {
        return quantity;
    }

    @Override
    public String toString() {
        return String.format("Trade{buyOrderId=%d, sellOrderId=%d, price=%d, quantity=%d}",
                buyOrderId, sellOrderId, price, quantity);
    }
}
