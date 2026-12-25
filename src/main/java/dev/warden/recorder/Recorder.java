package dev.warden.recorder;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Writes one CSV row per client tick. The hot path reuses its buffers. */
final class Recorder {
    // actionEvent bit mask; keep in sync with analyze.py
    private static final int ATTACK = 1, USE = 2, JUMP = 4, SNEAK = 8,
            SLOT = 16, DROP = 32, SCREEN_OPEN = 64, SCREEN_CLOSE = 128;
    private static final int FLUSH_EVERY = 200;
    private static final Logger LOG = LoggerFactory.getLogger("warden-recorder");

    private final Path file;
    private final StringBuilder line = new StringBuilder(96);
    private final char[] chars = new char[128];

    private BufferedWriter out;
    private LocalPlayer lastPlayer;
    private long tick;
    private float lastYaw, lastPitch;
    private double lastX, lastZ;
    private int lastKeys, lastSlot;
    private boolean lastScreen;

    Recorder(Path file) {
        this.file = file;
    }

    synchronized boolean isRecording() {
        return out != null;
    }

    synchronized String start() {
        if (out != null) return "Already recording";
        try {
            Files.createDirectories(file.getParent());
            boolean header = !Files.exists(file) || Files.size(file) == 0;
            out = Files.newBufferedWriter(file, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            if (header) {
                out.write("tick,deltaYaw,deltaPitch,isMoving,isSprinting,screenOpen,actionEvent\n");
            }
            tick = 0;
            lastPlayer = null;
            return "Recording started";
        } catch (IOException e) {
            fail(e);
            return "Cannot open samples.csv, see log";
        }
    }

    synchronized String stop() {
        if (out == null) return "Not recording";
        try {
            out.close();
            return "Recording saved";
        } catch (IOException e) {
            LOG.error("Failed to close {}", file, e);
            return "Error while saving, see log";
        } finally {
            out = null;
            lastPlayer = null;
        }
    }

    synchronized void tick(Minecraft client) {
        if (out == null) return;
        LocalPlayer player = client.player;
        if (player == null) {
            lastPlayer = null;
            return;
        }
        float yaw = player.getYRot();
        float pitch = player.getXRot();
        double x = player.getX();
        double z = player.getZ();
        int keys = keys(client.options);
        int slot = player.getInventory().getSelectedSlot();
        boolean screen = client.screen != null;

        // First tick, respawn or dimension change: only take a baseline.
        if (player == lastPlayer) {
            double dx = x - lastX, dz = z - lastZ;
            int event = keys & ~lastKeys; // newly pressed only
            if (slot != lastSlot) event |= SLOT;
            if (screen != lastScreen) event |= screen ? SCREEN_OPEN : SCREEN_CLOSE;

            line.setLength(0);
            line.append(tick++).append(',');
            appendFixed(Mth.wrapDegrees(yaw - lastYaw));
            line.append(',');
            appendFixed(pitch - lastPitch);
            line.append(',').append(dx * dx + dz * dz > 1.0e-5 ? '1' : '0')
                    .append(',').append(player.isSprinting() ? '1' : '0')
                    .append(',').append(screen ? '1' : '0')
                    .append(',').append(event).append('\n');
            write();
        }

        lastPlayer = player;
        lastYaw = yaw;
        lastPitch = pitch;
        lastX = x;
        lastZ = z;
        lastKeys = keys;
        lastSlot = slot;
        lastScreen = screen;
    }

    private static int keys(Options o) {
        int k = 0;
        if (o.keyAttack.isDown()) k |= ATTACK;
        if (o.keyUse.isDown()) k |= USE;
        if (o.keyJump.isDown()) k |= JUMP;
        if (o.keyShift.isDown()) k |= SNEAK;
        if (o.keyDrop.isDown()) k |= DROP;
        return k;
    }

    /** Four decimals without String.format or boxing. */
    private void appendFixed(float value) {
        long scaled = Math.round(value * 10_000.0);
        if (scaled < 0) {
            line.append('-');
            scaled = -scaled;
        }
        line.append(scaled / 10_000).append('.');
        long frac = scaled % 10_000;
        for (long d = 1000; d > 0; d /= 10) {
            line.append((char) ('0' + frac / d % 10));
        }
    }

    private void write() {
        try {
            int n = line.length();
            line.getChars(0, n, chars, 0);
            out.write(chars, 0, n);
            if (tick % FLUSH_EVERY == 0) out.flush();
        } catch (IOException e) {
            fail(e);
        }
    }

    private void fail(IOException e) {
        LOG.error("Recording stopped: {}", file, e);
        if (out != null) stop();
    }
}
