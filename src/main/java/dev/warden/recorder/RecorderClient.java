package dev.warden.recorder;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class RecorderClient implements ClientModInitializer {
    private final Recorder recorder = new Recorder(
            FabricLoader.getInstance().getConfigDir().resolve("warden-recorder").resolve("samples.csv"));

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("warden-recorder", "main"));
        KeyMapping toggle = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.warden-recorder.toggle", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F8, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggle.consumeClick()) {
                notify(client, recorder.isRecording() ? recorder.stop() : recorder.start());
            }
            recorder.tick(client);
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) -> dispatcher.register(
                ClientCommandManager.literal("wrec")
                        .then(ClientCommandManager.literal("start").executes(ctx -> {
                            ctx.getSource().sendFeedback(Component.literal(recorder.start()));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("stop").executes(ctx -> {
                            ctx.getSource().sendFeedback(Component.literal(recorder.stop()));
                            return 1;
                        }))));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> recorder.stop());
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> recorder.stop());
    }

    private static void notify(Minecraft client, String text) {
        if (client.player != null) {
            client.player.displayClientMessage(Component.literal(text), true);
        }
    }
}
