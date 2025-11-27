package MathPlot;

import java.util.ArrayList;
import java.util.List;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.MouseButton;
import javafx.scene.input.ScrollEvent;
import javafx.scene.paint.Color;
import javafx.scene.transform.Affine;

public class MathPlot {
    private class Plotter implements PlotterInterface {
        private interface PlotterItem {
            void plot();
        }

        private abstract class PlotterBase implements PlotterItem {
            final protected GraphicsContext gc;
            final protected Color color;
            final protected double lineWidth;

            public PlotterBase(Color color, double lineWidth) {
                this.gc = Plotter.this.canvas.getGraphicsContext2D();
                this.color = color;
                this.lineWidth = lineWidth;
            }
        }

        final List<PlotterItem> items;
        final private Canvas canvas;
        private Point min, max;
        private Point lastMouse;

        private class Circle extends PlotterBase {
            final private Point c;
            final private double r;

            public Circle(Point c, double r, Color color, double lineWidth) {
                super(color, lineWidth);

                this.c = c;
                this.r = r;
            }

            @Override
            public void plot() {
                this.gc.setStroke(this.color);
                this.gc.setLineWidth(this.lineWidth);
                this.gc.strokeOval(-this.r + this.c.x(), -this.r + this.c.y(),
                        2 * this.r + this.c.x(), 2 * this.r + this.c.y());
            }
        }

        private class Curve extends PlotterBase {
            final private Point.Iterator ptIt;

            public Curve(Point.Iterator ptIt, Color color, double lineWidth) {
                super(color, lineWidth);

                this.ptIt = ptIt;
            }

            @Override
            public void plot() {
                this.ptIt.reset();

                if (!this.ptIt.hasNext()) {
                    return;
                }

                this.gc.setLineWidth(this.lineWidth);
                this.gc.setStroke(this.color);

                this.gc.beginPath();

                Point origin = this.ptIt.nextPoint();
                this.gc.moveTo(origin.x(), origin.y());

                while (this.ptIt.hasNext()) {
                    final Point np = this.ptIt.nextPoint();

                    if (!this.ptIt.hasBreak()) {
                        this.gc.lineTo(np.x(), np.y());
                    }

                    this.gc.moveTo(np.x(), np.y());
                }

                this.gc.stroke();
            }
        }

        private class Line extends PlotterBase {
            final private Point from;
            final private Point to;

            public Line(Point from, Point to, Color color, double lineWidth) {
                super(color, lineWidth);

                this.from = from;
                this.to = to;
            }

            @Override
            public void plot() {
                this.gc.setStroke(this.color);
                this.gc.setLineWidth(this.lineWidth);
                this.gc.strokeLine(this.from.x(), this.from.y(), this.to.x(), this.to.y());
            }
        }

        public Plotter(Canvas canvas, Point min, Point max) {
            this.min = min;
            this.max = max;
            this.items = new ArrayList<>();
            this.canvas = canvas;

            // listener params renamed so Java 21 is happy
            this.canvas.widthProperty().addListener(obs -> render());
            this.canvas.heightProperty().addListener(obs -> render());

            this.canvas.setOnMousePressed(e -> {
                if (e.getButton() == MouseButton.PRIMARY) {
                    this.lastMouse = new Point(e.getX(), e.getY());
                }
            });

            this.canvas.setOnMouseDragged(e -> {
                if (e.getButton() == MouseButton.PRIMARY) {
                    double dx = e.getX() - this.lastMouse.x();
                    double dy = e.getY() - this.lastMouse.y();

                    double width = this.canvas.getWidth();
                    double height = this.canvas.getHeight();

                    double dxUnits = (dx / width) * (this.max.x() - this.min.x());
                    double dyUnits = (dy / height) * (this.max.y() - this.min.y());

                    this.min = new Point(this.min.x() - dxUnits, this.min.y() + dyUnits);
                    this.max = new Point(this.max.x() - dxUnits, this.max.y() + dyUnits);
                    this.lastMouse = new Point(e.getX(), e.getY());

                    render();
                }
            });

            this.canvas.addEventHandler(ScrollEvent.SCROLL, e -> {
                double zoomFactor = (e.getDeltaY() > 0) ? 0.9 : 1.1;

                double mouseX = e.getX();
                double mouseY = e.getY();

                double width = this.canvas.getWidth();
                double height = this.canvas.getHeight();

                double mouseXUnit = this.min.x() + (mouseX / width) * (this.max.x() - this.min.x());
                double mouseYUnit = this.max.y() - (mouseY / height) * (this.max.y() - this.min.y());

                double newWidth = (this.max.x() - this.min.x()) * zoomFactor;
                double newHeight = (this.max.y() - this.min.y()) * zoomFactor;

                double xMin = mouseXUnit - (mouseX - 0) / width * newWidth;
                double xMax = this.min.x() + newWidth;

                double yMax = mouseYUnit + (mouseY - 0) / height * newHeight;
                double yMin = this.max.y() - newHeight;

                this.min = new Point(xMin, yMin);
                this.max = new Point(xMax, yMax);

                render();
            });
        }

