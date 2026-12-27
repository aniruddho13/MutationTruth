package examples;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

public class CheckoutTest {
    final Checkout x = new Checkout();

    @Test void one() {
        assertEquals(20, x.price(1));
    }

    @Test void negative() {
        assertThrows(IllegalArgumentException.class, () -> x.price(-1));
    }

    @Test void free() {
        assertEquals(0, x.delivery(100));
    }

    @Test void paid() {
        assertEquals(5, x.delivery(99));
    }

    @Test void eligible() {
        assertTrue(x.eligible(60,"SAVE"));
    }

    @Test void tooLow() {
        assertFalse(x.eligible(59,"SAVE"));
    }

    @Test void invalid() {
        assertFalse(x.eligible(70,"bad"));
    }

    @Test void missing() {
        assertFalse(x.eligible(80,null));
    }

    @Test void discount() {
        assertEquals(55, x.total(3,"SAVE"));
    }

    @Test void full() {
        assertEquals(100, x.total(5,""));
    }

}
