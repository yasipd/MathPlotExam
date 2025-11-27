package MathPlot;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

/**
 * Core tests for the student code in MathPlot.
 * No JavaFX, no GUI – only pure logic.
 */
public class MathPlotCoreTest {

    // ---------------------------------------------------------------------
    // 1) AOS input, print in AOS and RPN
    // ---------------------------------------------------------------------
    @Test
    public void setExpressionAosAndPrintInBothFormats() {
        MathPlot mp = new MathPlot();

        // f(x) = x + 2
        mp.setExpression("x+2", MathPlot.ExpressionFormat.AOS);

        List<String> aos = mp.print(MathPlot.ExpressionFormat.AOS);
        List<String> rpn = mp.print(MathPlot.ExpressionFormat.RPN);

        // should have expression + derivative
        assertEquals(2, aos.size());
        assertEquals(2, rpn.size());

        // AOS must contain x and 2 somewhere
        assertTrue(aos.get(0).contains("x"));
        assertTrue(aos.get(0).contains("2.0"));

        // RPN string must be some variant of "x 2.0 +"
        assertTrue(rpn.get(0).contains("x"));
        assertTrue(rpn.get(0).contains("+"));
    }

    // ---------------------------------------------------------------------
    // 2) RPN input, print in AOS and RPN
    // ---------------------------------------------------------------------
    @Test
    public void setExpressionRpnAndPrintInBothFormats() {
        MathPlot mp = new MathPlot();

        // f(x) = x + 2, given in RPN
        mp.setExpression("x 2 +", MathPlot.ExpressionFormat.RPN);

        List<String> aos = mp.print(MathPlot.ExpressionFormat.AOS);
        List<String> rpn = mp.print(MathPlot.ExpressionFormat.RPN);

        assertEquals(2, aos.size());
        assertEquals(2, rpn.size());

        // RPN output must still look like an RPN expression
        assertTrue(rpn.get(0).contains("x"));
        assertTrue(rpn.get(0).contains("2.0"));
        assertTrue(rpn.get(0).contains("+"));

        // AOS output must contain x and 2 in infix form
        assertTrue(aos.get(0).contains("x"));
        assertTrue(aos.get(0).contains("2.0"));
    }

    // ---------------------------------------------------------------------
    // 3) print() when no expression – early return branch
    // ---------------------------------------------------------------------
    @Test
    public void printWithoutExpressionReturnsEmptyList() {
        MathPlot mp = new MathPlot();

        assertTrue(mp.print(MathPlot.ExpressionFormat.AOS).isEmpty());
        assertTrue(mp.print(MathPlot.ExpressionFormat.RPN).isEmpty());
    }

    // ---------------------------------------------------------------------
    // 4) area() when no expression – early return branch
    // ---------------------------------------------------------------------
    @Test
    public void areaWithoutExpressionReturnsZero() {
        MathPlot mp = new MathPlot();

        assertEquals(0.0, mp.area());
    }

    // ---------------------------------------------------------------------
    // 5) RECT vs TRAP integration – covers switch + both methods
    // ---------------------------------------------------------------------
    @Test
    public void integrationRectVsTrap() {
        MathPlot mp = new MathPlot();

        // simple continuous function f(x) = x
        mp.setExpression("x", MathPlot.ExpressionFormat.AOS);

        double rect = mp.area(); // default: RECT

        mp.setIntegrationMode(MathPlot.IntegrationMode.TRAP);
        double trap = mp.area();

        // the two numerical methods must not give exactly the same result
        assertNotEquals(rect, trap, 1e-9);
    }

    // ---------------------------------------------------------------------
    // 6) Simplification: derivative of 2*x + 3*x ⇒ 5.0
    //    tests constant-folding and simplifier rules
    // ---------------------------------------------------------------------
    @Test
    public void simplifyDerivativeConstantFolding() {
        MathPlot mp = new MathPlot();

        mp.setExpression("2*x+3*x", MathPlot.ExpressionFormat.AOS);
        List<String> aos = mp.print(MathPlot.ExpressionFormat.AOS);

        assertEquals(2, aos.size());
        String derivativeLine = aos.get(1);

        // d/dx = 5.0 (after simplification)
        assertTrue(derivativeLine.contains("d/dx"));
        assertTrue(derivativeLine.contains("5.0"));
    }

    // ---------------------------------------------------------------------
    // 7) Simplification: x*0 + 1*x ⇒ x
    //    exercises many of the algebraic rules in simplifyExpr
    // ---------------------------------------------------------------------
    @Test
    public void simplifyExpressionZeroAndOneRules() {
        MathPlot mp = new MathPlot();

        mp.setExpression("x*0+1*x", MathPlot.ExpressionFormat.AOS);
        List<String> aos = mp.print(MathPlot.ExpressionFormat.AOS);

        String exprLine = aos.get(0);
        // final simplified expression should just be "x"
        assertTrue(exprLine.contains("x"));
        // should not still contain "* 0" or "1 *"
        assertFalse(exprLine.contains("* 0"));
        assertFalse(exprLine.contains("1.0 *"));
    }

    // ---------------------------------------------------------------------
    // 8) Invalid expression must throw RuntimeException
    //    covers error branch in setExpression
    // ---------------------------------------------------------------------
    @Test
    public void invalidExpressionThrowsRuntimeException() {
        MathPlot mp = new MathPlot();

        assertThrows(RuntimeException.class, () ->
                mp.setExpression("THIS_IS_NOT_VALID", MathPlot.ExpressionFormat.AOS)
        );
    }

    // ---------------------------------------------------------------------
    // 9) Polar vs Cartesian – same function, just make sure
    //    plot() does not crash for both plot types.
    //    We do NOT inspect pixels, just call the method.
    // ---------------------------------------------------------------------
    @Test
    public void plotDoesNotCrashForBothTypes() {
        MathPlot mp = new MathPlot();
        mp.setExpression("sin(x+2)", MathPlot.ExpressionFormat.AOS);

        // headless tests: use a tiny Canvas – creating it does not require Toolkit
        javafx.scene.canvas.Canvas c = new javafx.scene.canvas.Canvas(100, 100);

        // the important part: these calls must not throw
        mp.plot(c, MathPlot.PlotType.Cartesian);
        mp.plot(c, MathPlot.PlotType.Polar);
    }

    // ---------------------------------------------------------------------
    // 10) Printing derivative in RPN – nothing fancy, just sanity
    // ---------------------------------------------------------------------
    @Test
    public void derivativePrintedInRpnFormat() {
        MathPlot mp = new MathPlot();
        mp.setExpression("x+2", MathPlot.ExpressionFormat.AOS);

        List<String> rpn = mp.print(MathPlot.ExpressionFormat.RPN);

        assertEquals(2, rpn.size());
        String derivativeRpn = rpn.get(1);

        assertTrue(derivativeRpn.contains("d/dx"));
        // derivative of x+2 is 1, in RPN it should contain "1.0"
        assertTrue(derivativeRpn.contains("1.0"));
    }
}