        @Override
        public void addCircle(Point c, double r, Color color, double lineWidth) {
            this.items.add(new Circle(c, r, color, lineWidth));
        }

        @Override
        public void addLine(Point from, Point to, Color color, double lineWidth) {
            this.items.add(new Line(from, to, color, lineWidth));
        }

        @Override
        public void addCurve(Point.Iterator ptIt, Color color, double lineWidth) {
            this.items.add(new Curve(ptIt, color, lineWidth));
        }

        @Override
        public Canvas getCanvas() {
            return this.canvas;
        }

        public void render() {
            double width = this.canvas.getWidth();
            double height = this.canvas.getHeight();

            final GraphicsContext gc = this.canvas.getGraphicsContext2D();

            gc.setTransform(new Affine());
            gc.setFill(Color.WHITE);
            gc.fillRect(0, 0, width, height);

            Affine transform = new Affine();
            transform.appendTranslation(0, height);
            transform.appendScale(1, -1);
            transform.appendScale(width / (this.max.x() - this.min.x()),
                    height / (this.max.y() - this.min.y()));
            transform.appendTranslation(-this.min.x(), -this.min.y());

            gc.setTransform(transform);

            for (final PlotterItem item : this.items) {
                item.plot();
            }
        }
    }

    public enum PlotType {
        Cartesian, Polar
    }

    public enum ExpressionFormat {
        AOS, RPN
    }

    // ----- OUR ADDITIONS (fields / enums) -----

    public enum IntegrationMode {
        RECT,
        TRAP
    }

    private Expr expr;               // current f(x)
    private Expr derivative;         // f'(x) (for printing)
    private ExpressionParser aosParser;
    private ExpressionParser rpnParser;
    private IntegrationMode integrationMode = IntegrationMode.RECT;

    // Iterator for Cartesian plotting
    private static class FunctionIterator implements Point.Iterator {
        private final Expr expr;
        private final double xMin;
        private final double xMax;
        private final int steps;
        private int i = 0;

        public FunctionIterator(Expr expr, double xMin, double xMax, int steps) {
            this.expr = expr;
            this.xMin = xMin;
            this.xMax = xMax;
            this.steps = steps;
        }

        @Override
        public boolean hasNext() {
            return i <= steps;
        }

        @Override
        public boolean hasBreak() {
            return false; // bare minimum: ignore discontinuities
        }

        @Override
        public void reset() {
            i = 0;
        }

        @Override
        public Point nextPoint() {
            if (!hasNext()) {
                throw new java.util.NoSuchElementException();
            }
            double t = (double) i / steps;
            double x = xMin + t * (xMax - xMin);
            double y = expr.eval(x);
            i++;
            return new Point(x, y);
        }
    }

    // Iterator for Polar plotting: interpret expr as r(θ), with variable x = θ
    private static class PolarIterator implements Point.Iterator {
        private final Expr expr;
        private final double thetaMin;
        private final double thetaMax;
        private final int steps;
        private int i = 0;

        public PolarIterator(Expr expr, double thetaMin, double thetaMax, int steps) {
            this.expr = expr;
            this.thetaMin = thetaMin;
            this.thetaMax = thetaMax;
            this.steps = steps;
        }

        @Override
        public boolean hasNext() {
            return i <= steps;
        }

        @Override
        public boolean hasBreak() {
            return false;
        }

        @Override
        public void reset() {
            i = 0;
        }

