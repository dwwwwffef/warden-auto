package wardenauto;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class ChestNavigator {
    public enum Phase { IDLE, WALKING_TO_CHEST, OPENING, DONE }

    private static Phase phase = Phase.IDLE;
    private static BlockPos targetPos = null;
    private static ChestInventoryTransfer.Mode pendingMode = null;
    private static int waitTicks = 0;

    private ChestNavigator() {
    }

    public static void startApproach(MinecraftClient client, BlockPos pos, ChestInventoryTransfer.Mode mode) {
        if (pos == null) {
            if (client.player != null) {
                client.player.sendMessage(Text.literal("[WardenAuto] Сундук не привязан"), true);
            }
            return;
        }
        targetPos = pos;
        pendingMode = mode;
        phase = Phase.WALKING_TO_CHEST;
        waitTicks = 0;
    }

    public static boolean isBusy() {
        return phase != Phase.IDLE;
    }

    public static void cancel(MinecraftClient client) {
        phase = Phase.IDLE;
        targetPos = null;
        pendingMode = null;
        releaseMoveKeys(client);
    }

    public static void tick(MinecraftClient client) {
        if (phase == Phase.IDLE || client.player == null || client.interactionManager == null) {
            return;
        }

        ClientPlayerEntity player = client.player;
        Vec3d center = Vec3d.ofCenter(targetPos);
        double dx = center.x - player.getX();
        double dz = center.z - player.getZ();
        double distSq = dx * dx + dz * dz;

        if (phase == Phase.WALKING_TO_CHEST) {
            float yaw = (float) (Math.toDegrees(Math.atan2(-dx, dz)));
            player.setYaw(yaw);
            if (distSq > 9.0) {
                client.options.forwardKey.setPressed(true);
                client.options.sprintKey.setPressed(false);
                client.options.jumpKey.setPressed(player.horizontalCollision);
                return;
            }
            releaseMoveKeys(client);
            phase = Phase.OPENING;
            waitTicks = 0;
        }

        if (phase == Phase.OPENING) {
            // Если сундук уже открыт (например, после клика) — запускаем перекладку
            if (player.currentScreenHandler instanceof net.minecraft.screen.GenericContainerScreenHandler) {
                ChestLinker.recordOpenedChest(targetPos);
                if (ChestInventoryTransfer.tickTransfer(client, pendingMode)) {
                    phase = Phase.IDLE;
                    targetPos = null;
                    pendingMode = null;
                }
                return;
            }

            if (waitTicks % 15 == 0) {
                BlockHitResult hit = new BlockHitResult(center, Direction.UP, targetPos, false);
                client.interactionManager.interactBlock(player, Hand.MAIN_HAND, hit);
            }
            waitTicks++;
            if (waitTicks > 120) {
                player.sendMessage(Text.literal("[WardenAuto] Не удалось открыть сундук " + ChestLinker.formatPos(targetPos)), true);
                cancel(client);
            }
        }
    }

    private static void releaseMoveKeys(MinecraftClient client) {
        if (client == null || client.options == null) {
            return;
        }
        client.options.forwardKey.setPressed(false);
        client.options.sprintKey.setPressed(false);
        client.options.jumpKey.setPressed(false);
    }
}
