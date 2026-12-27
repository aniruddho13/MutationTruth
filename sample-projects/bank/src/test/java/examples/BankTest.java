package examples;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

public class BankTest {
    final Bank x = new Bank();

    @Test void initial() {
        assertEquals(100, x.balance());
    }

    @Test void deposit() {
        x.deposit(50); assertEquals(150, x.balance());
    }

    @Test void limit() {
        x.deposit(500); assertEquals(600, x.balance());
    }

    @Test void overLimit() {
        assertThrows(IllegalArgumentException.class, () -> x.deposit(501));
    }

    @Test void negative() {
        assertThrows(IllegalArgumentException.class, () -> x.deposit(-3));
    }

    @Test void zero() {
        assertThrows(IllegalArgumentException.class, () -> x.withdraw(0));
    }

    @Test void withdraw() {
        assertTrue(x.withdraw(50)); assertEquals(50, x.balance());
    }

    @Test void all() {
        assertTrue(x.withdraw(100)); assertEquals(0, x.balance());
    }

    @Test void insufficient() {
        assertFalse(x.withdraw(101)); assertEquals(100, x.balance());
    }

    @Test void withdrawLimit() {
        assertThrows(IllegalArgumentException.class, () -> x.withdraw(600));
    }

}
