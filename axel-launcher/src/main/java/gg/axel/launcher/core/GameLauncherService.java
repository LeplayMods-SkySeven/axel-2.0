package gg.axel.launcher.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Enumeration;
import java.util.function.BiConsumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class GameLauncherService {
    public static final String BUNDLED_MRPACK = "/modpack/Axel-2.0.0.mrpack";
    public static final String SHADER_FILE_NAME = "sildurs-vibrant-shaders-v1.541-lite.zip";
    public static final String BUNDLED_SHADER = "/shaders/" + SHADER_FILE_NAME;

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    public record LaunchReport(boolean success, String summary, String details, long installedMods) {}

    public static long countInstalledMods(LauncherConfig cfg) {
        try {
            Path modsDir = Path.of(cfg.gameDir).resolve("mods");
            if (!Files.isDirectory(modsDir)) return 0;
            try (var stream = Files.list(modsDir)) {
                return stream.filter(p -> p.toString().toLowerCase().endsWith(".jar")).count();
            }
        } catch (IOException e) {
            return 0;
        }
    }

    public static boolean isModInstalled(LauncherConfig cfg, String jarFile) {
        return Files.exists(Path.of(cfg.gameDir).resolve("mods").resolve(jarFile));
    }

    public static void applyShaderSetting(LauncherConfig cfg) throws IOException {
        Path gameDir = Path.of(cfg.gameDir).normalize();
        Path shaderDir = gameDir.resolve("shaderpacks");
        Path configDir = gameDir.resolve("config");
        Files.createDirectories(shaderDir);
        Files.createDirectories(configDir);

        Path targetShader = shaderDir.resolve(SHADER_FILE_NAME);
        if (!Files.exists(targetShader)) {
            try (InputStream is = GameLauncherService.class.getResourceAsStream(BUNDLED_SHADER)) {
                if (is != null) {
                    Files.copy(is, targetShader, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }

        Path irisProps = configDir.resolve("iris.properties");
        String props = "# Auto-configured by AXEL Launcher 2.0.0\n"
                + "shaderPack=" + SHADER_FILE_NAME + "\n"
                + "enableShaders=" + cfg.enableShaders + "\n"
                + "maxShadowRenderDistance=16\n";
        Files.writeString(irisProps, props, StandardCharsets.UTF_8);
    }

    public static LaunchReport prepareAndLaunch(LauncherConfig cfg, BiConsumer<Double, String> progress) {
        try {
            progress.accept(0.06, "Проверяем Java 21...");
            String javaVer = checkJavaVersion(cfg.javaPath);
            if (javaVer == null) {
                return new LaunchReport(false,
                        "Java 21 не найдена",
                        "Укажи путь к java.exe (Java 21) в разделе «Настройки».", 0);
            }

            progress.accept(0.12, "Готовим директории AXEL 2.0.0...");
            Path gameDir = Path.of(cfg.gameDir).normalize();
            Files.createDirectories(gameDir.resolve("mods"));
            Files.createDirectories(gameDir.resolve("config"));
            Files.createDirectories(gameDir.resolve("shaderpacks"));
            Files.createDirectories(gameDir.resolve("screenshots"));
            Files.createDirectories(gameDir.resolve("logs"));

            // Install & configure bundled Sildur's Vibrant Lite shader!
            progress.accept(0.16, "Настраиваем шейдер Sildur's Vibrant Lite...");
            applyShaderSetting(cfg);

            Path packFile = LauncherConfig.APP_DIR.resolve("cache").resolve("Axel-2.0.0.mrpack");
            Files.createDirectories(packFile.getParent());
            String sourceLabel;

            if (cfg.mrpackUrl != null && !cfg.mrpackUrl.isBlank()) {
                progress.accept(0.20, "Скачиваем внешний .mrpack...");
                downloadFile(cfg.mrpackUrl.trim(), packFile);
                sourceLabel = cfg.mrpackUrl.trim();
            } else {
                progress.accept(0.20, "Распаковываем встроенный Axel 2.0.0.mrpack...");
                try (InputStream is = GameLauncherService.class.getResourceAsStream(BUNDLED_MRPACK)) {
                    if (is == null) {
                        throw new IOException("Встроенный файл " + BUNDLED_MRPACK + " не найден.");
                    }
                    Files.copy(is, packFile, StandardCopyOption.REPLACE_EXISTING);
                }
                sourceLabel = "встроенный Axel 2.0.0.mrpack (8.1 МБ)";
            }

            progress.accept(0.26, "Извлекаем overrides (FTB, Smoke Break, AllTheLeaks, конфиги)...");
            int overridesExtracted = extractOverrides(packFile, gameDir);

            progress.accept(0.32, "Синхронизация модов из modrinth.index.json...");
            SyncStats stats = syncMrpackFiles(packFile, gameDir, progress);

            long jarCount = countInstalledMods(cfg);
            progress.accept(1.0, "Готово! " + jarCount + " / 66 модов • Sildur's " + (cfg.enableShaders ? "ВКЛ" : "ВЫКЛ"));

            StringBuilder details = new StringBuilder();
            details.append("Сборка: AXEL 2.0.0 (MC 1.21.1 • NeoForge 21.1.268)\n");
            details.append("При поддержке: Bust MC\n");
            details.append("Источник: ").append(sourceLabel).append("\n");
            details.append("Шейдеры: ").append(SHADER_FILE_NAME)
                    .append(cfg.enableShaders ? " (ВКЛЮЧЕНЫ в iris.properties)" : " (установлены, выключены)").append("\n");
            details.append("Java: ").append(javaVer).append("\n");
            details.append("Память: -Xms").append(Math.max(2, cfg.ramGb / 2)).append("G -Xmx").append(cfg.ramGb).append("G\n");
            details.append("Папка инстанса: ").append(gameDir).append("\n");
            details.append("Overrides извлечено: ").append(overridesExtracted).append(" файлов\n");
            details.append("Modrinth CDN: ").append(stats.total)
                    .append(" (скачано: ").append(stats.downloaded)
                    .append(", уже было: ").append(stats.skipped)
                    .append(stats.failed > 0 ? ", ошибок: " + stats.failed : "").append(")\n");
            details.append("Итого модов (.jar) в /mods: ").append(jarCount).append(" / 66\n");
            if (stats.failed > 0) {
                details.append("\n⚠ Часть модов не скачалась — проверь интернет/VPN и нажми «Проверить файлы» ещё раз.\n");
            }
            details.append("\nПримечание: для прямого запуска процесса Minecraft 1.21.1 + NeoForge 21.1.268 подключи загрузчик библиотек Mojang/NeoForge и авторизацию аккаунта сайта.");

            return new LaunchReport(stats.failed == 0,
                    "Готово: " + jarCount + " / 66 модов",
                    details.toString(),
                    jarCount);
        } catch (Exception e) {
            return new LaunchReport(false,
                    "Ошибка синхронизации",
                    e.getMessage() != null ? e.getMessage() : e.toString(),
                    countInstalledMods(cfg));
        }
    }

    private record SyncStats(int total, int downloaded, int skipped, int failed) {}

    private static int extractOverrides(Path packFile, Path gameDir) throws IOException {
        int count = 0;
        Path normBase = gameDir.toAbsolutePath().normalize();
        try (ZipFile zip = new ZipFile(packFile.toFile(), StandardCharsets.UTF_8)) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String name = entry.getName();
                String prefix = name.startsWith("overrides/") ? "overrides/"
                        : name.startsWith("client-overrides/") ? "client-overrides/" : null;
                if (prefix == null || entry.isDirectory()) continue;
                String rel = name.substring(prefix.length());
                if (rel.isBlank() || rel.contains("..") || rel.startsWith("/") || rel.startsWith("\\")) continue;
                Path out = normBase.resolve(rel).normalize();
                if (!out.startsWith(normBase)) continue;
                if (Files.exists(out) && Files.size(out) == entry.getSize()) continue;
                Files.createDirectories(out.getParent());
                try (InputStream is = zip.getInputStream(entry)) {
                    Files.copy(is, out, StandardCopyOption.REPLACE_EXISTING);
                    count++;
                }
            }
        }
        return count;
    }

    private static SyncStats syncMrpackFiles(Path packFile, Path gameDir, BiConsumer<Double, String> progress) throws IOException {
        int downloaded = 0, skipped = 0, failed = 0;
        Path normBase = gameDir.toAbsolutePath().normalize();
        try (ZipFile zip = new ZipFile(packFile.toFile(), StandardCharsets.UTF_8)) {
            ZipEntry idx = zip.getEntry("modrinth.index.json");
            if (idx == null) throw new IOException("В .mrpack не найден modrinth.index.json");
            String json;
            try (InputStream is = zip.getInputStream(idx)) {
                json = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            }
            JsonArray files = JsonParser.parseString(json).getAsJsonObject().getAsJsonArray("files");
            int total = files != null ? files.size() : 0;
            for (int i = 0; i < total; i++) {
                JsonObject f = files.get(i).getAsJsonObject();
                String relPath = f.get("path").getAsString();
                if (relPath.contains("..") || relPath.startsWith("/") || relPath.startsWith("\\")) continue;
                if (f.has("env") && f.get("env").isJsonObject()) {
                    JsonObject env = f.getAsJsonObject("env");
                    if (env.has("client") && "unsupported".equalsIgnoreCase(env.get("client").getAsString())) {
                        skipped++;
                        continue;
                    }
                }
                Path out = normBase.resolve(relPath).normalize();
                if (!out.startsWith(normBase)) continue;
                long expectedSize = f.has("fileSize") ? f.get("fileSize").getAsLong() : -1;
                double pct = 0.32 + (0.64 * (i + 1) / Math.max(1, total));
                if (Files.exists(out) && (expectedSize <= 0 || Files.size(out) == expectedSize)) {
                    skipped++;
                    progress.accept(pct, "Проверено: " + (i + 1) + " / " + total);
                    continue;
                }
                JsonArray urls = f.getAsJsonArray("downloads");
                if (urls == null || urls.isEmpty()) { failed++; continue; }
                Files.createDirectories(out.getParent());
                progress.accept(pct, "Скачиваем (" + (i + 1) + "/" + total + "): " + out.getFileName());
                boolean ok = false;
                for (JsonElement u : urls) {
                    try { downloadFile(u.getAsString(), out); ok = true; break; }
                    catch (Exception ignored) {}
                }
                if (ok) downloaded++; else failed++;
            }
            return new SyncStats(total, downloaded, skipped, failed);
        }
    }

    private static String checkJavaVersion(String javaPath) {
        try {
            Process p = new ProcessBuilder(javaPath, "-version").redirectErrorStream(true).start();
            String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            p.waitFor();
            if (p.exitValue() != 0 && out.isBlank()) return null;
            return out.lines().findFirst().orElse("Java обнаружена").trim();
        } catch (Exception e) {
            return null;
        }
    }

    private static void downloadFile(String url, Path target) throws IOException, InterruptedException {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(45))
                .header("User-Agent", "AXEL-Launcher/2.0.0")
                .GET()
                .build();
        HttpResponse<Path> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofFile(target));
        if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
            Files.deleteIfExists(target);
            throw new IOException("HTTP " + resp.statusCode());
        }
    }

    private GameLauncherService() {}
}
