package gg.axel.launcher.ui;

import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;

import java.util.Random;

public class SnowOverlay extends Pane {
    private static class Flake {
        double x, y, r, vy, vx, wobble, alpha;
    }

    private final Canvas canvas = new Canvas();
    private final Flake[] flakes;
    private final Random rng = new Random();
    private boolean enabled = true;
    private final AnimationTimer timer;

    public SnowOverlay(int count) {
        setMouseTransparent(true);
        setPickOnBounds(false);
        getChildren().add(canvas);
        canvas.widthProperty().bind(widthProperty());
        canvas.heightProperty().bind(heightProperty());

        flakes = new Flake[count];
        for (int i = 0; i < count; i++) {
            flakes[i] = new Flake();
            resetFlake(flakes[i], 1180, 720, true);
        }

        timer = new AnimationTimer() {
            private long last = 0;

            @Override
            public void handle(long now) {
                if (last == 0) {
                    last = now;
                    return;
                }
                double dt = Math.min(0.05, (now - last) / 1_000_000_000.0);
                last = now;
                draw(dt);
            }
        };
        timer.start();
    }

    private void resetFlake(Flake f, double w, double h, boolean randomY) {
        f.x = rng.nextDouble() * Math.max(100, w);
        f.y = randomY ? rng.nextDouble() * Math.max(100, h) : -6;
        f.r = 1.0 + rng.nextDouble() * 2.5;
        f.vy = 22 + rng.nextDouble() * 44;
        f.vx = -12 + rng.nextDouble() * 24;
        f.wobble = rng.nextDouble() * Math.PI * 2;
        f.alpha = 0.22 + rng.nextDouble() * 0.50;
    }

    private void draw(double dt) {
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.clearRect(0, 0, w, h);
        if (!enabled || w <= 0 || h <= 0) return;

        for (Flake f : flakes) {
            f.wobble += dt * 1.4;
            f.x += (f.vx + Math.sin(f.wobble) * 14) * dt;
            f.y += f.vy * dt;
            if (f.y > h + 8) resetFlake(f, w, h, false);
            if (f.x < -8) f.x = w + 6;
            if (f.x > w + 8) f.x = -6;
            g.setFill(Color.rgb(238, 248, 255, f.alpha));
            g.fillOval(f.x, f.y, f.r * 2, f.r * 2);
        }
    }

    public void setSnowEnabled(boolean on) {
        this.enabled = on;
        if (!on) {
            canvas.getGraphicsContext2D().clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
        }
    }

    public boolean isSnowEnabled() {
        return enabled;
    }
}
