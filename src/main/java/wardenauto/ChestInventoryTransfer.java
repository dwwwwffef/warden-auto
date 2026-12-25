package wardenauto;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.slot.SlotActionType;

public final class ChestInventoryTransfer {
    public enum Mode { SUPPLY, STORAGE }

    private static int actionDelayTicks = 0;

    private ChestInventoryTransfer() {
    }

    public static boolean tickTransfer(MinecraftClient client, Mode mode) {
        if (client.player == null || client.interactionManager == null) {
            return true;
        }
        if (!(client.player.currentScreenHandler instanceof GenericContainerScreenHandler handler)) {
            return true;
        }
        if (actionDelayTicks > 0) {
            actionDelayTicks--;
            return false;
        }

        AutoConfig cfg = AutoConfig.get();
        int chestSize = handler.getRows() * 9;
        int totalSlots = handler.slots.size();

        if (mode == Mode.SUPPLY) {
            if (moveMatchingToHotbar(client, handler, chestSize, cfg.foodItemId, 0)) {
                actionDelayTicks = cfg.lootDelayTicks;
                return false;
            }
            if (moveMatchingToHotbar(client, handler, chestSize, cfg.potionItemId, 1)) {
                actionDelayTicks = cfg.lootDelayTicks;
                return false;
            }
            client.player.closeHandledScreen();
            return true;
        } else {
            int invStart = chestSize;
            int invEnd = totalSlots - 9;
            for (int i = invStart; i < invEnd; i++) {
                ItemStack stack = handler.getSlot(i).getStack();
                if (!stack.isEmpty()) {
                    client.interactionManager.clickSlot(
                            handler.syncId, i, 0, SlotActionType.QUICK_MOVE, client.player);
                    actionDelayTicks = cfg.lootDelayTicks;
                    return false;
                }
            }
            client.player.closeHandledScreen();
            return true;
        }
    }

    private static boolean moveMatchingToHotbar(MinecraftClient client, GenericContainerScreenHandler handler,
                                                int chestSize, String targetId, int hotbarIndex) {
        if (targetId == null || targetId.isEmpty() || !client.player.getInventory().getStack(hotbarIndex).isEmpty()) {
            return false;
        }
        for (int i = 0; i < chestSize; i++) {
            ItemStack stack = handler.getSlot(i).getStack();
            if (stack.isEmpty()) {
                continue;
            }
            String id = Registries.ITEM.getId(stack.getItem()).toString();
            if (id.equals(targetId)) {
                client.interactionManager.clickSlot(
                        handler.syncId, i, hotbarIndex, SlotActionType.SWAP, client.player);
                return true;
            }
        }
        return false;
    }
}
