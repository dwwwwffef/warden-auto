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
        if (client == null || client.player == null || client.interactionManager == null) return true;
        if (!(client.player.currentScreenHandler instanceof GenericContainerScreenHandler handler)) return true;
        if (actionDelayTicks > 0) {
            actionDelayTicks--;
            return false;
        }

        AutoConfig cfg = AutoConfig.get();
        int chestSize = handler.getRows() * 9;
        int totalSlots = handler.slots.size();

        if (mode == Mode.SUPPLY) {
            String foodId = AutoConfig.extractId(cfg.foodKey);
            String potionId = AutoConfig.extractId(cfg.potionKey);

            int currentFood = countItemEverywhere(client, foodId);
            int currentPotion = countItemEverywhere(client, potionId);

            if (!foodId.isEmpty() && currentFood < cfg.targetFoodCount) {
                if (moveOneMatchingIntoInventory(client, handler, chestSize, foodId)) {
                    actionDelayTicks = cfg.lootDelayTicks;
                    return false;
                }
            }
            if (!potionId.isEmpty() && currentPotion < cfg.targetPotionCount) {
                if (moveOneMatchingIntoInventory(client, handler, chestSize, potionId)) {
                    actionDelayTicks = cfg.lootDelayTicks;
                    return false;
                }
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

    public static int countFreeMainInventorySlots(MinecraftClient client) {
        if (client == null || client.player == null) return 27;
        int free = 0;
        for (int i = 9; i < 36; i++) {
            if (client.player.getInventory().getStack(i).isEmpty()) free++;
        }
        return free;
    }

    public static int countItemEverywhere(MinecraftClient client, String itemId) {
        if (client == null || client.player == null || itemId == null || itemId.isBlank()) return 0;
        int total = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = client.player.getInventory().getStack(i);
            if (!stack.isEmpty() && Registries.ITEM.getId(stack.getItem()).toString().equals(itemId)) {
                total += stack.getCount();
            }
        }
        ItemStack off = client.player.getOffHandStack();
        if (!off.isEmpty() && Registries.ITEM.getId(off.getItem()).toString().equals(itemId)) {
            total += off.getCount();
        }
        return total;
    }

    private static boolean moveOneMatchingIntoInventory(MinecraftClient client,
                                                        GenericContainerScreenHandler handler,
                                                        int chestSize,
                                                        String targetId) {
        for (int i = 0; i < chestSize; i++) {
            ItemStack stack = handler.getSlot(i).getStack();
            if (stack.isEmpty()) continue;
            String id = Registries.ITEM.getId(stack.getItem()).toString();
            if (id.equals(targetId)) {
                client.interactionManager.clickSlot(
                        handler.syncId, i, 0, SlotActionType.QUICK_MOVE, client.player);
                return true;
            }
        }
        return false;
    }
}
