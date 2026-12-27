package examples;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

public class InventoryTest {
    final Inventory x = new Inventory();

    @Test void stock() {
        assertEquals(20, x.stock());
    }

    @Test void unit() {
        assertEquals(5, x.price(1));
    }

    @Test void empty() {
        assertThrows(IllegalArgumentException.class, () -> x.sell(0));
    }

    @Test void negative() {
        assertThrows(IllegalArgumentException.class, () -> x.sell(-1));
    }

    @Test void discount() {
        assertEquals(3, x.discount(10));
    }

    @Test void below() {
        assertEquals(0, x.discount(9));
    }

    @Test void all() {
        assertEquals(97, x.sell(20)); assertEquals(0, x.stock());
    }

    @Test void oversell() {
        assertThrows(IllegalStateException.class, () -> x.sell(21));
    }

    @Test void decrement() {
        x.sell(2); assertEquals(18, x.stock());
    }

    @Test void repeat() {
        x.sell(18); assertThrows(IllegalStateException.class, () -> x.sell(3));
    }

}
