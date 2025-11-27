package MathPlot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class AosBuilderTest {

    @Test
    void parsesSimpleAddExpression() throws Exception {
        AosBuilder builder = new AosBuilder();

        Expr expr = builder.build("2 + 3");

        // structure & eval
        assertNotNull(expr);
        assertEquals(5.0, expr.eval(0.0), 1e-9);

        // AOS representation should be a single constant after simplification in MathPlot,
        // but here we just check that the produced tree prints a sane string.
        String aos = expr.toAosString();
        assertTrue(aos.contains("2.0"));
        assertTrue(aos.contains("3.0"));
        assertTrue(aos.contains("+"));
    }

    @Test
    void parsesSinOfX() throws Exception {
        AosBuilder builder = new AosBuilder();

        Expr expr = builder.build("sin(x)");

        assertNotNull(expr);
        // evaluate at 0 → sin(0) = 0
        assertEquals(0.0, expr.eval(0.0), 1e-9);

        // derivative of sin(x) is cos(x) * 1
        Expr d = expr.derive();
        String dAos = d.toAosString();
        assertTrue(dAos.contains("cos"));
        assertTrue(dAos.contains("x"));
    }

    @Test
    void parsesMixedOperators() throws Exception {
        AosBuilder builder = new AosBuilder();

        // uses +, -, *, /, ^ in one expression
        Expr expr = builder.build("2 + 3 * x - 4 / x ^ 2");

        assertNotNull(expr);
        // just check it can be evaluated without throwing
        double val = expr.eval(2.0);
        assertFalse(Double.isNaN(val));
    }
}
