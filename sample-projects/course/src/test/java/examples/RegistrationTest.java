package examples;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

public class RegistrationTest {
    final Registration x = new Registration();

    @Test void valid() {
        assertTrue(x.eligible(3,true,2));
    }

    @Test void zero() {
        assertFalse(x.eligible(0,true,2));
    }

    @Test void negative() {
        assertFalse(x.eligible(-1,true,2));
    }

    @Test void limit() {
        assertTrue(x.eligible(18,true,2));
    }

    @Test void over() {
        assertFalse(x.eligible(19,true,2));
    }

    @Test void full() {
        assertFalse(x.eligible(3,true,0));
    }

    @Test void missing() {
        assertFalse(x.eligible(3,false,1));
    }

    @Test void register() {
        assertTrue(x.register("A",3,true,1));
    }

    @Test void duplicate() {
        x.register("A",3,true,1); assertFalse(x.register("A",3,true,1));
    }

    @Test void combined() {
        x.register("A",16,true,1); assertFalse(x.register("B",3,true,1));
    }

}
