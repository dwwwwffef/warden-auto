package wardenauto;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

public final class TravelSender {
    private TravelSender() {
    }

    public static boolean send(MinecraftClient client, String command, boolean allowDuringPvp) {
        if (client == null || client.player == null || client.getNetworkHandler() == null) return false;
        if (command == null || command.isBlank()) return false;
        if (!allowDuringPvp && PvpGuard.isInPvp()) {
            PvpGuard.notifyWaiting(client, "телепорт " + command.trim());
            return false;
        }
        String trimmed = command.trim();
        if (trimmed.startsWith("/")) {
            client.getNetworkHandler().sendChatCommand(trimmed.substring(1));
        } else {
            client.getNetworkHandler().sendChatMessage(trimmed);
        }
        return true;
    }

    public static void sendNow(MinecraftClient client, String command) {
        if (send(client, command, true) && client.player != null) {
            client.player.sendMessage(Text.literal("[WardenAuto] Отправлено: " + command.trim()), true);
        }
    }
}
