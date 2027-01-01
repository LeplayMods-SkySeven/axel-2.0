package gg.axel.launcher.core;

import java.util.List;

public final class ModCatalog {
    public record ModEntry(String name, String version, String category, String file) {}

    public static final List<String> CATEGORIES = List.of(
            "Все",
            "Create и небо",
            "Кланы и мир",
            "Транспорт и война",
            "Казино и экономика",
            "Еда и уют",
            "Оптимизация",
            "Утилиты и ядро"
    );

    public static final List<ModEntry> MODS = List.of(
            new ModEntry("1 to 1 Nether", "0.1", "Кланы и мир", "1-to-1-nether-0.1.jar"),
            new ModEntry("AllTheLeaks", "2.0.0", "Оптимизация", "alltheleaks-2.0.0-1.21.1-neoforge.jar"),
            new ModEntry("Architectury API", "13.0.12", "Утилиты и ядро", "architectury-13.0.12-neoforge.jar"),
            new ModEntry("Brewin' And Chewin'", "4.5.0", "Еда и уют", "BrewinAndChewin-neoforge-4.5.0+1.21.1.jar"),
            new ModEntry("Carry On", "2.2.8", "Утилиты и ядро", "carryon-neoforge-1.21.1-2.2.8.jar"),
            new ModEntry("CC: Tweaked", "1.123.1", "Утилиты и ядро", "cc-tweaked-1.21.1-forge-1.123.1.jar"),
            new ModEntry("Charta", "1.2.5", "Казино и экономика", "charta-neoforge-1.21.1-1.2.5.jar"),
            new ModEntry("Charta Casino", "1.0.1", "Казино и экономика", "charta_casino-neoforge-1.21.1-1.0.1.jar"),
            new ModEntry("Create: Copycats+", "3.0.11", "Create и небо", "copycats-3.0.11+mc.1.21.1-neoforge.jar"),
            new ModEntry("Create", "6.0.10", "Create и небо", "create-1.21.1-6.0.10.jar"),
            new ModEntry("Create Aeronautics (Bundled)", "1.3.3", "Create и небо", "create-aeronautics-bundled-1.21.1-1.3.3.jar"),
            new ModEntry("Create: Enchantment Industry", "2.5.5", "Create и небо", "create-enchantment-industry-2.5.5.jar"),
            new ModEntry("Create: Structures Arise", "176.49.49", "Кланы и мир", "Create-Structures-Arise-1.21.1-NeoForge-176.49.49.jar"),
            new ModEntry("Create Stuff 'N Additions", "v2.1.5a", "Create и небо", "create-stuff-additions_neoforge-1.21.1_v2.1.5a.jar"),
            new ModEntry("Create Big Cannons", "5.11.7", "Транспорт и война", "createbigcannons-5.11.7+mc.1.21.1.jar"),
            new ModEntry("Create: Contraption Terminals", "1.4.0", "Create и небо", "createcontraptionterminals-1.21-1.4.0.jar"),
            new ModEntry("Create Deco", "2.2.0", "Create и небо", "createdeco-2.2.0.jar"),
            new ModEntry("Create: Dragons Plus", "1.11.10", "Create и небо", "CreateDragonsPlus-1.11.10.jar"),
            new ModEntry("Create: Numismatics", "1.1.0", "Казино и экономика", "CreateNumismatics-1.1.0+neoforge-mc1.21.1.jar"),
            new ModEntry("Curios API", "9.6.1", "Утилиты и ядро", "curios-neoforge-9.6.1+1.21.1.jar"),
            new ModEntry("Drink Beer Refill", "1.4.3", "Еда и уют", "drinkbeer-refill-1.21.1-neoforge-1.4.3+neoforge.jar"),
            new ModEntry("Emotecraft", "2.4.12", "Еда и уют", "emotecraft-for-MC1.21.1-2.4.12-neoforge.jar"),
            new ModEntry("Farmer's Delight", "1.3.4", "Еда и уют", "FarmersDelight-1.21.1-1.3.4.jar"),
            new ModEntry("Farmer's Pizzeria", "1.3.0", "Еда и уют", "farmerspizzeria-1.3.0-neoforge-1.21.1.jar"),
            new ModEntry("Farmer's Respite", "3.0.1", "Еда и уют", "farmersrespite-1.21.1-3.0.1.jar"),
            new ModEntry("Farmer's Structures", "1.0.2", "Кланы и мир", "FarmersStructures-1.0.2-1.21.1_neoforge.jar"),
            new ModEntry("FerriteCore", "7.0.3", "Оптимизация", "ferritecore-7.0.3-neoforge.jar"),
            new ModEntry("FTB Library", "2101.1.41", "Утилиты и ядро", "ftb-library-neoforge-2101.1.41.jar"),
            new ModEntry("FTB Quests", "2101.1.42", "Кланы и мир", "ftb-quests-neoforge-2101.1.42-1.21.1.jar"),
            new ModEntry("FTB Teams", "2101.1.12", "Кланы и мир", "ftb-teams-neoforge-2101.1.12.jar"),
            new ModEntry("Hearth & Harvest", "1.5.2", "Еда и уют", "hearthandharvest-1.21.1-1.5.2.jar"),
            new ModEntry("Immersive Vehicles (MTS)", "25.0.0", "Транспорт и война", "Immersive-Vehicles-1.21.1-25.0.0.jar"),
            new ModEntry("Iris Shaders", "1.8.14-beta.1", "Оптимизация", "iris-neoforge-1.8.14-beta.1+mc1.21.1.jar"),
            new ModEntry("Jade", "15.11.0", "Утилиты и ядро", "Jade-1.21.1-NeoForge-15.11.0.jar"),
            new ModEntry("JEI (Just Enough Items)", "19.76.1.484", "Утилиты и ядро", "jei-1.21.1-neoforge-19.76.1.484.jar"),
            new ModEntry("Kotlin for Forge", "5.14.0", "Утилиты и ядро", "kotlinforforge-5.14.0-all.jar"),
            new ModEntry("[Let's Do] Foundation", "1.1.5", "Утилиты и ядро", "letsdo-foundation-neoforge-1.1.5.jar"),
            new ModEntry("[Let's Do] Vinery", "1.5.7", "Еда и уют", "letsdo-vinery-neoforge-1.5.7.jar"),
            new ModEntry("Lithium", "0.15.4", "Оптимизация", "lithium-neoforge-0.15.4+mc1.21.1.jar"),
            new ModEntry("Mezz Config", "0.7.6", "Утилиты и ядро", "mezz_config-1.21.1-neoforge-0.7.6-standalone.jar"),
            new ModEntry("MineDevice", "1.1.1", "Утилиты и ядро", "minedevice-neoforge-1.1.1.jar"),
            new ModEntry("MineVegas Casino", "1.1.51", "Казино и экономика", "minevegas-casino-neoforge-1.21.1-1.1.51.jar"),
            new ModEntry("ModernFix", "5.29.2", "Оптимизация", "modernfix-neoforge-5.29.2+mc1.21.1.jar"),
            new ModEntry("MTS Official Pack", "V30", "Транспорт и война", "MTS Official Pack-1.21.1-V30.jar"),
            new ModEntry("OAmP (Vehicle Pack)", "V4", "Транспорт и война", "OAmP-1.21.1-V4.jar"),
            new ModEntry("Open Parties and Claims (OPAC)", "0.34.1", "Кланы и мир", "open-parties-and-claims-neoforge-1.21.1-0.34.1.jar"),
            new ModEntry("Patchouli", "93", "Утилиты и ядро", "Patchouli-1.21.1-93-NEOFORGE.jar"),
            new ModEntry("Portable Engine Liquid Fuel", "2.0.0", "Create и небо", "portable_engine_liquid_fuel-2.0.0-neoforge-1.21.1.jar"),
            new ModEntry("PowerGrid", "0.6.2", "Create и небо", "powergrid-mc1.21.1-0.6.2.jar"),
            new ModEntry("Ritchie's Projectile Library", "2.1.2", "Транспорт и война", "ritchiesprojectilelib-2.1.2+mc.1.21.1-neoforge.jar"),
            new ModEntry("Sable", "2.0.7", "Create и небо", "sable-neoforge-1.21.1-2.0.7.jar"),
            new ModEntry("SBW: Drone Warfare", "1.0.6", "Транспорт и война", "SBW-Drone-Warfare-1.21.1-NeoForge-1.0.6.jar"),
            new ModEntry("SelfExpression", "2.22a", "Еда и уют", "selfexpression-2.22a-neoforge-1.21.1.jar"),
            new ModEntry("Create: Slice & Dice", "4.3.4", "Create и небо", "sliceanddice-4.3.4-neoforge.jar"),
            new ModEntry("Smoke Break", "2.0.0", "Еда и уют", "smoke-break-2.0.0.jar"),
            new ModEntry("Sodium", "0.8.15", "Оптимизация", "sodium-neoforge-0.8.15+mc1.21.1.jar"),
            new ModEntry("Sophisticated Backpacks", "3.26.28.2310", "Утилиты и ядро", "sophisticatedbackpacks-1.21.1-3.26.28.2310.jar"),
            new ModEntry("Sophisticated Core", "1.5.55.2561", "Утилиты и ядро", "sophisticatedcore-1.21.1-1.5.55.2561.jar"),
            new ModEntry("Create: Steam 'n' Rails", "1.8.2", "Create и небо", "Steam_Rails-1.8.2+neoforge-mc1.21.1.jar"),
            new ModEntry("Superb Warfare", "0.8.9.2", "Транспорт и война", "superbwarfare-0.8.9.2-hotfix-mc1.21.1-e0c2b27f.jar"),
            new ModEntry("TaCZ (Timeless and Classics Zero)", "1.2.0-hotfix2", "Транспорт и война", "tacz-neoforge-1.21.1-1.2.0-hotfix2.jar"),
            new ModEntry("Tom's Simple Storage", "2.4.2", "Утилиты и ядро", "toms_storage-1.21-2.4.2.jar"),
            new ModEntry("Simple Voice Chat", "2.6.28", "Кланы и мир", "voicechat-neoforge-1.21.1-2.6.28.jar"),
            new ModEntry("WorldEdit", "7.3.8", "Утилиты и ядро", "worldedit-mod-7.3.8.jar"),
            new ModEntry("Xaero's Minimap", "26.6.0", "Кланы и мир", "xaerominimap-neoforge-1.21.1-26.6.0.jar"),
            new ModEntry("Xaero's World Map", "1.47.0", "Кланы и мир", "xaeroworldmap-neoforge-1.21.1-1.47.0.jar")
    );

    private ModCatalog() {}
}
