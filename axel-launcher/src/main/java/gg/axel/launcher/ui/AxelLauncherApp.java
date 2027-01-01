package gg.axel.launcher.ui;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import gg.axel.launcher.core.CosmeticsService;
import gg.axel.launcher.core.GameLauncherService;
import gg.axel.launcher.core.LauncherConfig;
import gg.axel.launcher.core.ModCatalog;
import gg.axel.launcher.core.ServerPinger;
import gg.axel.launcher.core.SupabaseClient;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundImage;
import javafx.scene.layout.BackgroundPosition;
import javafx.scene.layout.BackgroundRepeat;
import javafx.scene.layout.BackgroundSize;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

import java.awt.Desktop;
import java.io.File;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class AxelLauncherApp extends Application {
    private double winW = 1120;
    private double winH = 680;
    private boolean maximized = false;
    private double restoreX, restoreY, restoreW, restoreH;

    private record GalleryShot(String resource, String title, String desc) {}

    private static final List<GalleryShot> SHOTS = List.of(
            new GalleryShot("/images/shot1.jpg", "Клан «Хмельные вершины» — ночной вид", "Горный городок клана под звёздным небом и сияющий фасад казино."),
            new GalleryShot("/images/shot2.jpg", "Казино клана «Хмельные вершины»", "Дневная панорама ущелья с сакурой, часовой башней и жилыми корпусами."),
            new GalleryShot("/images/shot3.jpg", "Главный холл казино", "Красная дорожка, тёплая деревянная отделка и вывеска CASINO."),
            new GalleryShot("/images/shot4.jpg", "Игровой зал MineVegas", "Слоты Jackpot, автоматы Plinko и светящиеся колонны клана."),
            new GalleryShot("/images/shot5.jpg", "У камина после вылета", "Колесо фортуны, уютный диван у огня и отдых после полётов и строек.")
    );

    private LauncherConfig config;
    private Stage stage;
    private SnowOverlay snowOverlay;
    private StackPane contentHost;
    private final Map<String, Button> navButtons = new HashMap<>();
    private final Map<String, Node> views = new HashMap<>();

    // Shared reactive controls
    private Label sidebarNickLabel;
    private Label sidebarAppBadge;
    private Canvas sidebarHeadCanvas;
    private BorderPane shellRef;
    private StackPane loginGateOverlay;
    private Circle serverDot;
    private Label serverStatusLabel;
    private Label homeServerValue;
    private Label toastLabel;
    private Slider homeRamSlider;
    private Label homeRamLabel;
    private HBox homeRamPills;
    private Slider settingsRamSlider;
    private Label settingsRamLabel;
    private CheckBox homeShaderCheck;
    private CheckBox settingsShaderCheck;
    private Runnable refreshModsListFn;
    private boolean syncingRam = false;
    private boolean syncingShader = false;
    private String activeCategory = "Все";
    private int galleryIdx = 0;

    private double dragOffsetX, dragOffsetY;

    @Override
    public void start(Stage primaryStage) {
        this.stage = primaryStage;
        this.config = LauncherConfig.load();

        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        winW = Math.min(1120, Math.max(920, screen.getWidth() - 48));
        winH = Math.min(680, Math.max(590, screen.getHeight() - 48));

        primaryStage.initStyle(StageStyle.UNDECORATED);
        primaryStage.setTitle("AXEL 2.0.0 Launcher • При поддержке Bust MC");
        try {
            primaryStage.getIcons().add(new Image(Objects.requireNonNull(getClass().getResourceAsStream("/images/icon.png"))));
        } catch (Exception ignored) {
        }

        BorderPane shell = new BorderPane();
        shell.getStyleClass().add("window-shell");
        shell.setMinSize(0, 0);
        shell.setPrefSize(winW, winH);

        shell.setTop(buildTitleBar());
        shell.setLeft(buildSidebar());

        contentHost = new StackPane();
        contentHost.setMinSize(0, 0);
        contentHost.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        contentHost.setPadding(new Insets(14, 18, 14, 18));
        shell.setCenter(contentHost);

        views.put("home", buildHomeView());
        views.put("cosmetics", buildCosmeticsView());
        views.put("gallery", buildGalleryView());
        views.put("mods", buildModsView());
        views.put("settings", buildSettingsView());

        snowOverlay = new SnowOverlay(56);
        snowOverlay.setSnowEnabled(config.snowEnabled);
        snowOverlay.setMouseTransparent(true);

        toastLabel = new Label();
        toastLabel.setStyle("-fx-background-color: #d5f483; -fx-text-fill: #121a0c; -fx-font-weight: 800; -fx-font-size: 12px; -fx-padding: 9 16 9 16; -fx-background-radius: 10;");
        toastLabel.setVisible(false);
        toastLabel.setMouseTransparent(true);
        StackPane.setAlignment(toastLabel, Pos.BOTTOM_CENTER);
        StackPane.setMargin(toastLabel, new Insets(0, 0, 18, 0));

        StackPane rootStack = new StackPane(shell, snowOverlay, toastLabel);
        rootStack.setMinSize(0, 0);
        rootStack.setPrefSize(winW, winH);
        this.shellRef = shell;

        loginGateOverlay = buildLoginGate();
        rootStack.getChildren().add(1, loginGateOverlay);
        updateLoginGateState();

        Scene scene = new Scene(rootStack, winW, winH);
        scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("/css/theme.css")).toExternalForm());

        primaryStage.setScene(scene);
        primaryStage.setWidth(winW);
        primaryStage.setHeight(winH);
        primaryStage.setX(screen.getMinX() + (screen.getWidth() - winW) / 2);
        primaryStage.setY(screen.getMinY() + (screen.getHeight() - winH) / 2);
        primaryStage.show();

        switchTab("home");
        refreshServerStatusAsync();
    }

    private VBox buildTitleBar() {
        HBox bar = new HBox(9);
        bar.getStyleClass().add("titlebar");
        bar.setPrefHeight(42);
        bar.setMinHeight(42);
        bar.setMaxHeight(42);
        bar.setAlignment(Pos.CENTER_LEFT);

        Label brandA = new Label("AX"); brandA.setStyle("-fx-text-fill: #f4f8f5; -fx-font-weight: 900; -fx-font-size: 13px;");
        Label brandE = new Label("E"); brandE.setStyle("-fx-text-fill: #c7ef70; -fx-font-weight: 900; -fx-font-size: 13px;");
        Label brandL = new Label("L"); brandL.setStyle("-fx-text-fill: #f4f8f5; -fx-font-weight: 900; -fx-font-size: 13px;");
        HBox miniLogo = new HBox(0, brandA, brandE, brandL);
        miniLogo.setAlignment(Pos.CENTER_LEFT);

        Label badge = new Label("❄ 2.0.0 • NEOFORGE 1.21.1 • 66 МОДОВ");
        badge.getStyleClass().add("title-badge");

        Label bustChip = new Label("⚡ При поддержке Bust MC");
        bustChip.getStyleClass().add("bust-badge");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button snowBtn = new Button(config.snowEnabled ? "❄ Снег" : "❄ Выкл");
        snowBtn.getStyleClass().add("snow-toggle");
        if (!config.snowEnabled) snowBtn.getStyleClass().add("snow-toggle-off");
        snowBtn.setOnAction(e -> {
            config.snowEnabled = !config.snowEnabled;
            config.save();
            snowOverlay.setSnowEnabled(config.snowEnabled);
            snowBtn.setText(config.snowEnabled ? "❄ Снег" : "❄ Выкл");
            snowBtn.getStyleClass().remove("snow-toggle-off");
            if (!config.snowEnabled) snowBtn.getStyleClass().add("snow-toggle-off");
            showToast(config.snowEnabled ? "Снег включён" : "Снег выключен");
        });

        Button minBtn = new Button("—");
        minBtn.getStyleClass().add("win-btn");
        minBtn.setOnAction(e -> stage.setIconified(true));

        Button maxBtn = new Button("□");
        maxBtn.getStyleClass().add("win-btn");
        maxBtn.setOnAction(e -> toggleMaximize());

        Button closeBtn = new Button("✕");
        closeBtn.getStyleClass().addAll("win-btn", "win-btn-close");
        closeBtn.setOnAction(e -> Platform.exit());

        bar.getChildren().addAll(miniLogo, badge, bustChip, spacer, snowBtn, minBtn, maxBtn, closeBtn);

        bar.setOnMousePressed(e -> { dragOffsetX = e.getSceneX(); dragOffsetY = e.getSceneY(); });
        bar.setOnMouseDragged(e -> {
            if (!maximized) {
                stage.setX(e.getScreenX() - dragOffsetX);
                stage.setY(e.getScreenY() - dragOffsetY);
            }
        });
        bar.setOnMouseClicked(e -> { if (e.getClickCount() == 2) toggleMaximize(); });

        Canvas icicles = WinterGraphics.createIcicleStrip(1920, 10);
        icicles.setManaged(false);
        StackPane icicleWrap = new StackPane(icicles);
        icicleWrap.setPrefHeight(0);
        icicleWrap.setMinHeight(0);
        icicleWrap.setMaxHeight(0);
        icicleWrap.setMouseTransparent(true);
        Rectangle icClip = new Rectangle();
        icClip.widthProperty().bind(bar.widthProperty());
        icClip.setHeight(11);
        icicleWrap.setClip(icClip);

        return new VBox(bar, icicleWrap);
    }

    private void toggleMaximize() {
        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        if (!maximized) {
            restoreX = stage.getX(); restoreY = stage.getY();
            restoreW = stage.getWidth(); restoreH = stage.getHeight();
            stage.setX(screen.getMinX()); stage.setY(screen.getMinY());
            stage.setWidth(screen.getWidth()); stage.setHeight(screen.getHeight());
            maximized = true;
        } else {
            stage.setX(restoreX); stage.setY(restoreY);
            stage.setWidth(restoreW); stage.setHeight(restoreH);
            maximized = false;
        }
    }

    private VBox buildSidebar() {
        VBox side = new VBox(9);
        side.getStyleClass().add("sidebar");
        side.setPrefWidth(220);
        side.setMinWidth(220);
        side.setMaxWidth(220);

        HBox brandRow = new HBox(0);
        Label b1 = new Label("AX"); b1.getStyleClass().add("brand-text");
        Label b2 = new Label("E"); b2.getStyleClass().add("brand-lime");
        Label b3 = new Label("L"); b3.getStyleClass().add("brand-text");
        brandRow.getChildren().addAll(b1, b2, b3);
        Label sub = new Label("MODRINTH-STYLE • WINTER 2.0.0");
        sub.getStyleClass().add("brand-sub");
        VBox brandBox = new VBox(1, brandRow, sub);

        sidebarHeadCanvas = new Canvas(34, 34);
        CosmeticsService.drawHeadIcon(sidebarHeadCanvas, CosmeticsService.loadSkinImage());
        StackPane avatar = new StackPane(sidebarHeadCanvas);
        avatar.setStyle("-fx-background-color: #0d1316; -fx-background-radius: 9; -fx-min-width: 34; -fx-min-height: 34; -fx-max-width: 34; -fx-max-height: 34;");

        sidebarNickLabel = new Label(config.nickname);
        sidebarNickLabel.setStyle("-fx-text-fill: #f2f7f4; -fx-font-weight: 800; -fx-font-size: 12.5px;");
        sidebarAppBadge = new Label(formatAppStatus(config.appStatus));
        sidebarAppBadge.setStyle("-fx-text-fill: #8da29c; -fx-font-size: 10px; -fx-font-weight: bold;");
        Button logoutMini = new Button("↪");
        logoutMini.setTooltip(new Tooltip("Выйти из профиля"));
        logoutMini.setStyle("-fx-background-color: transparent; -fx-text-fill: #8fa6ad; -fx-cursor: hand; -fx-padding: 2 5 2 5;");
        logoutMini.setOnAction(e -> {
            e.consume();
            config.loggedIn = false;
            config.save();
            updateLoginGateState();
            showToast("Выход из профиля выполнен");
        });
        Region pSp = new Region();
        HBox.setHgrow(pSp, Priority.ALWAYS);
        HBox profileCard = new HBox(8, avatar, new VBox(1, sidebarNickLabel, sidebarAppBadge), pSp, logoutMini);
        profileCard.getStyleClass().add("profile-card");
        profileCard.setAlignment(Pos.CENTER_LEFT);
        profileCard.setCursor(javafx.scene.Cursor.HAND);
        profileCard.setOnMouseClicked(e -> switchTab("cosmetics"));

        VBox navBox = new VBox(4,
                createNavBtn("home", "🏠  Главная"),
                createNavBtn("cosmetics", "🎨  Скин и плащ"),
                createNavBtn("gallery", "🏰  Хмельные вершины"),
                createNavBtn("mods", "🧩  Моды (66)"),
                createNavBtn("settings", "⚙  Настройки")
        );

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Canvas snowman = WinterGraphics.createSnowman(70, 78, true);
        StackPane snowmanWrap = new StackPane(snowman);

        // Partner Banner: При поддержке Bust MC
        VBox partner = new VBox(1);
        partner.getStyleClass().add("partner-banner");
        Label pTop = new Label("ПРИ ПОДДЕРЖКЕ");
        pTop.setStyle("-fx-text-fill: #98b8ad; -fx-font-size: 8.5px; -fx-font-weight: 900;");
        Label pMain = new Label("⚡ Bust MC");
        pMain.setStyle("-fx-text-fill: #d4f78b; -fx-font-size: 13px; -fx-font-weight: 900;");
        Label pOwner = new Label("Не принадлежит Mojang AB •\nВасильев Леонель Алексеевич");
        pOwner.setStyle("-fx-text-fill: #7f949b; -fx-font-size: 8.8px;");
        partner.getChildren().addAll(pTop, pMain, pOwner);

        serverDot = new Circle(4.2);
        serverDot.getStyleClass().add("dot-idle");
        serverStatusLabel = new Label("Проверка...");
        serverStatusLabel.setStyle("-fx-text-fill: #dce7e2; -fx-font-size: 11px; -fx-font-weight: 700;");
        HBox statusRow = new HBox(7, serverDot, serverStatusLabel);
        statusRow.setAlignment(Pos.CENTER_LEFT);
        statusRow.getStyleClass().add("profile-card");
        statusRow.setCursor(javafx.scene.Cursor.HAND);
        statusRow.setOnMouseClicked(e -> refreshServerStatusAsync());

        side.getChildren().addAll(brandBox, profileCard, navBox, spacer, snowmanWrap, partner, statusRow);
        return side;
    }

    private Button createNavBtn(String id, String text) {
        Button b = new Button(text);
        b.getStyleClass().add("nav-btn");
        b.setMaxWidth(Double.MAX_VALUE);
        b.setOnAction(e -> switchTab(id));
        navButtons.put(id, b);
        return b;
    }

    private void switchTab(String id) {
        Node next = views.get(id);
        if (next == null) return;
        if ("mods".equals(id) && refreshModsListFn != null) refreshModsListFn.run();
        navButtons.forEach((k, btn) -> {
            btn.getStyleClass().remove("nav-btn-active");
            if (k.equals(id)) btn.getStyleClass().add("nav-btn-active");
        });
        contentHost.getChildren().setAll(next);
        next.setOpacity(0);
        next.setTranslateY(12);
        FadeTransition ft = new FadeTransition(Duration.millis(210), next);
        ft.setFromValue(0);
        ft.setToValue(1);
        TranslateTransition tt = new TranslateTransition(Duration.millis(210), next);
        tt.setFromY(12);
        tt.setToY(0);
        new ParallelTransition(ft, tt).play();
    }

    private Background makeCoverBg(String resourcePath) {
        Image img = loadImage(resourcePath);
        BackgroundSize size = new BackgroundSize(BackgroundSize.AUTO, BackgroundSize.AUTO, false, false, false, true);
        return new Background(new BackgroundImage(img, BackgroundRepeat.NO_REPEAT, BackgroundRepeat.NO_REPEAT, BackgroundPosition.CENTER, size));
    }

    /* ---------------- HOME VIEW ---------------- */
    private Node buildHomeView() {
        StackPane hero = new StackPane();
        hero.setMinWidth(0);
        hero.setPrefHeight(274);
        hero.setMaxHeight(305);
        hero.setBackground(makeCoverBg("/images/shot1.jpg"));
        Rectangle heroClip = new Rectangle();
        heroClip.setArcWidth(28); heroClip.setArcHeight(28);
        heroClip.widthProperty().bind(hero.widthProperty());
        heroClip.heightProperty().bind(hero.heightProperty());
        hero.setClip(heroClip);

        Region overlay = new Region();
        overlay.setStyle("-fx-background-color: linear-gradient(to right, rgba(8,12,15,0.93) 0%, rgba(8,12,15,0.68) 54%, rgba(8,12,15,0.22) 100%);"
                + "-fx-border-color: rgba(188,232,255,0.24); -fx-border-radius: 14; -fx-border-width: 1;");

        VBox heroText = new VBox(9);
        heroText.setPadding(new Insets(20, 24, 18, 24));
        heroText.setAlignment(Pos.CENTER_LEFT);

        HBox chips = new HBox(7,
                makeChip("MC 1.21.1", "chip-ice"),
                makeChip("NeoForge 21.1.268", "chip"),
                makeChip("OPAC кланы", "chip-lime"),
                makeChip("Create Aeronautics", "chip-ice"),
                makeChip("✨ Sildur's Lite", "chip-lime")
        );

        Label h1a = new Label("ТВОЙ МИР."); h1a.getStyleClass().add("h1-hero");
        Label h1b = new Label("ТВОИ ПРАВИЛА."); h1b.getStyleClass().add("h1-accent");
        VBox titleStack = new VBox(-6, h1a, h1b);

        Label desc = new Label("Кланы через OPAC, летательные машины в Create Aeronautics и казино клана «Хмельные вершины».\nШейдер Sildur's Vibrant Lite уже вшит и включён по умолчанию. Регистрация со скином и плащом — на сайте.");
        desc.setStyle("-fx-text-fill: #d4e0dc; -fx-font-size: 12px;");
        desc.setWrapText(true);
        desc.setMaxWidth(640);

        Button playBtn = new Button("▶  ИГРАТЬ • AXEL 2.0.0");
        playBtn.getStyleClass().add("btn-play");
        playBtn.setPrefWidth(246); playBtn.setMinWidth(246); playBtn.setMaxWidth(246);

        Canvas snowCap = WinterGraphics.createButtonSnowCap(242);
        StackPane.setAlignment(snowCap, Pos.TOP_CENTER);
        StackPane.setMargin(snowCap, new Insets(-8, 0, 0, 0));

        Canvas btnIcicles = WinterGraphics.createIcicleStrip(212, 10);
        StackPane.setAlignment(btnIcicles, Pos.BOTTOM_CENTER);
        StackPane.setMargin(btnIcicles, new Insets(0, 0, -9, 0));

        StackPane playWrap = new StackPane(playBtn, snowCap, btnIcicles);
        playWrap.setPrefWidth(246); playWrap.setMaxWidth(246);
        playWrap.setPadding(new Insets(9, 0, 9, 0));

        Button repairBtn = new Button("↻ Проверить файлы");
        repairBtn.getStyleClass().add("btn-ghost");

        Button skinBtn = new Button("🎨 Скин и плащ");
        skinBtn.getStyleClass().add("btn-ghost");
        skinBtn.setOnAction(e -> switchTab("cosmetics"));

        HBox ctaRow = new HBox(10, playWrap, repairBtn, skinBtn);
        ctaRow.setAlignment(Pos.CENTER_LEFT);

        ProgressBar launchBar = new ProgressBar(0);
        launchBar.setPrefWidth(360);
        launchBar.setVisible(false);
        Label launchStatus = new Label("");
        launchStatus.setStyle("-fx-text-fill: #c7ef70; -fx-font-size: 11.5px; -fx-font-weight: 700;");
        HBox progRow = new HBox(10, launchBar, launchStatus);
        progRow.setAlignment(Pos.CENTER_LEFT);

        heroText.getChildren().addAll(chips, titleStack, desc, ctaRow, progRow);
        hero.getChildren().addAll(overlay, heroText);

        // RAM + SHADER CONTROL ROW (Modrinth-grade sleek bar)
        VBox ramCard = new VBox(7);
        ramCard.getStyleClass().add("glass-card");

        Label ramK = new Label("ОЗУ:");
        ramK.setStyle("-fx-text-fill: #8da8b0; -fx-font-size: 10.5px; -fx-font-weight: 900;");
        homeRamLabel = new Label();
        homeRamLabel.setStyle("-fx-text-fill: #c7ef70; -fx-font-size: 12px; -fx-font-weight: 900;");
        Region ramSp = new Region();
        HBox.setHgrow(ramSp, Priority.ALWAYS);

        homeRamPills = new HBox(5);
        for (int gb : new int[]{4, 6, 8, 10, 12}) {
            Button pill = new Button(gb + " ГБ");
            pill.getStyleClass().add("ram-pill");
            pill.setUserData(gb);
            pill.setOnAction(e -> setRamValue(gb, true));
            homeRamPills.getChildren().add(pill);
        }
        HBox ramTop = new HBox(8, ramK, homeRamLabel, ramSp, homeRamPills);
        ramTop.setAlignment(Pos.CENTER_LEFT);

        homeRamSlider = new Slider(2, 16, config.ramGb);
        homeRamSlider.setMajorTickUnit(2);
        homeRamSlider.setMinorTickCount(1);
        homeRamSlider.setSnapToTicks(true);
        homeRamSlider.valueProperty().addListener((o, a, b) -> {
            if (!syncingRam) setRamValue((int) Math.round(b.doubleValue()), false);
        });
        homeRamSlider.setOnMouseReleased(e -> { config.save(); showToast("ОЗУ: " + config.ramGb + " ГБ"); });

        homeShaderCheck = new CheckBox("✨ Шейдеры Sildur's Vibrant Lite (включены по умолчанию)");
        homeShaderCheck.setSelected(config.enableShaders);
        homeShaderCheck.setOnAction(e -> {
            if (!syncingShader) toggleShaders(homeShaderCheck.isSelected());
        });

        ramCard.getChildren().addAll(ramTop, homeRamSlider, homeShaderCheck);

        // Quick Folders Bar (Modrinth App convenience!)
        HBox quickFolders = new HBox(8);
        quickFolders.setAlignment(Pos.CENTER_LEFT);
        Label qfLbl = new Label("БЫСТРЫЙ ДОСТУП:");
        qfLbl.setStyle("-fx-text-fill: #7f97a1; -fx-font-size: 10px; -fx-font-weight: 900;");
        quickFolders.getChildren().addAll(
                qfLbl,
                folderPill("📁 Mods", "mods"),
                folderPill("✨ Shaders", "shaderpacks"),
                folderPill("⚙ Config", "config"),
                folderPill("📸 Скриншоты", "screenshots"),
                folderPill("📝 Logs", "logs")
        );

        TextArea logArea = new TextArea();
        logArea.setEditable(false);
        logArea.setWrapText(true);
        logArea.setPrefRowCount(4);
        logArea.setVisible(false);
        logArea.setManaged(false);

        Runnable runSync = () -> {
            config.save();
            playBtn.setDisable(true);
            repairBtn.setDisable(true);
            launchBar.setVisible(true);
            launchBar.setProgress(0.05);
            launchStatus.setText("Подготовка...");
            logArea.setVisible(true);
            logArea.setManaged(true);
            Task<GameLauncherService.LaunchReport> task = new Task<>() {
                @Override
                protected GameLauncherService.LaunchReport call() {
                    return GameLauncherService.prepareAndLaunch(config, (pct, msg) -> Platform.runLater(() -> {
                        launchBar.setProgress(pct);
                        launchStatus.setText(msg);
                    }));
                }
            };
            task.setOnSucceeded(ev -> {
                var rep = task.getValue();
                playBtn.setDisable(false);
                repairBtn.setDisable(false);
                launchStatus.setText(rep.summary());
                launchBar.setProgress(rep.success() ? 1.0 : 0.0);
                logArea.setText(rep.details());
                if (refreshModsListFn != null) refreshModsListFn.run();
                showToast(rep.summary());
            });
            task.setOnFailed(ev -> {
                playBtn.setDisable(false);
                repairBtn.setDisable(false);
                launchStatus.setText("Ошибка синхронизации");
                logArea.setText(String.valueOf(task.getException()));
            });
            new Thread(task, "axel-launch").start();
        };

        playBtn.setOnAction(e -> runSync.run());
        repairBtn.setOnAction(e -> runSync.run());

        // 3 compact bottom cards
        GridPane cards = new GridPane();
        cards.setHgap(11);
        cards.setMinWidth(0);

        homeServerValue = new Label("Не задан IP");
        homeServerValue.setStyle("-fx-text-fill: #f2f7f4; -fx-font-weight: 800; -fx-font-size: 13px;");
        Button copyIpBtn = new Button(config.serverHost.isBlank() ? "Настроить IP" : "Скопировать IP");
        copyIpBtn.getStyleClass().add("btn-ghost");
        copyIpBtn.setOnAction(e -> {
            if (config.serverHost.isBlank()) switchTab("settings");
            else {
                ClipboardContent cc = new ClipboardContent();
                cc.putString(config.serverHost + ":" + config.serverPort);
                Clipboard.getSystemClipboard().setContent(cc);
                showToast("IP скопирован!");
            }
        });
        VBox c1 = makeQuickCard("СЕРВЕР", homeServerValue, "Пинг проверяется по TCP", copyIpBtn, false);

        Label c2Val = new Label("Регистрация на сайте");
        c2Val.setStyle("-fx-text-fill: #c7ef70; -fx-font-weight: 900; -fx-font-size: 13px;");
        Button c2Btn = new Button("Открыть сайт ↗");
        c2Btn.getStyleClass().add("btn-primary");
        c2Btn.setOnAction(e -> openUri(config.siteUrl));
        VBox c2 = makeQuickCard("АККАУНТ И СКИН", c2Val, "Заявка 15 мин – 24 ч • скин/плащ", c2Btn, true);

        Label c3Val = new Label("Хмельные вершины");
        c3Val.setStyle("-fx-text-fill: #f2f7f4; -fx-font-weight: 800; -fx-font-size: 13px;");
        Button c3Btn = new Button("Смотреть фото");
        c3Btn.getStyleClass().add("btn-ghost");
        c3Btn.setOnAction(e -> switchTab("gallery"));
        VBox c3 = makeQuickCard("ГАЛЕРЕЯ КЛАНА", c3Val, "5 скринов городка и казино", c3Btn, false);

        for (int i = 0; i < 3; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(33.333); cc.setMinWidth(0);
            cards.getColumnConstraints().add(cc);
        }
        cards.add(c1, 0, 0); cards.add(c2, 1, 0); cards.add(c3, 2, 0);

        refreshRamUi();

        VBox content = new VBox(11, hero, ramCard, quickFolders, cards, logArea);
        content.setMinWidth(0);
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setMinSize(0, 0);
        return scroll;
    }

    private Button folderPill(String label, String subDir) {
        Button b = new Button(label);
        b.getStyleClass().add("folder-pill");
        b.setOnAction(e -> openFolder(Path.of(config.gameDir, subDir).toString()));
        return b;
    }

    private void toggleShaders(boolean enabled) {
        config.enableShaders = enabled;
        config.save();
        syncingShader = true;
        if (homeShaderCheck != null) homeShaderCheck.setSelected(enabled);
        if (settingsShaderCheck != null) settingsShaderCheck.setSelected(enabled);
        syncingShader = false;
        try {
            GameLauncherService.applyShaderSetting(config);
            showToast(enabled ? "✨ Sildur's Vibrant Lite включены" : "Шейдеры выключены");
        } catch (Exception ex) {
            showToast("Не удалось обновить iris.properties");
        }
    }

    private void setRamValue(int gb, boolean saveNow) {
        gb = Math.max(2, Math.min(16, gb));
        config.ramGb = gb;
        syncingRam = true;
        if (homeRamSlider != null) homeRamSlider.setValue(gb);
        if (settingsRamSlider != null) settingsRamSlider.setValue(gb);
        syncingRam = false;
        refreshRamUi();
        if (saveNow) { config.save(); showToast("ОЗУ: " + gb + " ГБ"); }
    }

    private String ramTip(int gb) {
        return gb < 4 ? "мало для 66 модов"
                : gb <= 6 ? "минимум (без шейдеров)"
                : gb <= 10 ? "идеально для AXEL + Sildur's"
                : "много (возможны паузы GC)";
    }

    private void refreshRamUi() {
        String txt = config.ramGb + " ГБ — " + ramTip(config.ramGb);
        if (homeRamLabel != null) homeRamLabel.setText(txt);
        if (settingsRamLabel != null) settingsRamLabel.setText(txt);
        if (homeRamPills != null) {
            for (Node n : homeRamPills.getChildren()) {
                int v = (int) n.getUserData();
                n.getStyleClass().remove("ram-pill-active");
                if (v == config.ramGb) n.getStyleClass().add("ram-pill-active");
            }
        }
    }

    private VBox makeQuickCard(String kicker, Label mainValue, String sub, Button action, boolean lime) {
        Label k = new Label(kicker);
        k.setStyle("-fx-text-fill: #8da8b0; -fx-font-size: 9.5px; -fx-font-weight: 900;");
        Label s = new Label(sub);
        s.getStyleClass().add("muted");
        s.setWrapText(true);
        Region sp = new Region();
        VBox.setVgrow(sp, Priority.ALWAYS);
        VBox box = new VBox(5, k, mainValue, s, sp, action);
        box.getStyleClass().add(lime ? "glass-card-lime" : "glass-card");
        box.setMinHeight(116);
        box.setMinWidth(0);
        return box;
    }

    /* ---------------- COSMETICS (SKIN & CAPE) VIEW ---------------- */
    private Node buildCosmeticsView() {
        VBox root = new VBox(12);
        Label title = new Label("Скин и плащ игрока");
        title.getStyleClass().add("h2-title");
        Label sub = new Label("Загрузи локальный PNG-скин (64×64 / 64×32) и плащ — синхронизируется с папкой ~/.axel-launcher/cosmetics/. Также скин можно загружать при регистрации на сайте.");
        sub.getStyleClass().add("muted");
        sub.setWrapText(true);

        HBox row = new HBox(14);

        // Skin card
        VBox skinCard = new VBox(10);
        skinCard.getStyleClass().add("glass-card");
        skinCard.setAlignment(Pos.TOP_CENTER);
        HBox.setHgrow(skinCard, Priority.ALWAYS);

        Label sTitle = new Label("Скин персонажа"); sTitle.getStyleClass().add("h3-title");
        Canvas skinCanvas = new Canvas(170, 260);
        StackPane skinStage = new StackPane(skinCanvas);
        skinStage.setStyle("-fx-background-color: #0d1215; -fx-background-radius: 12; -fx-border-color: rgba(188,232,255,0.18); -fx-border-radius: 12;");
        skinStage.setPadding(new Insets(12));

        CheckBox slimCheck = new CheckBox("Тонкие руки (Alex / Slim)");
        slimCheck.setSelected(config.slimSkin);

        Runnable redrawSkin = () -> CosmeticsService.drawSkinPreview(skinCanvas, CosmeticsService.loadSkinImage(), config.slimSkin);
        redrawSkin.run();

        slimCheck.setOnAction(e -> { config.slimSkin = slimCheck.isSelected(); config.save(); redrawSkin.run(); });

        Button upSkin = new Button("⬆ Загрузить скин (.png)");
        upSkin.getStyleClass().add("btn-primary");
        upSkin.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PNG Skin", "*.png"));
            File f = fc.showOpenDialog(stage);
            if (f != null) {
                try {
                    CosmeticsService.saveSkin(f.toPath());
                    redrawSkin.run();
                    showToast("Скин сохранён!");
                } catch (Exception ex) { showToast("Ошибка сохранения скина"); }
            }
        });
        Button rmSkin = new Button("Сбросить");
        rmSkin.getStyleClass().add("btn-ghost");
        rmSkin.setOnAction(e -> { CosmeticsService.removeSkin(); redrawSkin.run(); showToast("Скин сброшен"); });

        skinCard.getChildren().addAll(sTitle, skinStage, slimCheck, new HBox(8, upSkin, rmSkin) {{ setAlignment(Pos.CENTER); }});

        // Cape card
        VBox capeCard = new VBox(10);
        capeCard.getStyleClass().add("glass-card");
        capeCard.setAlignment(Pos.TOP_CENTER);
        HBox.setHgrow(capeCard, Priority.ALWAYS);

        Label cTitle = new Label("Плащ игрока"); cTitle.getStyleClass().add("h3-title");
        Canvas capeCanvas = new Canvas(170, 260);
        StackPane capeStage = new StackPane(capeCanvas);
        capeStage.setStyle("-fx-background-color: #0d1215; -fx-background-radius: 12; -fx-border-color: rgba(188,232,255,0.18); -fx-border-radius: 12;");
        capeStage.setPadding(new Insets(12));

        Label capeHint = new Label("Формат PNG 64×32 или HD 2:1");
        capeHint.getStyleClass().add("muted");

        Runnable redrawCape = () -> CosmeticsService.drawCapePreview(capeCanvas, CosmeticsService.loadCapeImage());
        redrawCape.run();

        Button upCape = new Button("⬆ Загрузить плащ (.png)");
        upCape.getStyleClass().add("btn-primary");
        upCape.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PNG Cape", "*.png"));
            File f = fc.showOpenDialog(stage);
            if (f != null) {
                try {
                    CosmeticsService.saveCape(f.toPath());
                    redrawCape.run();
                    showToast("Плащ сохранён!");
                } catch (Exception ex) { showToast("Ошибка сохранения плаща"); }
            }
        });
        Button rmCape = new Button("Сбросить");
        rmCape.getStyleClass().add("btn-ghost");
        rmCape.setOnAction(e -> { CosmeticsService.removeCape(); redrawCape.run(); showToast("Плащ сброшен"); });

        capeCard.getChildren().addAll(cTitle, capeStage, capeHint, new HBox(8, upCape, rmCape) {{ setAlignment(Pos.CENTER); }});

        row.getChildren().addAll(skinCard, capeCard);

        HBox footNote = new HBox(10);
        footNote.getStyleClass().add("glass-card-lime");
        footNote.setAlignment(Pos.CENTER_LEFT);
        Label fn = new Label("Единая регистрация и загрузка скинов/плащей также доступны в Личном кабинете на сайте AXEL.");
        fn.setStyle("-fx-text-fill: #dce8de; -fx-font-size: 12px;");
        Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);
        Button openSite = new Button("Открыть сайт ↗");
        openSite.getStyleClass().add("btn-primary");
        openSite.setOnAction(e -> openUri(config.siteUrl));
        footNote.getChildren().addAll(fn, sp, openSite);

        root.getChildren().addAll(title, sub, row, footNote);
        return root;
    }

    /* ---------------- GALLERY VIEW ---------------- */
    private Node buildGalleryView() {
        VBox root = new VBox(12);
        Label title = new Label("Клан «Хмельные вершины»");
        title.getStyleClass().add("h2-title");
        Label sub = new Label("Горный городок клана, казино с часовой башней, игровой зал MineVegas и уютный камин.");
        sub.getStyleClass().add("muted");

        StackPane stageBox = new StackPane();
        stageBox.setMinSize(0, 340);
        stageBox.setPrefHeight(365);
        VBox.setVgrow(stageBox, Priority.ALWAYS);
        Rectangle clip = new Rectangle();
        clip.setArcWidth(26); clip.setArcHeight(26);
        clip.widthProperty().bind(stageBox.widthProperty());
        clip.heightProperty().bind(stageBox.heightProperty());
        stageBox.setClip(clip);

        Label capTitle = new Label();
        capTitle.setStyle("-fx-text-fill: #ffffff; -fx-font-size: 15px; -fx-font-weight: 900;");
        Label capDesc = new Label();
        capDesc.setStyle("-fx-text-fill: #d0ddd8; -fx-font-size: 12px;");
        VBox capBox = new VBox(3, makeChip("🏰 Клан «Хмельные вершины»", "chip-lime"), capTitle, capDesc);
        capBox.setPadding(new Insets(14, 18, 14, 18));
        capBox.setAlignment(Pos.BOTTOM_LEFT);
        capBox.setStyle("-fx-background-color: linear-gradient(to top, rgba(6,10,12,0.88), transparent);");
        StackPane.setAlignment(capBox, Pos.BOTTOM_LEFT);

        Button prevBtn = new Button("‹");
        prevBtn.getStyleClass().add("btn-ghost");
        prevBtn.setStyle("-fx-font-size: 20px; -fx-padding: 5 13 5 13; -fx-background-radius: 999;");
        StackPane.setAlignment(prevBtn, Pos.CENTER_LEFT);
        StackPane.setMargin(prevBtn, new Insets(0, 0, 0, 12));

        Button nextBtn = new Button("›");
        nextBtn.getStyleClass().add("btn-ghost");
        nextBtn.setStyle("-fx-font-size: 20px; -fx-padding: 5 13 5 13; -fx-background-radius: 999;");
        StackPane.setAlignment(nextBtn, Pos.CENTER_RIGHT);
        StackPane.setMargin(nextBtn, new Insets(0, 12, 0, 0));

        stageBox.getChildren().addAll(capBox, prevBtn, nextBtn);

        HBox thumbs = new HBox(9);
        thumbs.setAlignment(Pos.CENTER);

        Runnable renderShot = () -> {
            GalleryShot s = SHOTS.get(galleryIdx);
            stageBox.setBackground(makeCoverBg(s.resource()));
            capTitle.setText(s.title());
            capDesc.setText(s.desc());
            FadeTransition ft = new FadeTransition(Duration.millis(220), stageBox);
            ft.setFromValue(0.65); ft.setToValue(1.0); ft.play();
            for (int i = 0; i < thumbs.getChildren().size(); i++) {
                Node n = thumbs.getChildren().get(i);
                n.setStyle(i == galleryIdx
                        ? "-fx-border-color: #c7ef70; -fx-border-width: 2; -fx-border-radius: 9; -fx-padding: 2; -fx-cursor: hand;"
                        : "-fx-border-color: rgba(255,255,255,0.16); -fx-border-width: 1; -fx-border-radius: 9; -fx-padding: 2; -fx-opacity: 0.72; -fx-cursor: hand;");
            }
        };

        for (int i = 0; i < SHOTS.size(); i++) {
            final int idx = i;
            Region thumb = new Region();
            thumb.setPrefSize(142, 80); thumb.setMinSize(110, 68);
            thumb.setBackground(makeCoverBg(SHOTS.get(i).resource()));
            Rectangle tc = new Rectangle(); tc.setArcWidth(12); tc.setArcHeight(12);
            tc.widthProperty().bind(thumb.widthProperty()); tc.heightProperty().bind(thumb.heightProperty());
            thumb.setClip(tc);
            StackPane tw = new StackPane(thumb);
            tw.setOnMouseClicked(e -> { galleryIdx = idx; renderShot.run(); });
            thumbs.getChildren().add(tw);
        }

        prevBtn.setOnAction(e -> { galleryIdx = (galleryIdx - 1 + SHOTS.size()) % SHOTS.size(); renderShot.run(); });
        nextBtn.setOnAction(e -> { galleryIdx = (galleryIdx + 1) % SHOTS.size(); renderShot.run(); });

        renderShot.run();
        root.getChildren().addAll(title, sub, stageBox, thumbs);
        return root;
    }

    /* ---------------- MODS VIEW (MODRINTH-STYLE) ---------------- */
    private Node buildModsView() {
        VBox root = new VBox(10);
        Label title = new Label("Состав сборки AXEL 2.0.0");
        title.getStyleClass().add("h2-title");

        TextField search = new TextField();
        search.getStyleClass().add("field-input");
        search.setPromptText("⌕  Поиск по названию, категории или .jar...");
        HBox.setHgrow(search, Priority.ALWAYS);

        Label countLbl = new Label();
        countLbl.setStyle("-fx-text-fill: #c7ef70; -fx-font-weight: 800; -fx-font-size: 12px;");

        HBox topRow = new HBox(10, search, countLbl);
        topRow.setAlignment(Pos.CENTER_LEFT);

        FlowPane catPane = new FlowPane(6, 6);
        GridPane listGrid = new GridPane();
        listGrid.setHgap(9); listGrid.setVgap(9);
        for (int c = 0; c < 3; c++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(33.333); cc.setMinWidth(0);
            listGrid.getColumnConstraints().add(cc);
        }

        ScrollPane scroll = new ScrollPane(listGrid);
        scroll.setFitToWidth(true);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        Runnable renderList = () -> {
            String q = search.getText() == null ? "" : search.getText().trim().toLowerCase();
            List<ModCatalog.ModEntry> filtered = ModCatalog.MODS.stream()
                    .filter(m -> activeCategory.equals("Все") || m.category().equals(activeCategory))
                    .filter(m -> q.isEmpty() || (m.name() + " " + m.version() + " " + m.category() + " " + m.file()).toLowerCase().contains(q))
                    .toList();
            long inst = GameLauncherService.countInstalledMods(config);
            countLbl.setText(filtered.size() + " / " + ModCatalog.MODS.size() + " • в /mods: " + inst);
            listGrid.getChildren().clear();
            for (int i = 0; i < filtered.size(); i++) {
                var m = filtered.get(i);
                boolean installed = GameLauncherService.isModInstalled(config, m.file());
                VBox card = new VBox(3);
                card.getStyleClass().add("mod-card");
                card.setMinWidth(0);
                HBox top = new HBox(5);
                Label name = new Label("❄ " + m.name());
                name.setStyle("-fx-text-fill: #eef4f1; -fx-font-weight: 800; -fx-font-size: 11.5px;");
                name.setMinWidth(0);
                Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);
                Label ver = new Label(m.version());
                ver.setStyle("-fx-text-fill: #8da29c; -fx-font-size: 10px;");
                top.getChildren().addAll(name, sp, ver);

                HBox bot = new HBox(6);
                bot.setAlignment(Pos.CENTER_LEFT);
                Label cat = new Label(m.category());
                cat.setStyle("-fx-text-fill: #c7ef70; -fx-font-size: 10px;");
                Region sp2 = new Region(); HBox.setHgrow(sp2, Priority.ALWAYS);
                Label status = new Label(installed ? "✓ В /mods" : "В .mrpack");
                status.getStyleClass().add(installed ? "chip-ok" : "chip-wait");
                bot.getChildren().addAll(cat, sp2, status);

                card.getChildren().addAll(top, bot);
                Tooltip.install(card, new Tooltip(m.file()));
                listGrid.add(card, i % 3, i / 3);
            }
        };
        refreshModsListFn = renderList;

        for (String cat : ModCatalog.CATEGORIES) {
            long cnt = cat.equals("Все") ? ModCatalog.MODS.size()
                    : ModCatalog.MODS.stream().filter(m -> m.category().equals(cat)).count();
            Button b = new Button(cat + " (" + cnt + ")");
            b.getStyleClass().add("cat-btn");
            if (cat.equals(activeCategory)) b.getStyleClass().add("cat-btn-active");
            b.setOnAction(e -> {
                activeCategory = cat;
                for (Node n : catPane.getChildren()) n.getStyleClass().remove("cat-btn-active");
                b.getStyleClass().add("cat-btn-active");
                renderList.run();
            });
            catPane.getChildren().add(b);
        }

        search.textProperty().addListener((obs, o, n) -> renderList.run());
        renderList.run();

        root.getChildren().addAll(title, topRow, catPane, scroll);
        return root;
    }

    /* ---------------- SETTINGS VIEW ---------------- */
    private Node buildSettingsView() {
        VBox page = new VBox(12);
        Label title = new Label("Настройки лаунчера");
        title.getStyleClass().add("h2-title");
        Label sub = new Label("Конфиг: " + LauncherConfig.CONFIG_PATH);
        sub.getStyleClass().add("muted");

        VBox grid = new VBox(11);
        grid.getStyleClass().add("glass-card");

        TextField nickField = new TextField(config.nickname);
        nickField.getStyleClass().add("field-input");

        settingsRamLabel = new Label();
        settingsRamLabel.setStyle("-fx-text-fill: #c7ef70; -fx-font-weight: 900; -fx-font-size: 12.5px;");
        settingsRamSlider = new Slider(2, 16, config.ramGb);
        settingsRamSlider.setMajorTickUnit(2); settingsRamSlider.setMinorTickCount(1); settingsRamSlider.setSnapToTicks(true);
        settingsRamSlider.valueProperty().addListener((o, a, b) -> {
            if (!syncingRam) setRamValue((int) Math.round(b.doubleValue()), false);
        });
        refreshRamUi();

        settingsShaderCheck = new CheckBox("✨ Включать шейдер Sildur's Vibrant Lite (iris.properties)");
        settingsShaderCheck.setSelected(config.enableShaders);
        settingsShaderCheck.setOnAction(e -> {
            if (!syncingShader) toggleShaders(settingsShaderCheck.isSelected());
        });

        TextField javaField = new TextField(config.javaPath);
        javaField.getStyleClass().add("field-input");
        HBox.setHgrow(javaField, Priority.ALWAYS);
        Button javaBrowse = new Button("Выбрать...");
        javaBrowse.getStyleClass().add("btn-ghost");
        javaBrowse.setOnAction(e -> {
            FileChooser fc = new FileChooser(); fc.setTitle("Укажи java.exe (Java 21)");
            File f = fc.showOpenDialog(stage); if (f != null) javaField.setText(f.getAbsolutePath());
        });

        TextField dirField = new TextField(config.gameDir);
        dirField.getStyleClass().add("field-input");
        HBox.setHgrow(dirField, Priority.ALWAYS);
        Button dirBrowse = new Button("Обзор...");
        dirBrowse.getStyleClass().add("btn-ghost");
        dirBrowse.setOnAction(e -> {
            DirectoryChooser dc = new DirectoryChooser(); dc.setTitle("Папка инстанса AXEL");
            File f = dc.showDialog(stage); if (f != null) dirField.setText(f.getAbsolutePath());
        });
        Button openDirBtn = new Button("Открыть");
        openDirBtn.getStyleClass().add("btn-ghost");
        openDirBtn.setOnAction(e -> openFolder(dirField.getText()));

        TextField hostField = new TextField(config.serverHost);
        hostField.getStyleClass().add("field-input"); hostField.setPromptText("play.example.ru");
        HBox.setHgrow(hostField, Priority.ALWAYS);
        TextField portField = new TextField(String.valueOf(config.serverPort));
        portField.getStyleClass().add("field-input"); portField.setPrefWidth(90);

        TextField siteField = new TextField(config.siteUrl);
        siteField.getStyleClass().add("field-input"); siteField.setPromptText("https://your-axel-site.ru");

        TextField sbUrlField = new TextField(config.supabaseUrl);
        sbUrlField.getStyleClass().add("field-input"); sbUrlField.setPromptText("https://xxxx.supabase.co");
        TextField sbKeyField = new TextField(config.supabaseAnonKey);
        sbKeyField.getStyleClass().add("field-input"); sbKeyField.setPromptText("Публичный anon / publishable ключ");

        TextField mrpackField = new TextField(config.mrpackUrl);
        mrpackField.getStyleClass().add("field-input");
        mrpackField.setPromptText("Оставь пустым — используется встроенный Axel 2.0.0.mrpack");

        ComboBox<String> resBox = new ComboBox<>();
        resBox.getItems().addAll("1280x720", "1600x900", "1920x1080", "2560x1440");
        resBox.setValue(config.resolution);
        CheckBox fsCheck = new CheckBox("Полный экран");
        fsCheck.setSelected(config.fullscreen);

        TextField jvmField = new TextField(config.jvmArgs);
        jvmField.getStyleClass().add("field-input");

        Button saveBtn = new Button("💾  Сохранить настройки");
        saveBtn.getStyleClass().add("btn-primary");
        saveBtn.setOnAction(e -> {
            config.nickname = nickField.getText().trim().isEmpty() ? "Player" : nickField.getText().trim();
            config.ramGb = (int) Math.round(settingsRamSlider.getValue());
            config.javaPath = javaField.getText().trim();
            config.gameDir = dirField.getText().trim();
            config.serverHost = hostField.getText().trim();
            try {
                int p = Integer.parseInt(portField.getText().trim());
                if (p > 0 && p <= 65535) config.serverPort = p;
            } catch (NumberFormatException ignored) {}
            config.siteUrl = siteField.getText().trim();
            config.supabaseUrl = sbUrlField.getText().trim();
            config.supabaseAnonKey = sbKeyField.getText().trim();
            config.mrpackUrl = mrpackField.getText().trim();
            config.resolution = resBox.getValue();
            config.fullscreen = fsCheck.isSelected();
            config.jvmArgs = jvmField.getText().trim();
            config.save();
            syncNicknameUi();
            refreshRamUi();
            refreshServerStatusAsync();
            showToast("Настройки сохранены!");
        });

        Label ramCaption = new Label("Оперативная память (ОЗУ):");
        ramCaption.setStyle("-fx-text-fill: #d6e2de; -fx-font-weight: 700; -fx-font-size: 12px;");
        HBox ramHead = new HBox(10, ramCaption, settingsRamLabel);
        ramHead.setAlignment(Pos.CENTER_LEFT);

        grid.getChildren().addAll(
                labeled("Ник игрока", nickField, false),
                ramHead, settingsRamSlider, settingsShaderCheck,
                labeled("Путь к Java 21", new HBox(8, javaField, javaBrowse), false),
                labeled("Папка сборки (инстанс)", new HBox(8, dirField, dirBrowse, openDirBtn), false),
                labeled("Адрес сервера (IP : порт)", new HBox(8, hostField, portField), false),
                labeled("Адрес сайта AXEL (для регистрации)", siteField, false),
                labeled("Supabase URL (для облачного входа)", sbUrlField, false),
                labeled("Supabase Anon Key (публичный ключ)", sbKeyField, false),
                labeled("Свой URL на .mrpack (необязательно)", mrpackField, false),
                labeled("Разрешение окна игры", new HBox(16, resBox, fsCheck) {{ setAlignment(Pos.CENTER_LEFT); }}, false),
                labeled("Дополнительные JVM-аргументы", jvmField, false),
                saveBtn
        );

        ScrollPane scroll = new ScrollPane(grid);
        scroll.setFitToWidth(true);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        page.getChildren().addAll(title, sub, scroll);
        return page;
    }

    /* ---------------- HELPERS ---------------- */
    private VBox labeled(String labelText, Node control, boolean grow) {
        Label l = new Label(labelText);
        l.setStyle("-fx-text-fill: #d6e2de; -fx-font-weight: 700; -fx-font-size: 11.5px;");
        VBox box = new VBox(4, l, control);
        if (grow) HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private Label makeChip(String text, String extraClass) {
        Label l = new Label(text);
        l.getStyleClass().add("chip");
        if (!"chip".equals(extraClass)) l.getStyleClass().add(extraClass);
        return l;
    }

    private Image loadImage(String resourcePath) {
        return new Image(Objects.requireNonNull(getClass().getResourceAsStream(resourcePath)));
    }

    private String firstLetter(String nick) {
        return (nick == null || nick.isBlank()) ? "A" : nick.substring(0, 1).toUpperCase();
    }

    /* ---------------- LOGIN GATE (REQUIRED AFTER SITE REGISTRATION) ---------------- */
    private StackPane buildLoginGate() {
        StackPane gate = new StackPane();
        gate.setBackground(makeCoverBg("/images/shot1.jpg"));
        Region shade = new Region();
        shade.setStyle("-fx-background-color: rgba(7,11,14,0.84);");

        VBox card = new VBox(11);
        card.setMaxWidth(450);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(26, 28, 24, 28));
        card.setStyle("-fx-background-color: rgba(15,22,26,0.94); -fx-background-radius: 18; -fx-border-color: rgba(188,232,255,0.28); -fx-border-radius: 18;");

        HBox head = new HBox(10);
        head.setAlignment(Pos.CENTER_LEFT);
        Label l1 = new Label("AX"); l1.getStyleClass().add("brand-text");
        Label l2 = new Label("E"); l2.getStyleClass().add("brand-lime");
        Label l3 = new Label("L"); l3.getStyleClass().add("brand-text");
        Label bust = new Label("⚡ При поддержке Bust MC"); bust.getStyleClass().add("bust-badge");
        Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);
        head.getChildren().addAll(new HBox(0, l1, l2, l3), sp, bust);

        Label title = new Label("Вход в профиль AXEL");
        title.getStyleClass().add("h2-title");
        Label sub = new Label("После регистрации на сайте войди здесь в свой профиль (или импортируй файл axel-account.json — скин, плащ и статус заявки подтянутся автоматически!).");
        sub.getStyleClass().add("muted");
        sub.setWrapText(true);

        TextField nickInp = new TextField(config.nickname.equals("Player") ? "" : config.nickname);
        nickInp.getStyleClass().add("field-input");
        nickInp.setPromptText("Твой ник на сайте (например, Leplay)");

        TextField emailInp = new TextField(config.accountEmail);
        emailInp.getStyleClass().add("field-input");
        emailInp.setPromptText("Email аккаунта Supabase");

        javafx.scene.control.PasswordField passInp = new javafx.scene.control.PasswordField();
        passInp.getStyleClass().add("field-input");
        passInp.setPromptText("Пароль (для облачного входа Supabase)");

        Label errLbl = new Label();
        errLbl.setStyle("-fx-text-fill: #f09582; -fx-font-size: 11.5px; -fx-font-weight: 700;");
        errLbl.setWrapText(true);

        Button loginBtn = new Button(SupabaseClient.isConfigured(config) ? "☁  Войти через Supabase" : "→  Войти в профиль и открыть лаунчер");
        loginBtn.getStyleClass().add("btn-play");
        loginBtn.setMaxWidth(Double.MAX_VALUE);
        loginBtn.setOnAction(e -> {
            String nick = nickInp.getText().trim();
            String email = emailInp.getText().trim();
            String pass = passInp.getText();
            if (SupabaseClient.isConfigured(config) && !email.isBlank() && !pass.isBlank()) {
                loginBtn.setDisable(true);
                errLbl.setText("Проверяем аккаунт в Supabase...");
                Task<SupabaseClient.CloudProfile> task = new Task<>() {
                    @Override
                    protected SupabaseClient.CloudProfile call() throws Exception {
                        return SupabaseClient.signIn(config, email, pass);
                    }
                };
                task.setOnSucceeded(ev -> {
                    loginBtn.setDisable(false);
                    var cp = task.getValue();
                    config.nickname = cp.username();
                    config.accountEmail = cp.email();
                    config.slimSkin = cp.slimSkin();
                    config.appStatus = cp.appStatus();
                    config.loggedIn = true;
                    config.save();
                    syncNicknameUi();
                    updateLoginGateState();
                    showToast("Облачный вход выполнен: " + cp.username() + " (" + formatAppStatus(cp.appStatus()) + ")");
                });
                task.setOnFailed(ev -> {
                    loginBtn.setDisable(false);
                    errLbl.setText(task.getException() != null ? task.getException().getMessage() : "Ошибка входа");
                });
                new Thread(task, "axel-sb-login").start();
                return;
            }
            if (nick.length() < 2) {
                errLbl.setText("Введи игровой ник (от 2 символов) или Email + пароль для Supabase.");
                return;
            }
            config.nickname = nick;
            config.accountEmail = email;
            config.loggedIn = true;
            config.save();
            syncNicknameUi();
            updateLoginGateState();
            showToast("Добро пожаловать, " + nick + "!");
        });

        Button importBtn = new Button("🔑 Импортировать axel-account.json с сайта");
        importBtn.getStyleClass().add("btn-ghost");
        importBtn.setMaxWidth(Double.MAX_VALUE);
        importBtn.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("Выбери axel-account-*.json, скачанный с сайта");
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("AXEL Account JSON", "*.json"));
            File f = fc.showOpenDialog(stage);
            if (f == null) return;
            try {
                String raw = Files.readString(f.toPath(), StandardCharsets.UTF_8);
                JsonObject obj = JsonParser.parseString(raw).getAsJsonObject();
                if (!obj.has("name")) throw new IllegalArgumentException("Неверный файл профиля.");
                config.nickname = obj.get("name").getAsString().trim();
                config.accountEmail = obj.has("email") ? obj.get("email").getAsString().trim() : "";
                config.slimSkin = obj.has("slim") && obj.get("slim").getAsBoolean();
                config.appStatus = obj.has("appStatus") ? obj.get("appStatus").getAsString() : "none";
                if (obj.has("skin") && !obj.get("skin").getAsString().isBlank()) {
                    CosmeticsService.saveDataUrlPng(obj.get("skin").getAsString(), CosmeticsService.SKIN_PATH);
                }
                if (obj.has("cape") && !obj.get("cape").getAsString().isBlank()) {
                    CosmeticsService.saveDataUrlPng(obj.get("cape").getAsString(), CosmeticsService.CAPE_PATH);
                }
                config.loggedIn = true;
                config.save();
                syncNicknameUi();
                updateLoginGateState();
                showToast("Профиль " + config.nickname + " импортирован! (" + formatAppStatus(config.appStatus) + ")");
            } catch (Exception ex) {
                errLbl.setText("Не удалось прочитать файл профиля: " + ex.getMessage());
            }
        });

        Button siteBtn = new Button("Нет аккаунта? Зарегистрироваться на сайте ↗");
        siteBtn.getStyleClass().add("btn-ghost");
        siteBtn.setMaxWidth(Double.MAX_VALUE);
        siteBtn.setOnAction(e -> openUri(config.siteUrl));

        Label legal = new Label("Проект не принадлежит Mojang AB • Владелец: Васильев Леонель Алексеевич");
        legal.setStyle("-fx-text-fill: #7f949b; -fx-font-size: 10px;");
        legal.setWrapText(true);

        Button closeGate = new Button("✕ Закрыть");
        closeGate.getStyleClass().add("win-btn");
        closeGate.setOnAction(e -> Platform.exit());
        StackPane.setAlignment(closeGate, Pos.TOP_RIGHT);
        StackPane.setMargin(closeGate, new Insets(12, 14, 0, 0));

        card.getChildren().addAll(
                head, title, sub,
                labeled("Ник Minecraft", nickInp, false),
                labeled("Email аккаунта", emailInp, false),
                labeled("Пароль (для входа через Supabase)", passInp, false),
                errLbl, loginBtn, importBtn, siteBtn, legal
        );

        gate.getChildren().addAll(shade, card, closeGate);
        gate.setOnMousePressed(e -> { dragOffsetX = e.getSceneX(); dragOffsetY = e.getSceneY(); });
        gate.setOnMouseDragged(e -> {
            if (!maximized) {
                stage.setX(e.getScreenX() - dragOffsetX);
                stage.setY(e.getScreenY() - dragOffsetY);
            }
        });
        return gate;
    }

    private void updateLoginGateState() {
        boolean show = !config.loggedIn;
        if (loginGateOverlay != null) {
            loginGateOverlay.setVisible(show);
            loginGateOverlay.setManaged(show);
        }
        if (shellRef != null) {
            shellRef.setVisible(!show);
        }
        syncNicknameUi();
    }

    private String formatAppStatus(String st) {
        if ("approved".equalsIgnoreCase(st)) return "✓ Заявка одобрена";
        if ("pending".equalsIgnoreCase(st)) return "⏱ На рассмотрении";
        if ("rejected".equalsIgnoreCase(st)) return "✕ Заявка отклонена";
        return "Профиль и скин →";
    }

    private void syncNicknameUi() {
        if (sidebarNickLabel != null) sidebarNickLabel.setText(config.nickname);
        if (sidebarAppBadge != null) sidebarAppBadge.setText(formatAppStatus(config.appStatus));
        if (sidebarHeadCanvas != null) CosmeticsService.drawHeadIcon(sidebarHeadCanvas, CosmeticsService.loadSkinImage());
    }

    private void refreshServerStatusAsync() {
        serverStatusLabel.setText("Пингуем...");
        serverDot.getStyleClass().setAll("dot-idle");
        Task<ServerPinger.PingResult> task = new Task<>() {
            @Override
            protected ServerPinger.PingResult call() {
                return ServerPinger.ping(config.serverHost, config.serverPort);
            }
        };
        task.setOnSucceeded(e -> {
            var r = task.getValue();
            serverStatusLabel.setText(r.label());
            if (homeServerValue != null) {
                homeServerValue.setText(config.serverHost.isBlank() ? "Не задан IP" : r.label());
            }
            serverDot.getStyleClass().setAll(switch (r.state()) {
                case ONLINE -> "dot-online";
                case OFFLINE -> "dot-offline";
                case NOT_SET -> "dot-idle";
            });
        });
        new Thread(task, "axel-ping").start();
    }

    private void showToast(String msg) {
        toastLabel.setText(msg);
        toastLabel.setVisible(true);
        toastLabel.setOpacity(1);
        FadeTransition ft = new FadeTransition(Duration.millis(2300), toastLabel);
        ft.setDelay(Duration.millis(1100));
        ft.setFromValue(1); ft.setToValue(0);
        ft.setOnFinished(e -> toastLabel.setVisible(false));
        ft.play();
    }

    private void openUri(String uri) {
        if (uri == null || uri.isBlank()) {
            showToast("Укажи адрес сайта AXEL в Настройках");
            switchTab("settings");
            return;
        }
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(URI.create(uri));
            }
        } catch (Exception ignored) {
            showToast("Не удалось открыть ссылку");
        }
    }

    private void openFolder(String dir) {
        try {
            Path p = Path.of(dir);
            Files.createDirectories(p);
            if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(p.toFile());
        } catch (Exception e) {
            showToast("Не удалось открыть папку");
        }
    }
}
