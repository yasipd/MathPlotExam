package MathPlot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class RpnBuilderTest {

    @Test
    void parsesSimpleAddExpression() throws Exception {
        RpnBuilder builder = new RpnBuilder();

        // RPN: 2 3 +
        Expr expr = builder.build("2 3 +");

        assertNotNull(expr);
        assertEquals(5.0, expr.eval(0.0), 1e-9);
        assertEquals("2.0 3.0 +", expr.toRpnString().trim());
    }

    @Test
    void parsesSinOfX() throws Exception {
        RpnBuilder builder = new RpnBuilder();

        // RPN: x sin
        Expr expr = builder.build("x sin");

        assertNotNull(expr);
        assertEquals(0.0, expr.eval(0.0), 1e-9);

        Expr d = expr.derive();
        String dRpn = d.toRpnString();
        // derivative should include cos and x somewhere
        assertTrue(dRpn.contains("cos") || dRpn.contains("COS"));
    }

    @Test
    void parsesMoreComplexRpnExpression() throws Exception {
        RpnBuilder builder = new RpnBuilder();

        // (x + 2) * 3  →  x 2 + 3 *
        Expr expr = builder.build("x 2 + 3 *");

        double v1 = expr.eval(0.0); // (0+2)*3 = 6
        double v2 = expr.eval(1.0); // (1+2)*3 = 9

        assertEquals(6.0, v1, 1e-9);
        assertEquals(9.0, v2, 1e-9);
    }
}
