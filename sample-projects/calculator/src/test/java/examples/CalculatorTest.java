package examples;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

public class CalculatorTest {
    final Calculator x = new Calculator();

    @Test void sum() {
        assertEquals(5, x.add(2,3));
    }

    @Test void negative() {
        assertEquals(-1, x.add(-4,3));
    }

    @Test void subtract() {
        assertEquals(7, x.subtract(12,5));
    }

    @Test void subtractNegative() {
        assertEquals(9, x.subtract(5,-4));
    }

    @Test void product() {
        assertEquals(12, x.multiply(3,4));
    }

    @Test void zero() {
        assertEquals(0, x.multiply(8,0));
    }

    @Test void divide() {
        assertEquals(4, x.divide(8,2));
    }

    @Test void negativeDivision() {
        assertEquals(-2, x.divide(-5,2));
    }

    @Test void divideZero() {
        assertThrows(ArithmeticException.class, () -> x.divide(3,0));
    }

    @Test void decrement() {
        assertEquals(9, x.countDown(10));
    }

}