        @Override
        public Point nextPoint() {
            if (!hasNext()) {
                throw new java.util.NoSuchElementException();
            }
            double t = (double) i / steps;
            double theta = thetaMin + t * (thetaMax - thetaMin);
            double r = expr.eval(theta);   // use expression as r(θ)
            double x = r * Math.cos(theta);
            double y = r * Math.sin(theta);
            i++;
            return new Point(x, y);
        }
    }

    // ------------ CONSTRUCTOR ------------

    public MathPlot() {
        // YOU CAN CHANGE HERE
        // set up parsers via the ExpressionParser interface (Strategy-ish)
        this.aosParser = input -> new AosBuilder().build(input);
        this.rpnParser = input -> new RpnBuilder().build(input);
        this.integrationMode = IntegrationMode.RECT;
    }

    // Optional, not required by App, but good design
    public void setIntegrationMode(IntegrationMode mode) {
        this.integrationMode = mode;
    }

    // ------------ EXPRESSION SETUP ------------

    public void setExpression(String exprStr, ExpressionFormat format) {
        // YOU CAN CHANGE HERE
        try {
            switch (format) {
                case AOS:
                    this.expr = aosParser.parse(exprStr);
                    break;
                case RPN:
                    this.expr = rpnParser.parse(exprStr);
                    break;
                default:
                    throw new IllegalArgumentException("Unknown expression format");
            }
            // compute derivative
            this.derivative = this.expr.derive();

            // simplify both expression and derivative
            this.expr = simplifyExpr(this.expr);
            this.derivative = simplifyExpr(this.derivative);
        } catch (Exception e) {
            // for the exam: throwing RuntimeException is enough
            throw new RuntimeException("Failed to parse expression: " + e.getMessage(), e);
        }
    }

    // ------------ PLOTTING ------------

    public void plot(Canvas canvas, PlotType type) {
        final Plotter pf = new Plotter(canvas, new Point(-10, -10), new Point(10, 10));

        // YOU CAN CHANGE HERE

        // if no expression yet, just clear & render
        if (expr == null) {
            pf.render();
            return;
        }

        // grid: 1-unit spaced lines
        for (int i = -10; i <= 10; i++) {
            // vertical grid lines
            pf.addLine(new Point(i, -10), new Point(i, 10), Color.LIGHTGRAY, 0.005);
            // horizontal grid lines
            pf.addLine(new Point(-10, i), new Point(10, i), Color.LIGHTGRAY, 0.005);
        }

        // axes on top of grid
        pf.addLine(new Point(-10, 0), new Point(10, 0), Color.GRAY, 0.02); // x-axis
        pf.addLine(new Point(0, -10), new Point(0, 10), Color.GRAY, 0.02); // y-axis

        // function + derivative
        switch (type) {
            case Cartesian:
                plotCartesian(pf);
                break;
            case Polar:
                plotPolar(pf);
                break;
            default:
                // nothing
        }

        pf.render();
    }

    private void plotCartesian(Plotter pf) {
        Point.Iterator it = new FunctionIterator(expr, -10.0, 10.0, 2000);
        pf.addCurve(it, Color.BLUE, 0.02);
        if (derivative != null) {
            Point.Iterator derIt = new FunctionIterator(derivative, -10.0, 10.0, 2000);
            pf.addCurve(derIt, Color.GREEN, 0.02);
        }
    }

    private void plotPolar(Plotter pf) {
        Point.Iterator it = new PolarIterator(expr, 0.0, 2.0 * Math.PI, 2000);
        pf.addCurve(it, Color.RED, 0.02);
        // derivative also plotted as polar curve
        if (derivative != null) {
            Point.Iterator derIt = new PolarIterator(derivative, 0.0, 2.0 * Math.PI, 2000);
            pf.addCurve(derIt, Color.ORANGE, 0.02);
        }
    }

    // ------------ AREA (NUMERICAL INTEGRATION) ------------

    public double area() {
        // YOU CAN CHANGE HERE

        if (expr == null) {
            return 0.0;
        }

        // fixed interval and steps: bare minimum
        double a = -5.0;
        double b = 5.0;
        int n = 1000;
        double h = (b - a) / n;

        switch (integrationMode) {
            case RECT:
                return rectIntegral(expr, a, b, n, h);
            case TRAP:
                return trapIntegral(expr, a, b, n, h);
            default:
                return 0.0;
        }
    }

