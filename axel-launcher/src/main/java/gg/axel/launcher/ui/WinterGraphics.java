package gg.axel.launcher.ui;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.StrokeLineCap;

public final class WinterGraphics {

    public static Canvas createSnowman(double width, double height, boolean limeScarf) {
        Canvas c = new Canvas(width, height);
        c.setMouseTransparent(true);
        GraphicsContext g = c.getGraphicsContext2D();
        g.scale(width / 110.0, height / 120.0);

        // Soft shadow
        g.setFill(Color.rgb(0, 0, 0, 0.34));
        g.fillOval(21, 105, 68, 11);

        // Arms
        g.setStroke(Color.web("#78553b"));
        g.setLineWidth(4.2);
        g.setLineCap(StrokeLineCap.ROUND);
        g.strokeLine(32, 76, 13, 62);
        g.strokeLine(19, 66, 14, 57);
        g.strokeLine(78, 76, 97, 62);
        g.strokeLine(91, 66, 96, 57);

        // Body
        g.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#ffffff")),
                new Stop(1, Color.web("#c6e5f7"))));
        g.fillOval(28, 57, 54, 52);

        // Head
        g.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#ffffff")),
                new Stop(1, Color.web("#d8effc"))));
        g.fillOval(36, 29, 38, 36);

        // Buttons
        g.setFill(Color.web("#1c2729"));
        g.fillOval(52.2, 72, 5.6, 5.6);
        g.fillOval(52.2, 82, 5.6, 5.6);
        g.fillOval(52.2, 92, 5.6, 5.6);

        // Scarf
        Color scarfMain = limeScarf ? Color.web("#c7ef70") : Color.web("#7ec9f2");
        Color scarfTail = limeScarf ? Color.web("#9ed047") : Color.web("#55a9d6");
        g.setFill(scarfMain);
        g.fillRoundRect(35, 58, 40, 8.5, 6, 6);
        g.fillPolygon(new double[]{62, 70, 77, 68}, new double[]{63, 63, 85, 87}, 4);
        g.setFill(scarfTail);
        g.fillPolygon(new double[]{65, 70, 77, 72}, new double[]{63, 63, 85, 86}, 4);

        // Eyes & smile
        g.setFill(Color.web("#162022"));
        g.fillOval(45.5, 42, 4.8, 4.8);
        g.fillOval(59.5, 42, 4.8, 4.8);
        g.setStroke(Color.web("#162022"));
        g.setLineWidth(1.9);
        g.strokeArc(47.5, 47, 15, 9, 200, 140, javafx.scene.shape.ArcType.OPEN);

        // Carrot nose
        g.setFill(Color.web("#f28c38"));
        g.fillPolygon(new double[]{55, 70, 55}, new double[]{45.5, 49.5, 52.5}, 3);

        // Hat
        g.setFill(Color.web("#1e2a2e"));
        g.fillRoundRect(34, 28, 42, 5.5, 4, 4);
        g.fillRoundRect(41, 10, 28, 20, 5, 5);
        g.setFill(scarfMain);
        g.fillRect(41, 23, 28, 4.2);
        // Snow speck on hat
        g.setFill(Color.web("#eef8ff"));
        g.fillOval(59, 10, 10, 5);

        return c;
    }

    public static Canvas createIcicleStrip(double width, double height) {
        Canvas c = new Canvas(width, height);
        c.setMouseTransparent(true);
        GraphicsContext g = c.getGraphicsContext2D();
        g.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(245, 251, 255, 0.90)),
                new Stop(0.55, Color.rgb(168, 224, 255, 0.72)),
                new Stop(1, Color.rgb(112, 196, 245, 0.14))));

        double[] pattern = {10, 5, 13, 6, 9, 15, 4, 11, 7, 14, 5, 8, 12, 6};
        double x = 0;
        int i = 0;
        while (x < width) {
            double step = 16 + (i % 3) * 4;
            double len = Math.min(height - 1, pattern[i % pattern.length] * (height / 16.0));
            g.fillPolygon(
                    new double[]{x, x + step * 0.5, x + step},
                    new double[]{0, len, 0},
                    3
            );
            x += step;
            i++;
        }
        return c;
    }

    public static Canvas createButtonSnowCap(double width) {
        Canvas c = new Canvas(width, 16);
        c.setMouseTransparent(true);
        GraphicsContext g = c.getGraphicsContext2D();
        g.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#ffffff")),
                new Stop(0.7, Color.web("#e8f6ff")),
                new Stop(1, Color.web("#bfe2f7"))));
        g.fillOval(0, 4, width * 0.28, 14);
        g.fillOval(width * 0.16, 1, width * 0.30, 16);
        g.fillOval(width * 0.38, 2, width * 0.30, 15);
        g.fillOval(width * 0.60, 0, width * 0.26, 16);
        g.fillOval(width * 0.76, 4, width * 0.24, 14);
        return c;
    }

    private WinterGraphics() {}
}
