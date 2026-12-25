package wardenauto;

import net.minecraft.client.MinecraftClient;

public final class BaseReturnController {
    public enum State { IDLE, RETURNING, COOLDOWN }

    private static State state = State.IDLE;
    private static int cooldownTicks = 0;
    private static int attempts = 0;
    private static final int MAX_ATTEMPTS = 2;

    private BaseReturnController() {
    }

    public static void triggerReturn() {
        if (state == State.IDLE) {
            state = State.RETURNING;
            attempts = 0;
        }
    }

    public static void tick(MinecraftClient client) {
        if (client.player == null || client.getNetworkHandler() == null) {
            return;
        }
        AutoConfig cfg = AutoConfig.get();

        if (cfg.autoReturnOnLowSlots && state == State.IDLE) {
            int emptyMainSlots = 0;
            for (int i = 9; i < 36; i++) {
                if (client.player.getInventory().getStack(i).isEmpty()) {
                    emptyMainSlots++;
                }
            }
            if (emptyMainSlots <= cfg.minFreeSlots) {
                triggerReturn();
            }
        }

        if (cooldownTicks > 0) {
            cooldownTicks--;
            if (cooldownTicks == 0 && state == State.COOLDOWN) {
                state = State.IDLE;
            }
            return;
        }

        if (state == State.RETURNING) {
            if (attempts >= MAX_ATTEMPTS) {
                state = State.COOLDOWN;
                cooldownTicks = 200;
                return;
            }
            TravelSender.send(client, cfg.homeCommand);
            attempts++;
            cooldownTicks = 100;
        }
    }
}
