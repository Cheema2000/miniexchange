public class Order {
    private final long id;
    private final Side side;
    private final long price;
    private final long quantity;
    private final long timestamp;
     public Order(long id, Side side, long price, long quantity, long timestamp) {
        this.id = id;
        this.side = side;
        if (price <= 0){
            throw new IllegalArgumentException("value should be positive");
        }
           this.price = price;
        
         if (quantity <= 0){
            throw new IllegalArgumentException("value should be positive");
        }
           this.quantity = quantity;
        
        this.timestamp = timestamp;
    }
    public long getId() {
    return id;
}
public Side getSide() {
    return side;
}
public long getPrice() {
    return price;
}
public long getQuantity() {
    return quantity;
}
    public long getTimestamp(){
        return timestamp;
    }
    @Override public String toString() {
    return String.format("Order{id=%d, side=%s, price=%d, quantity=%d,timestamp=%d}", id, side, price,quantity,timestamp);
}

}

