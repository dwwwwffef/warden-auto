package wardenauto;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;

public final class HandItemPicker {
    private HandItemPicker() {
    }

    public static void rememberFoodFromHand(MinecraftClient client) {
        if (client == null || client.player == null) return;
        ItemStack stack = client.player.getMainHandStack();
        if (stack.isEmpty()) {
            client.player.sendMessage(Text.literal("[WardenAuto] Возьми еду в руку"), true);
            return;
        }
        String id = Registries.ITEM.getId(stack.getItem()).toString();
        String name = stack.getName().getString();
        AutoConfig.get().foodKey = id + "|" + name;
        AutoConfig.save();
        client.player.sendMessage(Text.literal("[WardenAuto] Запомнена еда: " + name), true);
    }

    public static void rememberPotionFromHand(MinecraftClient client) {
        if (client == null || client.player == null) return;
        ItemStack stack = client.player.getMainHandStack();
        if (stack.isEmpty()) {
            client.player.sendMessage(Text.literal("[WardenAuto] Возьми зелье в руку"), true);
            return;
        }
        String id = Registries.ITEM.getId(stack.getItem()).toString();
        String name = stack.getName().getString();
        AutoConfig.get().potionKey = id + "|" + name;
        AutoConfig.save();
        client.player.sendMessage(Text.literal("[WardenAuto] Запомнено зелье: " + name), true);
    }
}
