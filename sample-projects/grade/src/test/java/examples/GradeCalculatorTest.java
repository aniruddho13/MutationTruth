package examples;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

public class GradeCalculatorTest {
    final GradeCalculator x = new GradeCalculator();

    @Test void testPassBoundary() {
        assertTrue(x.isPassed(40));
    }

    @Test void belowPass() {
        assertFalse(x.isPassed(39));
    }

    @Test void abovePass() {
        assertTrue(x.isPassed(41));
    }

    @Test void zero() {
        assertEquals("F", x.grade(0));
    }

    @Test void minimumB() {
        assertEquals("B", x.grade(60));
    }

    @Test void minimumA() {
        assertEquals("A", x.grade(80));
    }

    @Test void fullMarks() {
        assertEquals("A", x.grade(100));
    }

    @Test void lowC() {
        assertEquals("C", x.grade(43));
    }

    @Test void negative() {
        assertThrows(IllegalArgumentException.class, () -> x.grade(-1));
    }

    @Test void overflow() {
        assertThrows(IllegalArgumentException.class, () -> x.grade(101));
    }

}
