package wardenauto;

import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.enums.ChestType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public final class ChestLinker {
    public enum BindMode { NONE, SUPPLY, STORAGE }

    private static BindMode pendingMode = BindMode.NONE;
    private static BlockPos lastOpenedPos = null;

    private ChestLinker() {
    }

    public static void armBind(MinecraftClient client, BindMode mode) {
        pendingMode = mode;
        if (client.player != null) {
            String label = mode == BindMode.SUPPLY ? "ЗАПАСОВ" : "СКЛАДА";
            client.player.sendMessage(
                    Text.literal("[WardenAuto] Посмотри на сундук или открой его — привяжу как сундук " + label),
                    true
            );
        }
    }

    public static void recordOpenedChest(BlockPos pos) {
        if (pos != null) {
            lastOpenedPos = pos.toImmutable();
            if (pendingMode != BindMode.NONE) {
                bindPos(null, lastOpenedPos, pendingMode);
                pendingMode = BindMode.NONE;
            }
        }
    }

    public static BlockPos getTargetChestPos(MinecraftClient client) {
        if (client.crosshairTarget != null && client.crosshairTarget.getType() == HitResult.Type.BLOCK) {
            BlockHitResult hit = (BlockHitResult) client.crosshairTarget;
            BlockPos pos = hit.getBlockPos();
            if (isChest(client, pos)) {
                return normalizeDoubleChest(client, pos);
            }
        }
        return lastOpenedPos;
    }

    public static void bindTargeted(MinecraftClient client, BindMode mode) {
        BlockPos pos = getTargetChestPos(client);
        if (pos == null) {
            if (client.player != null) {
                client.player.sendMessage(
                        Text.literal("[WardenAuto] Наведи прицел на сундук или сначала открой его"),
                        true
                );
            }
            return;
        }
        bindPos(client, pos, mode);
    }

    private static void bindPos(MinecraftClient client, BlockPos rawPos, BindMode mode) {
        BlockPos pos = normalizeDoubleChest(client, rawPos);
        String key = formatPos(pos);
        AutoConfig cfg = AutoConfig.get();

        if (mode == BindMode.SUPPLY) {
            cfg.supplyChest = key;
            cfg.storageChests.remove(key);
            AutoConfig.save();
            if (client != null && client.player != null) {
                client.player.sendMessage(Text.literal("[WardenAuto] Сундук запасов привязан: " + key), true);
            }
        } else if (mode == BindMode.STORAGE) {
            if (!cfg.storageChests.contains(key)) {
                cfg.storageChests.add(key);
            }
            if (key.equals(cfg.supplyChest)) {
                cfg.supplyChest = "";
            }
            AutoConfig.save();
            if (client != null && client.player != null) {
                client.player.sendMessage(Text.literal("[WardenAuto] Сундук склада добавлен: " + key), true);
            }
        }
    }

    public static void removeStorageChest(String key) {
        AutoConfig.get().storageChests.remove(key);
        AutoConfig.save();
    }

    public static void clearSupplyChest() {
        AutoConfig.get().supplyChest = "";
        AutoConfig.save();
    }

    public static String formatPos(BlockPos pos) {
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    public static BlockPos parsePos(String key) {
        if (key == null || key.isBlank()) {
            return null;
        }
        String[] parts = key.split(",");
        if (parts.length != 3) {
            return null;
        }
        try {
            return new BlockPos(
                    Integer.parseInt(parts[0].trim()),
                    Integer.parseInt(parts[1].trim()),
                    Integer.parseInt(parts[2].trim())
            );
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static boolean isChest(MinecraftClient client, BlockPos pos) {
        if (client.world == null) {
            return false;
        }
        return client.world.getBlockState(pos).getBlock() instanceof ChestBlock;
    }

    private static BlockPos normalizeDoubleChest(MinecraftClient client, BlockPos pos) {
        if (client == null || client.world == null) {
            return pos;
        }
        BlockState state = client.world.getBlockState(pos);
        if (!(state.getBlock() instanceof ChestBlock) || !state.contains(ChestBlock.CHEST_TYPE)) {
            return pos;
        }
        ChestType type = state.get(ChestBlock.CHEST_TYPE);
        if (type == ChestType.SINGLE) {
            return pos;
        }
        Direction facing = state.get(ChestBlock.FACING);
        BlockPos other = type == ChestType.LEFT ? pos.offset(facing.rotateYClockwise()) : pos.offset(facing.rotateYCounterclockwise());
        if (pos.getX() < other.getX() || (pos.getX() == other.getX() && (pos.getY() < other.getY()
                || (pos.getY() == other.getY() && pos.getZ() < other.getZ())))) {
            return pos;
        }
        return other;
    }
}
