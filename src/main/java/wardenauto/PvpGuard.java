package wardenauto;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

public final class PvpGuard {
    private static long pvpUntilMs = 0L;
    private static long lastNoticeMs = 0L;

    private PvpGuard() {
    }

    public static void markCombat(MinecraftClient client) {
        long durationMs = Math.max(1, AutoConfig.get().pvpCooldownSeconds) * 1000L;
        pvpUntilMs = Math.max(pvpUntilMs, System.currentTimeMillis() + durationMs);
    }

    public static void markChestOpened(MinecraftClient client) {
        long durationMs = Math.max(1, AutoConfig.get().pvpCooldownSeconds) * 1000L;
        pvpUntilMs = Math.max(pvpUntilMs, System.currentTimeMillis() + durationMs);
    }

    public static boolean isInPvp() {
        return System.currentTimeMillis() < pvpUntilMs;
    }

    public static long remainingSeconds() {
        long diff = pvpUntilMs - System.currentTimeMillis();
        return diff > 0 ? (diff + 999L) / 1000L : 0L;
    }

    public static void notifyWaiting(MinecraftClient client, String actionLabel) {
        if (client == null || client.player == null) return;
        long now = System.currentTimeMillis();
        if (now - lastNoticeMs >= 2500L) {
            lastNoticeMs = now;
            client.player.sendMessage(
                    Text.literal("[WardenAuto] PvP-режим (" + remainingSeconds() + "с) — жду перед: " + actionLabel),
                    true
            );
        }
    }
}
