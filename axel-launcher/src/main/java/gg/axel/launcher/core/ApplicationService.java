package gg.axel.launcher.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ApplicationService {
    public static final String SUPPORT_EMAIL = "leonelvasilev@gmail.com";
    private static final String ENDPOINT = "https://formsubmit.co/ajax/" + SUPPORT_EMAIL;
    private static final Path HISTORY_FILE = LauncherConfig.APP_DIR.resolve("applications.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    public static class ApplicationRecord {
        public String id;
        public String createdAt;
        public String nickname;
        public String age;
        public String contact;
        public String clanPlan;
        public String about;
        public boolean emailed;
    }

    public record SubmitOutcome(ApplicationRecord record, boolean emailed, String mailtoUrl) {}

    public static List<ApplicationRecord> loadHistory() {
        try {
            if (Files.exists(HISTORY_FILE)) {
                Type type = new TypeToken<List<ApplicationRecord>>() {}.getType();
                List<ApplicationRecord> list = GSON.fromJson(Files.readString(HISTORY_FILE, StandardCharsets.UTF_8), type);
                if (list != null) return list;
            }
        } catch (IOException ignored) {
        }
        return new ArrayList<>();
    }

    private static void saveHistory(List<ApplicationRecord> list) {
        try {
            Files.createDirectories(LauncherConfig.APP_DIR);
            Files.writeString(HISTORY_FILE, GSON.toJson(list), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    public static SubmitOutcome submit(String nick, String age, String contact, String clanPlan, String about) {
        ApplicationRecord rec = new ApplicationRecord();
        rec.id = "APP-" + Long.toString(System.currentTimeMillis(), 36).toUpperCase().substring(Math.max(0, Long.toString(System.currentTimeMillis(), 36).length() - 5));
        rec.createdAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"));
        rec.nickname = nick;
        rec.age = age;
        rec.contact = contact;
        rec.clanPlan = clanPlan;
        rec.about = about;

        Map<String, String> payload = new LinkedHashMap<>();
        payload.put("_subject", "[AXEL Заявка] " + nick + " (#" + rec.id + ")");
        payload.put("_template", "table");
        payload.put("_captcha", "false");
        payload.put("ID", rec.id);
        payload.put("Ник_Minecraft", nick);
        payload.put("Возраст", age);
        payload.put("Контакт", contact);
        payload.put("Клан_или_планы", clanPlan);
        payload.put("О_себе", about);
        payload.put("Дата", rec.createdAt);
        if (contact.contains("@") && contact.contains(".")) {
            payload.put("_replyto", contact);
        }

        boolean ok = false;
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(ENDPOINT))
                    .timeout(Duration.ofSeconds(12))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(payload), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            ok = resp.statusCode() >= 200 && resp.statusCode() < 300;
        } catch (Exception ignored) {
            ok = false;
        }

        rec.emailed = ok;
        List<ApplicationRecord> history = loadHistory();
        history.add(0, rec);
        saveHistory(history);

        String subject = "[AXEL Заявка] " + nick + " (#" + rec.id + ")";
        String body = "Ник: " + nick + "\nВозраст: " + age + "\nКонтакт: " + contact
                + "\nКлан / планы: " + clanPlan + "\n\nО себе:\n" + about
                + "\n\n— Отправлено из AXEL Launcher 2.0.0";
        String mailto = "mailto:" + SUPPORT_EMAIL
                + "?subject=" + URLEncoder.encode(subject, StandardCharsets.UTF_8).replace("+", "%20")
                + "&body=" + URLEncoder.encode(body, StandardCharsets.UTF_8).replace("+", "%20");
        return new SubmitOutcome(rec, ok, mailto);
    }

    private ApplicationService() {}
}
