package gg.axel.launcher.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class LauncherConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static final Path APP_DIR = Path.of(System.getProperty("user.home"), ".axel-launcher");
    public static final Path CONFIG_PATH = APP_DIR.resolve("config.json");
    public static final Path COSMETICS_DIR = APP_DIR.resolve("cosmetics");

    public String nickname = "Player";
    public boolean loggedIn = false;
    public String accountEmail = "";
    public String appStatus = "none";
    public int ramGb = 8;
    public String javaPath = detectDefaultJava();
    public String gameDir = APP_DIR.resolve("instances").resolve("axel-2.0.0").toString();
    public String serverHost = "";
    public int serverPort = 25565;
    public String mrpackUrl = "";
    public String resolution = "1280x720";
    public boolean fullscreen = false;
    public boolean snowEnabled = true;
    public boolean enableShaders = true;
    public boolean slimSkin = false;
    public String siteUrl = ""; // Укажи URL твоего опубликованного сайта AXEL в Настройках
    public String supabaseUrl = ""; // Project URL из Supabase -> Project Settings -> API
    public String supabaseAnonKey = ""; // Публичный anon / publishable ключ Supabase
    public String jvmArgs = "-XX:+UseG1GC -XX:+ParallelRefProcEnabled -XX:MaxGCPauseMillis=200";

    public static String detectDefaultJava() {
        String javaHome = System.getProperty("java.home");
        if (javaHome != null && !javaHome.isBlank()) {
            boolean isWin = System.getProperty("os.name").toLowerCase().contains("win");
            Path candidate = Path.of(javaHome, "bin", isWin ? "java.exe" : "java");
            if (Files.exists(candidate)) {
                return candidate.toString();
            }
        }
        return "java";
    }

    public static LauncherConfig load() {
        try {
            if (Files.exists(CONFIG_PATH)) {
                String json = Files.readString(CONFIG_PATH, StandardCharsets.UTF_8);
                LauncherConfig cfg = GSON.fromJson(json, LauncherConfig.class);
                if (cfg != null) {
                    if (cfg.nickname == null || cfg.nickname.isBlank()) cfg.nickname = "Player";
                    if (cfg.ramGb < 2 || cfg.ramGb > 32) cfg.ramGb = 8;
                    if (cfg.javaPath == null || cfg.javaPath.isBlank()) cfg.javaPath = detectDefaultJava();
                    if (cfg.gameDir == null || cfg.gameDir.isBlank()) {
                        cfg.gameDir = APP_DIR.resolve("instances").resolve("axel-2.0.0").toString();
                    }
                    if (cfg.serverHost == null) cfg.serverHost = "";
                    if (cfg.serverPort <= 0 || cfg.serverPort > 65535) cfg.serverPort = 25565;
                    if (cfg.mrpackUrl == null) cfg.mrpackUrl = "";
                    if (cfg.resolution == null || cfg.resolution.isBlank()) cfg.resolution = "1280x720";
                    if (cfg.jvmArgs == null) cfg.jvmArgs = "";
                    return cfg;
                }
            }
        } catch (IOException ignored) {
        }
        LauncherConfig fresh = new LauncherConfig();
        fresh.save();
        return fresh;
    }

    public void save() {
        try {
            Files.createDirectories(APP_DIR);
            Files.writeString(CONFIG_PATH, GSON.toJson(this), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }
}
