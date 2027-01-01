package gg.axel.launcher.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

public final class SupabaseClient {
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(12))
            .build();

    public record CloudProfile(String userId, String username, String email, boolean slimSkin,
                               String skinUrl, String capeUrl, String appStatus, String accessToken) {}

    public static boolean isConfigured(LauncherConfig cfg) {
        return cfg.supabaseUrl != null && !cfg.supabaseUrl.isBlank()
                && cfg.supabaseAnonKey != null && !cfg.supabaseAnonKey.isBlank();
    }

    public static CloudProfile signIn(LauncherConfig cfg, String email, String password) throws Exception {
        String baseUrl = cfg.supabaseUrl.trim().replaceAll("/+$", "");
        String anonKey = cfg.supabaseAnonKey.trim();

        JsonObject body = new JsonObject();
        body.addProperty("email", email.trim());
        body.addProperty("password", password);

        HttpRequest authReq = HttpRequest.newBuilder(URI.create(baseUrl + "/auth/v1/token?grant_type=password"))
                .timeout(Duration.ofSeconds(15))
                .header("apikey", anonKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> authResp = HTTP.send(authReq, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (authResp.statusCode() < 200 || authResp.statusCode() >= 300) {
            throw new IllegalStateException("Неверный email или пароль (HTTP " + authResp.statusCode() + ")");
        }

        JsonObject authJson = JsonParser.parseString(authResp.body()).getAsJsonObject();
        String token = authJson.get("access_token").getAsString();
        String userId = authJson.getAsJsonObject("user").get("id").getAsString();

        // Fetch profile row
        String profUrl = baseUrl + "/rest/v1/profiles?id=eq." + enc(userId) + "&select=username,email,slim_skin,skin_url,cape_url";
        HttpResponse<String> profResp = HTTP.send(HttpRequest.newBuilder(URI.create(profUrl))
                .header("apikey", anonKey)
                .header("Authorization", "Bearer " + token)
                .GET().build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        String username = email.split("@")[0];
        boolean slim = false;
        String skinUrl = "", capeUrl = "";
        if (profResp.statusCode() == 200) {
            JsonArray arr = JsonParser.parseString(profResp.body()).getAsJsonArray();
            if (!arr.isEmpty()) {
                JsonObject p = arr.get(0).getAsJsonObject();
                if (p.has("username") && !p.get("username").isJsonNull()) username = p.get("username").getAsString();
                if (p.has("slim_skin") && !p.get("slim_skin").isJsonNull()) slim = p.get("slim_skin").getAsBoolean();
                if (p.has("skin_url") && !p.get("skin_url").isJsonNull()) skinUrl = p.get("skin_url").getAsString();
                if (p.has("cape_url") && !p.get("cape_url").isJsonNull()) capeUrl = p.get("cape_url").getAsString();
            }
        }

        // Fetch application status
        String appStatus = "none";
        String appUrl = baseUrl + "/rest/v1/applications?user_id=eq." + enc(userId) + "&select=status";
        HttpResponse<String> appResp = HTTP.send(HttpRequest.newBuilder(URI.create(appUrl))
                .header("apikey", anonKey)
                .header("Authorization", "Bearer " + token)
                .GET().build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (appResp.statusCode() == 200) {
            JsonArray arr = JsonParser.parseString(appResp.body()).getAsJsonArray();
            if (!arr.isEmpty()) {
                JsonObject a = arr.get(0).getAsJsonObject();
                if (a.has("status") && !a.get("status").isJsonNull()) appStatus = a.get("status").getAsString();
            }
        }

        // Download skin & cape PNGs straight into ~/.axel-launcher/cosmetics/
        Files.createDirectories(LauncherConfig.COSMETICS_DIR);
        if (!skinUrl.isBlank()) downloadPng(skinUrl, CosmeticsService.SKIN_PATH);
        if (!capeUrl.isBlank()) downloadPng(capeUrl, CosmeticsService.CAPE_PATH);

        return new CloudProfile(userId, username, email.trim(), slim, skinUrl, capeUrl, appStatus, token);
    }

    private static void downloadPng(String url, Path target) {
        try {
            HttpResponse<Path> resp = HTTP.send(HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(15))
                    .GET().build(), HttpResponse.BodyHandlers.ofFile(target));
            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                Files.deleteIfExists(target);
            }
        } catch (Exception ignored) {
        }
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    private SupabaseClient() {}
}
