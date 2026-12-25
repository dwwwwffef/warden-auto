package wardenauto;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

public final class AutoConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static AutoConfig instance = new AutoConfig();

    public boolean autoEat = true;
    public boolean autoPotion = true;
    public boolean autoStorageOnLowSlots = true;
    public boolean followTrails = false;
    public boolean loopPath = false;

    public int lowFood = 14;
    public float lowHealth = 12.0f;

    // Свободные слоты именно в основном инвентаре (9..35, без хотбара)
    public int minFreeMainSlots = 7;

    // Сколько держать еды и зелий в инвентаре (включая хотбар)
    public int targetFoodCount = 32;
    public int targetPotionCount = 2;

    public int lootDelayTicks = 4;
    public int pvpCooldownSeconds = 15;

    public String homeCommand = "/home home";
    public String wardenCommand = "/warp warden";

    public String foodKey = "minecraft:golden_carrot|Золотая морковь";
    public String potionKey = "";

    public List<String> supplyChests = new ArrayList<>();
    public List<String> storageChests = new ArrayList<>();

    private AutoConfig() {
    }

    public static AutoConfig get() {
        return instance;
    }

    public static void load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("warden_auto.json");
        try {
            if (Files.exists(path)) {
                AutoConfig loaded = GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8), AutoConfig.class);
                if (loaded != null) {
                    instance = loaded;
                    if (instance.supplyChests == null) instance.supplyChests = new ArrayList<>();
                    if (instance.storageChests == null) instance.storageChests = new ArrayList<>();
                    if (instance.foodKey == null) instance.foodKey = "";
                    if (instance.potionKey == null) instance.potionKey = "";
                }
            } else {
                save();
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[warden_auto] Config load error: " + e);
        }
    }

    public static void save() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("warden_auto.json");
        try {
            Files.writeString(path, GSON.toJson(instance), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("[warden_auto] Config save error: " + e);
        }
    }

    public static String extractId(String key) {
        if (key == null || key.isBlank()) return "";
        int bar = key.indexOf('|');
        return bar >= 0 ? key.substring(0, bar).trim() : key.trim();
    }

    public static String extractLabel(String key) {
        if (key == null || key.isBlank()) return "не задано";
        int bar = key.indexOf('|');
        return bar >= 0 ? key.substring(bar + 1).trim() : key.trim();
    }
}
