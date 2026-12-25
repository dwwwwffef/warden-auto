package wardenauto;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;

public final class HotbarConsumablesController {
    public enum State { IDLE, EATING, DRINKING, NEED_RESUPPLY }

    private static final int FOOD_SLOT = 0;
    private static final int POTION_SLOT = 1;

    private static State state = State.IDLE;
    private static int previousSlot = -1;
    private static int cooldownTicks = 0;
    private static int useTicks = 0;

    private HotbarConsumablesController() {
    }

    public static State getState() {
        return state;
    }

    public static void tick(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null || client.currentScreen != null) {
            return;
        }
        AutoConfig cfg = AutoConfig.get();
        ClientPlayerEntity player = client.player;

        if (cooldownTicks > 0) {
            cooldownTicks--;
            return;
        }

        if (state == State.EATING || state == State.DRINKING) {
            useTicks--;
            client.options.useKey.setPressed(true);
            if (useTicks <= 0 || !player.isUsingItem()) {
                client.options.useKey.setPressed(false);
                if (previousSlot != -1) {
                    player.getInventory().setSelectedSlot(previousSlot);
                    previousSlot = -1;
                }
                state = State.IDLE;
                cooldownTicks = 20;
            }
            return;
        }

        if (cfg.autoPotion && player.getHealth() <= cfg.lowHealth
                && !player.hasStatusEffect(StatusEffects.REGENERATION)) {
            ItemStack potion = player.getInventory().getStack(POTION_SLOT);
            if (potion.isEmpty()) {
                state = State.NEED_RESUPPLY;
                return;
            }
            startUsing(client, player, POTION_SLOT, State.DRINKING, 34);
            return;
        }

        if (cfg.autoEat && player.getHungerManager().getFoodLevel() <= cfg.lowFood) {
            ItemStack food = player.getInventory().getStack(FOOD_SLOT);
            if (food.isEmpty()) {
                state = State.NEED_RESUPPLY;
                return;
            }
            startUsing(client, player, FOOD_SLOT, State.EATING, 34);
        }
    }

    private static void startUsing(MinecraftClient client, ClientPlayerEntity player,
                                   int slot, State newState, int ticks) {
        previousSlot = player.getInventory().getSelectedSlot();
        player.getInventory().setSelectedSlot(slot);
        client.interactionManager.interactItem(player, Hand.MAIN_HAND);
        client.options.useKey.setPressed(true);
        state = newState;
        useTicks = ticks;
    }
}
