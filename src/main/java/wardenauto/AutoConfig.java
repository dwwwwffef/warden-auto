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
    public boolean autoReturnOnLowSlots = true;
    public boolean loopPath = false;
    public int lowFood = 14;
    public float lowHealth = 12.0f;
    public int minFreeSlots = 5;
    public int lootDelayTicks = 4;
    public String homeCommand = "/home home";
    public String wardenCommand = "/warp warden";
    public String foodItemId = "minecraft:golden_carrot";
    public String potionItemId = "minecraft:potion";

    // Координаты сундуков в формате "x,y,z" (без ручного ввода — привязываются взглядом или открытием)
    public String supplyChest = "";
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
                    if (instance.storageChests == null) {
                        instance.storageChests = new ArrayList<>();
                    }
                    if (instance.supplyChest == null) {
                        instance.supplyChest = "";
                    }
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
}
