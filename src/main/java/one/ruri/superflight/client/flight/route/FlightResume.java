package one.ruri.superflight.client.flight.route;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.world.bridge.PeerServerBridge;
import one.ruri.superflight.client.world.skip.ChunkSkip;
import org.slf4j.Logger;

public final class FlightResume {
    private static final Logger LOG = ModLog.forClass(FlightResume.class);

    private static boolean staleLastTick;
    private static ClientLevel lastLevel;
    private static long lastWriteNs;
    private static FlightResumeRestore.Kind lastKind;
    private static String lastWorldKey;
    private static double lastWrittenX = 0.0 / 0.0;
    private static double lastWrittenY = 0.0 / 0.0;
    private static double lastWrittenZ = 0.0 / 0.0;
    private static boolean checkedThisJoin;

    public static void onLoggingOut() {
        checkedThisJoin = false;
        staleLastTick = false;
        FlightResumeRestore.pending = null;
        FlightResumeRestore.pendingFile = null;
        lastLevel = null;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null && mc.level != null && ChunkSkip.isPositionStale()) {
            write(mc, player, true);
        }
    }

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (mc.level != lastLevel) {
            lastLevel = mc.level;
            staleLastTick = false;
        }

        if (player != null && mc.level != null) {
            boolean stale = ChunkSkip.isPositionStale();
            if (stale) {
                staleLastTick = true;
                long now = System.nanoTime();
                if (now - lastWriteNs >= 1000000000L) {
                    lastWriteNs = now;
                    write(mc, player, false);
                }
            } else if (staleLastTick) {
                staleLastTick = false;
                FlightResumeRestore.deleteQuietly(FlightResumeRestore.fileFor(player.getUUID()));
            }

            if (!checkedThisJoin) {
                checkedThisJoin = FlightResumeRestore.tryRestore(mc, player);
            }
        }
    }

    private static boolean write(Minecraft mc, LocalPlayer player, boolean flush) {
        if (player.level() == null) {
            return false;
        }

        FlightResumeRestore.Kind kind = null;
        String worldKey = null;
        if (mc.getSingleplayerServer() != null) {
            kind = FlightResumeRestore.Kind.SP;
            worldKey = mc.getSingleplayerServer().getWorldData().getLevelName();
        } else {
            int hash = PeerServerBridge.currentWorldHash();
            if (PeerServerBridge.active(mc) && hash != -2147483648) {
                kind = FlightResumeRestore.Kind.PEER;
                worldKey = Integer.toString(hash);
            }
        }

        if (kind != null) {
            lastKind = kind;
            lastWorldKey = worldKey;
        } else if (flush) {
            kind = lastKind;
            worldKey = lastWorldKey;
        }

        if (kind != null && worldKey != null) {
            double x = player.getX();
            double y = player.getY();
            double z = player.getZ();
            if (!flush && !Double.isNaN(lastWrittenX)) {
                double dx = x - lastWrittenX;
                double dy = y - lastWrittenY;
                double dz = z - lastWrittenZ;
                if (dx * dx + dy * dy + dz * dz < 256.0) {
                    return true;
                }
            }

            lastWrittenX = x;
            lastWrittenY = y;
            lastWrittenZ = z;
            String dimension = player.level().dimension().identifier().toString();
            String text = "v2" + System.lineSeparator() + kind.name() + System.lineSeparator()
                    + worldKey.replace('\n', ' ').replace('\r', ' ') + System.lineSeparator() + dimension
                    + System.lineSeparator() + x
                    + System.lineSeparator() + y + System.lineSeparator() + z + System.lineSeparator()
                    + player.getYRot()
                    + System.lineSeparator() + player.getXRot() + System.lineSeparator() + System.currentTimeMillis()
                    + System.lineSeparator();

            try {
                Files.writeString(FlightResumeRestore.fileFor(player.getUUID()), text, StandardCharsets.UTF_8);
                return true;
            } catch (IOException | RuntimeException error) {
                LOG.trace("could not write the flight resume snapshot: {}", error.toString());
                return false;
            }
        } else {
            return false;
        }
    }
}
