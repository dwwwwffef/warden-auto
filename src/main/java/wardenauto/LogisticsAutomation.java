package wardenauto;

import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class LogisticsAutomation {
    public enum Phase {
        IDLE,
        WAITING_PVP_FOR_STORAGE,
        WALKING_TO_STORAGE,
        TRANSFERRING_STORAGE,
        WAITING_PVP_FOR_SUPPLY,
        WALKING_TO_SUPPLY,
        TRANSFERRING_SUPPLY
    }

    private static Phase phase = Phase.IDLE;
    private static int storageIndex = 0;
    private static int supplyIndex = 0;
    private static BlockPos currentTarget = null;
    private static int waitTicks = 0;
    private static boolean autoTriggered = false;

    private LogisticsAutomation() {
    }

    public static boolean isBusy() {
        return phase != Phase.IDLE;
    }

    public static String statusText() {
        return switch (phase) {
            case IDLE -> "Ожидание";
            case WAITING_PVP_FOR_STORAGE -> "Ждёт конец PvP (склад)";
            case WALKING_TO_STORAGE -> "Идёт к складу";
            case TRANSFERRING_STORAGE -> "Выгружает в склад";
            case WAITING_PVP_FOR_SUPPLY -> "Ждёт конец PvP (припасы)";
            case WALKING_TO_SUPPLY -> "Идёт к припасам";
            case TRANSFERRING_SUPPLY -> "Берёт припасы";
        };
    }

    public static void startStorageCycle(MinecraftClient client, boolean manual) {
        AutoConfig cfg = AutoConfig.get();
        if (cfg.storageChests.isEmpty()) {
            if (client != null && client.player != null) {
                client.player.sendMessage(Text.literal("[WardenAuto] Сундуки склада не добавлены"), true);
            }
            return;
        }
        storageIndex = 0;
        autoTriggered = !manual;
        phase = Phase.WAITING_PVP_FOR_STORAGE;
        waitTicks = 0;
    }

    public static void startSupplyCycle(MinecraftClient client, boolean manual) {
        AutoConfig cfg = AutoConfig.get();
        if (cfg.supplyChests.isEmpty()) {
            if (client != null && client.player != null) {
                client.player.sendMessage(Text.literal("[WardenAuto] Сундуки припасов не добавлены"), true);
            }
            return;
        }
        supplyIndex = 0;
        autoTriggered = !manual;
        phase = Phase.WAITING_PVP_FOR_SUPPLY;
        waitTicks = 0;
    }

    public static void cancel(MinecraftClient client) {
        phase = Phase.IDLE;
        currentTarget = null;
        waitTicks = 0;
        releaseMoveKeys(client);
    }

    public static void tick(MinecraftClient client) {
        if (client == null || client.player == null || client.interactionManager == null) return;
        AutoConfig cfg = AutoConfig.get();

        if (phase == Phase.IDLE && cfg.autoStorageOnLowSlots) {
            int freeMain = ChestInventoryTransfer.countFreeMainInventorySlots(client);
            if (freeMain < cfg.minFreeMainSlots && !cfg.storageChests.isEmpty()) {
                startStorageCycle(client, false);
            }
        }

        if (phase == Phase.IDLE) return;

        if (phase == Phase.WAITING_PVP_FOR_STORAGE) {
            if (PvpGuard.isInPvp()) {
                PvpGuard.notifyWaiting(client, "выгрузка в склад");
                return;
            }
            currentTarget = nextPos(cfg.storageChests, storageIndex);
            if (currentTarget == null) {
                finishStorageAndMaybeSupply(client, cfg);
                return;
            }
            phase = Phase.WALKING_TO_STORAGE;
            waitTicks = 0;
        }

        if (phase == Phase.WALKING_TO_STORAGE) {
            if (walkAndOpen(client, currentTarget)) phase = Phase.TRANSFERRING_STORAGE;
            return;
        }

        if (phase == Phase.TRANSFERRING_STORAGE) {
            if (ChestInventoryTransfer.tickTransfer(client, ChestInventoryTransfer.Mode.STORAGE)) {
                storageIndex++;
                if (ChestInventoryTransfer.countFreeMainInventorySlots(client) >= cfg.minFreeMainSlots
                        || storageIndex >= cfg.storageChests.size()) {
                    finishStorageAndMaybeSupply(client, cfg);
                } else {
                    currentTarget = nextPos(cfg.storageChests, storageIndex);
                    phase = Phase.WALKING_TO_STORAGE;
                    waitTicks = 0;
                }
            }
            return;
        }

        if (phase == Phase.WAITING_PVP_FOR_SUPPLY) {
            if (PvpGuard.isInPvp()) {
                PvpGuard.notifyWaiting(client, "забор припасов");
                return;
            }
            currentTarget = nextPos(cfg.supplyChests, supplyIndex);
            if (currentTarget == null) {
                cancel(client);
                return;
            }
            phase = Phase.WALKING_TO_SUPPLY;
            waitTicks = 0;
        }

        if (phase == Phase.WALKING_TO_SUPPLY) {
            if (walkAndOpen(client, currentTarget)) phase = Phase.TRANSFERRING_SUPPLY;
            return;
        }

        if (phase == Phase.TRANSFERRING_SUPPLY) {
            if (ChestInventoryTransfer.tickTransfer(client, ChestInventoryTransfer.Mode.SUPPLY)) {
                supplyIndex++;
                String foodId = AutoConfig.extractId(cfg.foodKey);
                String potionId = AutoConfig.extractId(cfg.potionKey);
                boolean foodOk = foodId.isEmpty() || ChestInventoryTransfer.countItemEverywhere(client, foodId) >= cfg.targetFoodCount;
                boolean potionOk = potionId.isEmpty() || ChestInventoryTransfer.countItemEverywhere(client, potionId) >= cfg.targetPotionCount;
                if ((foodOk && potionOk) || supplyIndex >= cfg.supplyChests.size()) {
                    cancel(client);
                    client.player.sendMessage(Text.literal("[WardenAuto] Логистика завершена"), true);
                } else {
                    currentTarget = nextPos(cfg.supplyChests, supplyIndex);
                    phase = Phase.WALKING_TO_SUPPLY;
                    waitTicks = 0;
                }
            }
        }
    }

    private static void finishStorageAndMaybeSupply(MinecraftClient client, AutoConfig cfg) {
        releaseMoveKeys(client);
        if (autoTriggered && !cfg.supplyChests.isEmpty()) {
            supplyIndex = 0;
            phase = Phase.WAITING_PVP_FOR_SUPPLY;
            waitTicks = 0;
        } else {
            cancel(client);
        }
    }

    private static BlockPos nextPos(List<String> list, int idx) {
        if (idx < 0 || idx >= list.size()) return null;
        return ChestLinker.parsePos(list.get(idx));
    }

    private static boolean walkAndOpen(MinecraftClient client, BlockPos target) {
        ClientPlayerEntity player = client.player;
        Vec3d center = Vec3d.ofCenter(target);
        double dx = center.x - player.getX();
        double dz = center.z - player.getZ();
        double distSq = dx * dx + dz * dz;

        if (distSq > 9.0) {
            float yaw = (float) (Math.toDegrees(Math.atan2(-dx, dz)));
            player.setYaw(yaw);
            client.options.forwardKey.setPressed(true);
            client.options.sprintKey.setPressed(false);
            client.options.jumpKey.setPressed(player.horizontalCollision);
            return false;
        }

        releaseMoveKeys(client);
        if (player.currentScreenHandler instanceof GenericContainerScreenHandler) {
            ChestLinker.recordOpenedChest(client, target);
            return true;
        }
        if (waitTicks % 15 == 0) {
            BlockHitResult hit = new BlockHitResult(center, Direction.UP, target, false);
            client.interactionManager.interactBlock(player, Hand.MAIN_HAND, hit);
        }
        waitTicks++;
        if (waitTicks > 140) {
            player.sendMessage(Text.literal("[WardenAuto] Пропускаю сундук " + ChestLinker.formatPos(target)), true);
            cancel(client);
        }
        return false;
    }

    private static void releaseMoveKeys(MinecraftClient client) {
        if (client == null || client.options == null) return;
        client.options.forwardKey.setPressed(false);
        client.options.sprintKey.setPressed(false);
        client.options.jumpKey.setPressed(false);
    }
}