    private double rectIntegral(Expr f, double a, double b, int n, double h) {
        double sum = 0.0;
        double x = a;
        for (int i = 0; i < n; i++) {
            sum += f.eval(x);    // left-rectangle rule
            x += h;
        }
        return sum * h;
    }

    private double trapIntegral(Expr f, double a, double b, int n, double h) {
        double sum = 0.5 * (f.eval(a) + f.eval(b));
        double x = a + h;
        for (int i = 1; i < n; i++) {
            sum += f.eval(x);
            x += h;
        }
        return sum * h;
    }

    //--------------Simplifying---------------
    private Expr simplifyExpr(Expr e) {
        if (e == null) {
            return null;
        }

        // Constants and variables are already "simple"
        if (e instanceof ConstantExpr) {
            return e;
        }
        if (e instanceof VariableExpr) {
            return e;
        }

        // Functions: just simplify the argument
        if (e instanceof FunctionExpr) {
            FunctionExpr f = (FunctionExpr) e;
            Expr simpleArg = simplifyExpr(f.getArg());
            return new FunctionExpr(f.getType(), simpleArg);
        }

        if (e instanceof BinaryOpExpr) {
            BinaryOpExpr b = (BinaryOpExpr) e;

            Expr leftS  = simplifyExpr(b.getLeft());
            Expr rightS = simplifyExpr(b.getRight());

            // 1) If both sides are constants → constant folding
            if (leftS instanceof ConstantExpr && rightS instanceof ConstantExpr) {
                double a = ((ConstantExpr) leftS).getValue();
                double c = ((ConstantExpr) rightS).getValue();
                switch (b.getOp()) {
                    case ADD: return new ConstantExpr(a + c);
                    case SUB: return new ConstantExpr(a - c);
                    case MUL: return new ConstantExpr(a * c);
                    case DIV: return new ConstantExpr(a / c);
                    case POW: return new ConstantExpr(Math.pow(a, c));
                }
            }

            // 2) Simplifications when RIGHT side is a constant
            if (rightS instanceof ConstantExpr) {
                double c = ((ConstantExpr) rightS).getValue();
                switch (b.getOp()) {
                    case ADD:
                        // x + 0 → x
                        if (c == 0.0) return leftS;
                        break;
                    case SUB:
                        // x - 0 → x
                        if (c == 0.0) return leftS;
                        break;
                    case MUL:
                        // x * 1 → x
                        if (c == 1.0) return leftS;
                        // x * 0 → 0
                        if (c == 0.0) return new ConstantExpr(0.0);
                        break;
                    case DIV:
                        // x / 1 → x
                        if (c == 1.0) return leftS;
                        break;
                    case POW:
                        // x^1 → x
                        if (c == 1.0) return leftS;
                        // x^0 → 1
                        if (c == 0.0) return new ConstantExpr(1.0);
                        break;
                }
            }

            // 3) Simplifications when LEFT side is a constant
            if (leftS instanceof ConstantExpr) {
                double a = ((ConstantExpr) leftS).getValue();
                switch (b.getOp()) {
                    case ADD:
                        // 0 + x → x
                        if (a == 0.0) return rightS;
                        break;
                    case MUL:
                        // 1 * x → x
                        if (a == 1.0) return rightS;
                        // 0 * x → 0
                        if (a == 0.0) return new ConstantExpr(0.0);
                        break;
                    case DIV:
                        // 0 / x → 0  (x ≠ 0; we ignore division by zero here)
                        if (a == 0.0) return new ConstantExpr(0.0);
                        break;
                    default:
                        break;
                }
            }

            // 4) If nothing matched, rebuild with simplified children
            return new BinaryOpExpr(b.getOp(), leftS, rightS);
        }

        // fallback, should not happen
        return e;
    }

    // ------------ PRINTING ------------

    public List<String> print(ExpressionFormat format) {
        final List<String> res = new ArrayList<>();

        // YOU CAN CHANGE HERE

        if (expr == null) {
            return res;
        }

        switch (format) {
            case AOS:
                res.add(expr.toAosString());
                if (derivative != null) {
                    res.add("d/dx = " + derivative.toAosString());
                }
                break;

            case RPN:
                res.add(expr.toRpnString());
                if (derivative != null) {
                    res.add("d/dx = " + derivative.toRpnString());
                }
                break;

            default:
                // nothing
        }

        return res;
    }
}
