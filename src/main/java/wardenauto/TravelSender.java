package wardenauto;

import net.minecraft.client.MinecraftClient;

public final class TravelSender {
    private TravelSender() {
    }

    public static void send(MinecraftClient client, String command) {
        if (client == null || client.player == null || client.getNetworkHandler() == null) {
            return;
        }
        if (command == null || command.isBlank()) {
            return;
        }
        String trimmed = command.trim();
        if (trimmed.startsWith("/")) {
            client.getNetworkHandler().sendChatCommand(trimmed.substring(1));
        } else {
            client.getNetworkHandler().sendChatMessage(trimmed);
        }
    }
}
