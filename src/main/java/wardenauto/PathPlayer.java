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
    private static boolean playing = false;
    private static int index = 0;
    private static boolean loop = false;

    private PathPlayer() {
    }

    public static boolean isPlaying() {
        return playing;
    }

    public static void toggle(MinecraftClient client) {
        if (playing) {
            stop(client, "Воспроизведение остановлено");
            return;
        }
        load();
        if (points.isEmpty()) {
            say(client, "warden_path.json пуст или не найден");
            return;
        }
        index = findNearestIndex(client);
        playing = true;
        say(client, "Старт по маршруту с точки " + index + "/" + points.size());
    }

    public static void setLoop(boolean enabled) {
        loop = enabled;
    }

    public static void stop(MinecraftClient client, String reason) {
        playing = false;
        releaseKeys(client);
        if (reason != null && client != null) {
            say(client, reason);
        }
    }

    public static void tick(MinecraftClient client) {
        if (!playing) {
            return;
        }
        ClientPlayerEntity player = client.player;
        if (player == null || !player.isAlive() || client.currentScreen != null) {
            return;
        }
        if (index >= points.size()) {
            if (loop) {
                index = 0;
            } else {
                stop(client, "Маршрут завершён");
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

        if (distSq <= 1.25) {
            index++;
        }
    }

    private static int findNearestIndex(MinecraftClient client) {
        if (client.player == null || points.isEmpty()) {
            return 0;
        }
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
        if (Math.abs(diff) <= maxStep) {
            return current + diff;
        }
        return current + Math.copySign(maxStep, diff);
    }

    private static void releaseKeys(MinecraftClient client) {
        if (client == null || client.options == null) {
            return;
        }
        client.options.forwardKey.setPressed(false);
        client.options.sprintKey.setPressed(false);
        client.options.sneakKey.setPressed(false);
        client.options.jumpKey.setPressed(false);
    }

    private static void load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("warden_path.json");
        try {
            if (!Files.exists(file)) {
                points = new ArrayList<>();
                return;
            }
            Recording loaded = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), Recording.class);
            if (loaded != null && loaded.points() != null) {
                List<Point> clean = new ArrayList<>(loaded.points());
                clean.removeIf(p -> p == null);
                points = clean;
            }
        } catch (IOException | RuntimeException e) {
            points = new ArrayList<>();
            System.err.println("[warden_auto] Cannot read warden_path.json: " + e);
        }
    }

    private static void say(MinecraftClient client, String text) {
        if (client.player != null) {
            client.player.sendMessage(Text.literal("[WardenAuto] " + text), true);
        }
    }
}
