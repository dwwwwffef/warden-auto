package wardenauto;

import com.google.gson.Gson;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;

public final class PathPlayer {
    private static final Gson GSON = new Gson();

    public record Point(int tick, double x, double y, double z, float yaw, float pitch,
                        boolean sprint, boolean sneak, boolean jump) {
    }

    private record Recording(List<Point> points) {
    }

    private static List<Point> points = new ArrayList<>();
    private static int index = 0;
    private static long lastLoadedMtime = -1L;

    private PathPlayer() {
    }

    public static void setEnabled(MinecraftClient client, boolean enabled) {
        AutoConfig.get().followTrails = enabled;
        AutoConfig.save();
        if (!enabled) {
            releaseKeys(client);
            say(client, "Автоходьба по маршруту выключена");
            return;
        }
        loadIfChanged();
        if (points.isEmpty()) {
            AutoConfig.get().followTrails = false;
            AutoConfig.save();
            say(client, "warden_path.json пуст — сначала запиши маршрут на Y в первом моде");
            return;
        }
        index = findNearestIndex(client);
        say(client, "Автоходьба по маршруту ВКЛ (точка " + index + "/" + points.size() + ")");
    }

    public static void tick(MinecraftClient client) {
        AutoConfig cfg = AutoConfig.get();
        if (!cfg.followTrails) return;
        if (LogisticsAutomation.isBusy()) {
            releaseKeys(client);
            return;
        }
        ClientPlayerEntity player = client.player;
        if (player == null || !player.isAlive() || client.currentScreen != null) return;
        loadIfChanged();
        if (points.isEmpty()) return;
        if (index >= points.size()) {
            if (cfg.loopPath) {
                index = 0;
            } else {
                setEnabled(client, false);
                return;
            }
        }

        Point target = points.get(index);
        double dx = target.x() - player.getX();
        double dz = target.z() - player.getZ();
        double distSq = dx * dx + dz * dz;

        if (distSq > 64.0) {
            index = findNearestIndex(client);
            target = points.get(index);
            dx = target.x() - player.getX();
            dz = target.z() - player.getZ();
            distSq = dx * dx + dz * dz;
        }

        float desiredYaw = (float) (Math.toDegrees(Math.atan2(-dx, dz)));
        player.setYaw(smoothAngle(player.getYaw(), desiredYaw, 28.0f));
        player.setPitch(smoothAngle(player.getPitch(), target.pitch(), 20.0f));

        boolean moveForward = distSq > 0.16;
        client.options.forwardKey.setPressed(moveForward);
        client.options.sprintKey.setPressed(moveForward && target.sprint());
        client.options.sneakKey.setPressed(target.sneak());
        client.options.jumpKey.setPressed(target.jump() || (moveForward && player.horizontalCollision));

        if (distSq <= 1.25) index++;
    }

    private static int findNearestIndex(MinecraftClient client) {
        if (client.player == null || points.isEmpty()) return 0;
        double px = client.player.getX();
        double py = client.player.getY();
        double pz = client.player.getZ();
        int best = 0;
        double bestDist = Double.MAX_VALUE;
        for (int i = 0; i < points.size(); i++) {
            Point p = points.get(i);
            double d = (p.x() - px) * (p.x() - px)
                    + (p.y() - py) * (p.y() - py)
                    + (p.z() - pz) * (p.z() - pz);
            if (d < bestDist) {
                bestDist = d;
                best = i;
            }
        }
        return best;
    }

    private static float smoothAngle(float current, float target, float maxStep) {
        float diff = ((target - current + 540.0f) % 360.0f) - 180.0f;
        if (Math.abs(diff) <= maxStep) return current + diff;
        return current + Math.copySign(maxStep, diff);
    }

    private static void releaseKeys(MinecraftClient client) {
        if (client == null || client.options == null) return;
        client.options.forwardKey.setPressed(false);
        client.options.sprintKey.setPressed(false);
        client.options.sneakKey.setPressed(false);
        client.options.jumpKey.setPressed(false);
    }

    private static void loadIfChanged() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("warden_path.json");
        try {
            if (!Files.exists(file)) {
                points = new ArrayList<>();
                return;
            }
            long mtime = Files.getLastModifiedTime(file).toMillis();
            if (mtime == lastLoadedMtime && !points.isEmpty()) return;
            Recording loaded = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), Recording.class);
            if (loaded != null && loaded.points() != null) {
                List<Point> clean = new ArrayList<>(loaded.points());
                clean.removeIf(p -> p == null);
                points = clean;
                lastLoadedMtime = mtime;
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[warden_auto] Cannot read warden_path.json: " + e);
        }
    }

    private static void say(MinecraftClient client, String text) {
        if (client != null && client.player != null) {
            client.player.sendMessage(Text.literal("[WardenAuto] " + text), true);
        }
    }
}
