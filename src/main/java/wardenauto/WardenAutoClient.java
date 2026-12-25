package wardenauto;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class WardenAutoClient implements ClientModInitializer {
    public static final String MOD_ID = "warden_auto";
    private static ChestInventoryTransfer.Mode activeTransferMode = null;
    private static boolean wasInContainer = false;

    @Override
    public void onInitializeClient() {
        AutoConfig.load();
        PathPlayer.setLoop(AutoConfig.get().loopPath);

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));
        KeyBinding menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.warden_auto.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_M, category));
        KeyBinding bindSupplyKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.warden_auto.bind_supply", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_U, category));
        KeyBinding bindStorageKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.warden_auto.bind_storage", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_I, category));
        KeyBinding replayKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.warden_auto.replay", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, category));
        KeyBinding supplyKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.warden_auto.supply", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, category));
        KeyBinding storageKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.warden_auto.storage", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, category));
        KeyBinding returnKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.warden_auto.return", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new WardenMenuScreen());
                }
            }
            while (bindSupplyKey.wasPressed()) {
                ChestLinker.bindTargeted(client, ChestLinker.BindMode.SUPPLY);
            }
            while (bindStorageKey.wasPressed()) {
                ChestLinker.bindTargeted(client, ChestLinker.BindMode.STORAGE);
            }
            while (replayKey.wasPressed()) {
                PathPlayer.toggle(client);
            }
            while (supplyKey.wasPressed()) {
                activeTransferMode = ChestInventoryTransfer.Mode.SUPPLY;
                if (client.player != null) {
                    client.player.sendMessage(Text.literal("[WardenAuto] Режим: забор припасов из сундука"), true);
                }
            }
            while (storageKey.wasPressed()) {
                activeTransferMode = ChestInventoryTransfer.Mode.STORAGE;
                if (client.player != null) {
                    client.player.sendMessage(Text.literal("[WardenAuto] Режим: выгрузка инвентаря в сундук"), true);
                }
            }
            while (returnKey.wasPressed()) {
                BaseReturnController.triggerReturn();
            }

            if (client.player != null) {
                boolean inContainer = client.player.currentScreenHandler instanceof GenericContainerScreenHandler;
                if (inContainer && !wasInContainer && client.crosshairTarget != null
                        && client.crosshairTarget.getType() == net.minecraft.util.hit.HitResult.Type.BLOCK) {
                    net.minecraft.util.hit.BlockHitResult hit = (net.minecraft.util.hit.BlockHitResult) client.crosshairTarget;
                    ChestLinker.recordOpenedChest(hit.getBlockPos());
                }
                wasInContainer = inContainer;
            }

            PathPlayer.tick(client);
            ChestNavigator.tick(client);
            HotbarConsumablesController.tick(client);
            BaseReturnController.tick(client);

            if (!ChestNavigator.isBusy() && activeTransferMode != null) {
                if (ChestInventoryTransfer.tickTransfer(client, activeTransferMode)) {
                    activeTransferMode = null;
                }
            }
        });
    }
}
