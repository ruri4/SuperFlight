package one.ruri.superflight.client.flight;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.world.PeerServerBridge;
import one.ruri.superflight.client.world.ServerBridge;
import one.ruri.superflight.client.world.skip.ChunkSkip;
import org.slf4j.Logger;

public final class FlightResume {
    private static final Logger LOG = ModLog.forClass(FlightResume.class);
    private static final Path LEGACY_FILE =
            FabricLoader.getInstance().getConfigDir().resolve("superflight-flight-resume.txt");
    private static final long MAX_AGE_MS = 43200000L;
    private static final long WRITE_INTERVAL_NS = 1000000000L;
    private static final int RESTORE_TIMEOUT_TICKS = 400;
    private static final double MIN_RESTORE_DISTANCE = 32.0;
    private static final String MAGIC = "v2";
    private static boolean staleLastTick;
    private static ClientLevel lastLevel;
    private static long lastWriteNs;
    private static FlightResume.Kind lastKind;
    private static String lastWorldKey;
    private static double lastWrittenX = 0.0 / 0.0;
    private static double lastWrittenY = 0.0 / 0.0;
    private static double lastWrittenZ = 0.0 / 0.0;
    private static boolean checkedThisJoin;
    private static FlightResume.Saved pending;
    private static Path pendingFile;
    private static int restoreTicks;

    private static Path fileFor(UUID id) {
        return FabricLoader.getInstance().getConfigDir().resolve("superflight-flight-resume-" + id + ".txt");
    }

    public static void onLoggingOut() {
        checkedThisJoin = false;
        staleLastTick = false;
        pending = null;
        pendingFile = null;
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
                deleteQuietly(fileFor(player.getUUID()));
            }

            if (!checkedThisJoin) {
                checkedThisJoin = tryRestore(mc, player);
            }
        }
    }

    private static boolean write(Minecraft mc, LocalPlayer player, boolean flush) {
        if (player.level() == null) {
            return false;
        }

        FlightResume.Kind kind = null;
        String worldKey = null;
        if (mc.getSingleplayerServer() != null) {
            kind = FlightResume.Kind.SP;
            worldKey = mc.getSingleplayerServer().getWorldData().getLevelName();
        } else {
            int hash = PeerServerBridge.currentWorldHash();
            if (PeerServerBridge.active(mc) && hash != -2147483648) {
                kind = FlightResume.Kind.PEER;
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
                Files.writeString(fileFor(player.getUUID()), text, StandardCharsets.UTF_8);
                return true;
            } catch (IOException | RuntimeException error) {
                LOG.trace("could not write the flight resume snapshot: {}", error.toString());
                return false;
            }
        } else {
            return false;
        }
    }

    private static boolean tryRestore(Minecraft mc, LocalPlayer player) {
        if (pending == null && pendingFile == null) {
            Path own = fileFor(player.getUUID());
            FlightResume.Saved snapshot = null;
            if (Files.exists(own)) {
                snapshot = read(own);
                if (snapshot == null) {
                    deleteQuietly(own);
                }
            }

            pendingFile = snapshot != null ? own : null;
            if (snapshot == null && Files.exists(LEGACY_FILE)) {
                snapshot = read(LEGACY_FILE);
                pendingFile = LEGACY_FILE;
                if (snapshot == null) {
                    deleteQuietly(LEGACY_FILE);
                }
            }

            if (snapshot == null) {
                return true;
            }

            pending = snapshot;
            restoreTicks = 0;
        }

        FlightResume.Saved saved = pending;
        if (saved == null) {
            return true;
        }

        if (++restoreTicks > 400) {
            finish("timed out waiting for the world or the peer bridge");
            return true;
        }

        if (System.currentTimeMillis() - saved.savedAt > 43200000L) {
            finish("snapshot too old");
            return true;
        }

        if (mc.level != null && player.level() != null) {
            String dimension = player.level().dimension().identifier().toString();
            if (!dimension.equals(saved.dimension)) {
                finish("dimension changed");
                return true;
            }

            if (saved.kind == FlightResume.Kind.SP) {
                if (mc.getSingleplayerServer() == null) {
                    finish("not the same single player world");
                    return true;
                }

                if (!saved.worldKey.equals(
                        mc.getSingleplayerServer().getWorldData().getLevelName())) {
                    finish("world changed");
                    return true;
                }
            } else {
                if (mc.getSingleplayerServer() != null) {
                    finish("single player now");
                    return true;
                }

                if (!PeerServerBridge.active(mc)) {
                    return false;
                }

                int hash = PeerServerBridge.currentWorldHash();
                if (hash == -2147483648) {
                    return false;
                }

                if (!Integer.toString(hash).equals(saved.worldKey)) {
                    finish("world changed");
                    return true;
                }
            }

            double dx = player.getX() - saved.x;
            double dy = player.getY() - saved.y;
            double dz = player.getZ() - saved.z;
            if (dx * dx + dy * dy + dz * dz < 1024.0) {
                finish("already at the flight position");
                return true;
            } else {
                ServerBridge bridge = ServerBridge.current(mc);
                if (bridge != null
                        && bridge.resumeFlightAt(player, saved.x, saved.y, saved.z, saved.yaw, saved.pitch)) {
                    finish(null);
                    return true;
                } else {
                    return false;
                }
            }
        } else {
            return false;
        }
    }

    private static void finish(String reason) {
        pending = null;
        if (pendingFile != null) {
            deleteQuietly(pendingFile);
            pendingFile = null;
        }
    }

    private static FlightResume.Saved read(Path path) {
        try {
            List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
            if (!lines.isEmpty() && !lines.get(0).trim().isEmpty()) {
                FlightResume.Saved saved = new FlightResume.Saved();
                if ("v2".equals(lines.get(0).trim())) {
                    if (lines.size() < 10) {
                        return null;
                    }

                    saved.kind = FlightResume.Kind.valueOf(lines.get(1).trim());
                    saved.worldKey = lines.get(2).trim();
                    saved.dimension = lines.get(3).trim();
                    saved.x = Double.parseDouble(lines.get(4).trim());
                    saved.y = Double.parseDouble(lines.get(5).trim());
                    saved.z = Double.parseDouble(lines.get(6).trim());
                    saved.yaw = Float.parseFloat(lines.get(7).trim());
                    saved.pitch = Float.parseFloat(lines.get(8).trim());
                    saved.savedAt = Long.parseLong(lines.get(9).trim());
                } else {
                    if (lines.size() < 6) {
                        return null;
                    }

                    saved.kind = FlightResume.Kind.SP;
                    saved.worldKey = lines.get(0).trim();
                    saved.dimension = lines.get(1).trim();
                    saved.x = Double.parseDouble(lines.get(2).trim());
                    saved.y = Double.parseDouble(lines.get(3).trim());
                    saved.z = Double.parseDouble(lines.get(4).trim());
                    saved.yaw = 0.0F;
                    saved.pitch = 0.0F;
                    saved.savedAt = Long.parseLong(lines.get(5).trim());
                }

                return saved;
            } else {
                return null;
            }
        } catch (IOException | RuntimeException ignored) {
            // Missing or corrupt snapshots are treated as no saved flight.
            return null;
        }
    }

    private static void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException error) {
            LOG.debug("could not delete the flight resume snapshot {}: {}", path, error.toString());
        }
    }

    private enum Kind {
        SP,
        PEER;
    }

    private static final class Saved {
        FlightResume.Kind kind;
        String worldKey;
        String dimension;
        double x;
        double y;
        double z;
        float yaw;
        float pitch;
        long savedAt;
    }
}
