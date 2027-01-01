package gg.axel.launcher.core;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.scene.paint.Color;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Base64;

public final class CosmeticsService {
    public static final Path SKIN_PATH = LauncherConfig.COSMETICS_DIR.resolve("skin.png");
    public static final Path CAPE_PATH = LauncherConfig.COSMETICS_DIR.resolve("cape.png");

    public static void saveSkin(Path sourcePng) throws IOException {
        Files.createDirectories(LauncherConfig.COSMETICS_DIR);
        Files.copy(sourcePng, SKIN_PATH, StandardCopyOption.REPLACE_EXISTING);
    }

    public static void saveCape(Path sourcePng) throws IOException {
        Files.createDirectories(LauncherConfig.COSMETICS_DIR);
        Files.copy(sourcePng, CAPE_PATH, StandardCopyOption.REPLACE_EXISTING);
    }

    public static boolean saveDataUrlPng(String dataUrl, Path target) {
        if (dataUrl == null || !dataUrl.startsWith("data:image/png;base64,")) return false;
        try {
            String b64 = dataUrl.substring("data:image/png;base64,".length()).trim();
            byte[] bytes = Base64.getDecoder().decode(b64);
            Files.createDirectories(LauncherConfig.COSMETICS_DIR);
            Files.write(target, bytes);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    public static void drawHeadIcon(Canvas canvas, Image skin) {
        GraphicsContext g = canvas.getGraphicsContext2D();
        double cw = canvas.getWidth(), ch = canvas.getHeight();
        g.clearRect(0, 0, cw, ch);
        if (skin == null || skin.isError() || skin.getWidth() < 64 || skin.getHeight() < 32) {
            g.setFill(Color.web("#c7ef70"));
            g.fillRoundRect(0, 0, cw, ch, 8, 8);
            g.setFill(Color.web("#1d2a24"));
            g.fillRect(cw * 0.22, ch * 0.36, cw * 0.16, ch * 0.16);
            g.fillRect(cw * 0.62, ch * 0.36, cw * 0.16, ch * 0.16);
            g.setFill(Color.web("#568934"));
            g.fillRect(cw * 0.30, ch * 0.66, cw * 0.40, ch * 0.10);
            return;
        }
        PixelReader pr = skin.getPixelReader();
        if (pr == null) return;
        double u = skin.getWidth() / 64.0;
        double sx = cw / 8.0, sy = ch / 8.0;
        blitPart(g, pr, u, 8, 8, 8, 8, 0, 0, sx, false);
        blitPart(g, pr, u, 40, 8, 8, 8, 0, 0, sx, true);
    }

    public static void removeSkin() {
        try { Files.deleteIfExists(SKIN_PATH); } catch (IOException ignored) {}
    }

    public static void removeCape() {
        try { Files.deleteIfExists(CAPE_PATH); } catch (IOException ignored) {}
    }

    public static Image loadSkinImage() {
        if (!Files.exists(SKIN_PATH)) return null;
        return new Image(SKIN_PATH.toUri().toString(), false);
    }

    public static Image loadCapeImage() {
        if (!Files.exists(CAPE_PATH)) return null;
        return new Image(CAPE_PATH.toUri().toString(), false);
    }

    public static void drawSkinPreview(Canvas canvas, Image skin, boolean slim) {
        GraphicsContext g = canvas.getGraphicsContext2D();
        double cw = canvas.getWidth(), ch = canvas.getHeight();
        g.clearRect(0, 0, cw, ch);

        if (skin == null || skin.isError() || skin.getWidth() < 64 || skin.getHeight() < 32) {
            // Default cute winter placeholder silhouette
            double scale = Math.min(cw / 16.0, ch / 32.0) * 0.85;
            double ox = (cw - 16 * scale) / 2.0;
            double oy = (ch - 32 * scale) / 2.0;
            g.setFill(Color.web("#c7ef70"));
            g.fillRoundRect(ox + 4 * scale, oy + 0, 8 * scale, 8 * scale, 6, 6);
            g.setFill(Color.web("#233336"));
            g.fillRect(ox + 5.5 * scale, oy + 3 * scale, 1.3 * scale, 1.3 * scale);
            g.fillRect(ox + 9.2 * scale, oy + 3 * scale, 1.3 * scale, 1.3 * scale);
            g.setFill(Color.web("#4f8ea8"));
            g.fillRect(ox + 4 * scale, oy + 8 * scale, 8 * scale, 12 * scale);
            g.setFill(Color.web("#3b6e82"));
            g.fillRect(ox + 0.5 * scale, oy + 8 * scale, 3.2 * scale, 11 * scale);
            g.fillRect(ox + 12.3 * scale, oy + 8 * scale, 3.2 * scale, 11 * scale);
            g.setFill(Color.web("#1f2e34"));
            g.fillRect(ox + 4 * scale, oy + 20 * scale, 3.8 * scale, 12 * scale);
            g.fillRect(ox + 8.2 * scale, oy + 20 * scale, 3.8 * scale, 12 * scale);
            return;
        }

        PixelReader pr = skin.getPixelReader();
        if (pr == null) return;
        double u = skin.getWidth() / 64.0;
        double scale = Math.min(cw / 16.0, ch / 32.0) * 0.88;
        double ox = (cw - 16 * scale) / 2.0;
        double oy = (ch - 32 * scale) / 2.0;

        // Head + Hat
        blitPart(g, pr, u, 8, 8, 8, 8, ox + 4 * scale, oy, scale, false);
        blitPart(g, pr, u, 40, 8, 8, 8, ox + 4 * scale, oy, scale, true);
        // Body + Jacket
        blitPart(g, pr, u, 20, 20, 8, 12, ox + 4 * scale, oy + 8 * scale, scale, false);
        if (skin.getHeight() >= 64) {
            blitPart(g, pr, u, 20, 36, 8, 12, ox + 4 * scale, oy + 8 * scale, scale, true);
        }
        int armW = slim ? 3 : 4;
        // Right Arm
        blitPart(g, pr, u, 44, 20, armW, 12, ox + (4 - armW) * scale, oy + 8 * scale, scale, false);
        if (skin.getHeight() >= 64) {
            blitPart(g, pr, u, 44, 36, armW, 12, ox + (4 - armW) * scale, oy + 8 * scale, scale, true);
            // Left Arm
            blitPart(g, pr, u, 36, 52, armW, 12, ox + 12 * scale, oy + 8 * scale, scale, false);
            blitPart(g, pr, u, 52, 52, armW, 12, ox + 12 * scale, oy + 8 * scale, scale, true);
        } else {
            blitPart(g, pr, u, 44, 20, armW, 12, ox + 12 * scale, oy + 8 * scale, scale, false);
        }
        // Right Leg
        blitPart(g, pr, u, 4, 20, 4, 12, ox + 4 * scale, oy + 20 * scale, scale, false);
        if (skin.getHeight() >= 64) {
            blitPart(g, pr, u, 4, 36, 4, 12, ox + 4 * scale, oy + 20 * scale, scale, true);
            // Left Leg
            blitPart(g, pr, u, 20, 52, 4, 12, ox + 8 * scale, oy + 20 * scale, scale, false);
            blitPart(g, pr, u, 4, 52, 4, 12, ox + 8 * scale, oy + 20 * scale, scale, true);
        } else {
            blitPart(g, pr, u, 4, 20, 4, 12, ox + 8 * scale, oy + 20 * scale, scale, false);
        }
    }

    public static void drawCapePreview(Canvas canvas, Image cape) {
        GraphicsContext g = canvas.getGraphicsContext2D();
        double cw = canvas.getWidth(), ch = canvas.getHeight();
        g.clearRect(0, 0, cw, ch);

        if (cape == null || cape.isError() || cape.getWidth() < 22 || cape.getHeight() < 17) {
            double w = cw * 0.56, h = ch * 0.80;
            double ox = (cw - w) / 2.0, oy = (ch - h) / 2.0;
            g.setFill(Color.web("#18272b"));
            g.fillRoundRect(ox, oy, w, h, 8, 8);
            g.setStroke(Color.rgb(188, 232, 255, 0.35));
            g.setLineWidth(1.5);
            g.strokeRoundRect(ox, oy, w, h, 8, 8);
            g.setFill(Color.web("#c7ef70"));
            g.fillOval(cw / 2 - 10, ch / 2 - 10, 20, 20);
            return;
        }
        PixelReader pr = cape.getPixelReader();
        if (pr == null) return;
        double u = cape.getWidth() / 64.0;
        double scale = Math.min(cw / 10.0, ch / 16.0) * 0.88;
        double ox = (cw - 10 * scale) / 2.0;
        double oy = (ch - 16 * scale) / 2.0;
        blitPart(g, pr, u, 1, 1, 10, 16, ox, oy, scale, false);
    }

    private static void blitPart(GraphicsContext g, PixelReader pr, double u,
                                 int sx, int sy, int sw, int sh,
                                 double dx, double dy, double scale, boolean skipTransparent) {
        for (int y = 0; y < sh; y++) {
            for (int x = 0; x < sw; x++) {
                int px = (int) Math.floor((sx + x) * u);
                int py = (int) Math.floor((sy + y) * u);
                Color col = pr.getColor(px, py);
                if (skipTransparent && col.getOpacity() < 0.05) continue;
                g.setFill(col);
                g.fillRect(dx + x * scale, dy + y * scale, Math.ceil(scale), Math.ceil(scale));
            }
        }
    }

    private CosmeticsService() {}
}
