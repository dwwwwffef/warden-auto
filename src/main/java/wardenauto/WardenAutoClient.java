package wardenauto;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import org.lwjgl.glfw.GLFW;

public final class WardenAutoClient implements ClientModInitializer {
    public static final String MOD_ID = "warden_auto";
    private static boolean wasInContainer = false;
    private static boolean wasAttackPressed = false;

    @Override
    public void onInitializeClient() {
        AutoConfig.load();

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));
        KeyBinding menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.warden_auto.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_M, category));
        KeyBinding trailKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.warden_auto.trail", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new WardenMenuScreen());
                }
            }
            while (trailKey.wasPressed()) {
                PathPlayer.setEnabled(client, !AutoConfig.get().followTrails);
            }

            if (client.player != null) {
                boolean attackPressed = client.options.attackKey.isPressed();
                if (attackPressed && !wasAttackPressed && client.crosshairTarget != null
                        && client.crosshairTarget.getType() == HitResult.Type.ENTITY) {
                    PvpGuard.markCombat(client);
                }
                wasAttackPressed = attackPressed;

                boolean inContainer = client.player.currentScreenHandler instanceof GenericContainerScreenHandler;
                if (inContainer && !wasInContainer && client.crosshairTarget != null
                        && client.crosshairTarget.getType() == HitResult.Type.BLOCK) {
                    BlockHitResult hit = (BlockHitResult) client.crosshairTarget;
                    ChestLinker.recordOpenedChest(client, hit.getBlockPos());
                }
                wasInContainer = inContainer;
            }

            LogisticsAutomation.tick(client);
            PathPlayer.tick(client);
            HotbarConsumablesController.tick(client);
        });
    }
}
