import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

public class OrderTest {
   @Test
void negativePriceThrows() {
    assertThrows(IllegalArgumentException.class, () -> {
        new Order(1, Side.buy, -5, 10, 0);
    });
}
@Test
void zeroOrNegativeQuantityThrows() {
    assertThrows(IllegalArgumentException.class, () -> {
        new Order(1, Side.buy, 5, 0, 0);
    });
    assertThrows(IllegalArgumentException.class, () -> {
        new Order(1, Side.buy, 5, -10, 0);
    });

}
@Test
void validOrderStoresValues() {
    Order order = new Order(1, Side.buy, 5, 10, 0);
    assertEquals(1, order.getId());
    assertEquals(Side.buy, order.getSide());
    assertEquals(5, order.getPrice());
    assertEquals(10, order.getQuantity());
    assertEquals(0, order.getTimestamp());
}
}
