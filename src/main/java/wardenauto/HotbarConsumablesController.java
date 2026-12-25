package wardenauto;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;

public final class HotbarConsumablesController {
    public enum State { IDLE, EATING, DRINKING, NEED_RESUPPLY }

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
        if (client == null || client.player == null || client.interactionManager == null || client.currentScreen != null) return;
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

        String potionId = AutoConfig.extractId(cfg.potionKey);
        if (cfg.autoPotion && !potionId.isEmpty() && player.getHealth() <= cfg.lowHealth
                && !player.hasStatusEffect(StatusEffects.REGENERATION)) {
            int slot = findHotbarSlot(player, potionId);
            if (slot < 0) {
                state = State.NEED_RESUPPLY;
                return;
            }
            startUsing(client, player, slot, State.DRINKING, 34);
            return;
        }

        String foodId = AutoConfig.extractId(cfg.foodKey);
        if (cfg.autoEat && !foodId.isEmpty() && player.getHungerManager().getFoodLevel() <= cfg.lowFood) {
            int slot = findHotbarSlot(player, foodId);
            if (slot < 0) {
                state = State.NEED_RESUPPLY;
                return;
            }
            startUsing(client, player, slot, State.EATING, 34);
        }
    }

    private static int findHotbarSlot(ClientPlayerEntity player, String itemId) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (!stack.isEmpty() && Registries.ITEM.getId(stack.getItem()).toString().equals(itemId)) {
                return i;
            }
        }
        return -1;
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
