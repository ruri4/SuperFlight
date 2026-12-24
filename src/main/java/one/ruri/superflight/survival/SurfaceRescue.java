package one.ruri.superflight.survival;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import one.ruri.superflight.ModLog;
import org.slf4j.Logger;

public final class SurfaceRescue {
    private static final Logger LOG = ModLog.forClass(SurfaceRescue.class);
    private static final double END_VOID_LIFT_Y = 200.0;
    public static final int REASON_SURFACE = 0;
    public static final int REASON_VOID = 1;
    private static final Map<UUID, SurfaceRescue.Request> REQUESTS = new HashMap<>();
    private static final Map<UUID, SurfaceRescue.Prewarm> PREWARMS = new HashMap<>();
    private static long serverTicks;
    private static volatile boolean surfaceTeleportFailed;
    private static volatile String surfaceTeleportFailure = "";
    private static volatile boolean surfaceTeleportLanded;

    private SurfaceRescue() {}

    public static boolean takeSurfaceTeleportFailed() {
        if (!surfaceTeleportFailed) {
            return false;
        }

        surfaceTeleportFailed = false;
        return true;
    }

    public static void prewarm(MinecraftServer server, UUID id, ResourceKey<Level> dimension, double x, double z) {
        if (server != null && id != null && dimension != null) {
            ChunkPos pos = new ChunkPos((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4);
            SurfaceRescue.Prewarm old = PREWARMS.get(id);
            if (old != null && old.dimension.equals(dimension) && old.pos.equals(pos)) {
                old.refreshedAt = serverTicks;
            } else {
                if (old != null) {
                    releasePrewarm(server, old);
                }

                SurfaceRescue.Prewarm p = new SurfaceRescue.Prewarm(dimension, pos, serverTicks);
                PREWARMS.put(id, p);

                try {
                    ServerLevel level = server.getLevel(dimension);
                    if (level != null) {
                        level.getChunkSource().addTicketWithRadius(TicketType.UNKNOWN, pos, 1);
                        LOG.debug("surface tp: prewarm column {} {}", pos.x() << 4, pos.z() << 4);
                    }
                } catch (RuntimeException error) {
                    LOG.debug(
                            "surface tp: prewarm ticket failed for dimension {}: {}",
                            dimension.identifier(),
                            error.toString());
                }
            }
        }
    }

    private static void releasePrewarm(MinecraftServer server, SurfaceRescue.Prewarm p) {
        if (server != null && p != null) {
            try {
                ServerLevel level = server.getLevel(p.dimension);
                if (level != null) {
                    level.getChunkSource().removeTicketWithRadius(TicketType.UNKNOWN, p.pos, 1);
                }
            } catch (RuntimeException error) {
                LOG.debug("surface tp: prewarm ticket release failed: {}", error.toString());
            }
        }
    }

    private static void dropPrewarm(MinecraftServer server, UUID id) {
        SurfaceRescue.Prewarm p = PREWARMS.remove(id);
        if (p != null) {
            releasePrewarm(server, p);
        }
    }

    public static void request(
            MinecraftServer server, UUID id, ResourceKey<Level> dimension, double x, double y, double z, int reason) {
        if (server != null && id != null && dimension != null) {
            int bx = (int) Math.floor(x);
            int bz = (int) Math.floor(z);
            surfaceTeleportFailed = false;
            surfaceTeleportFailure = "";
            dropPrewarm(server, id);
            SurfaceRescue.Request existing = REQUESTS.get(id);
            if (existing == null || existing.x != bx || existing.z != bz) {
                SurfaceRescue.Request request = new SurfaceRescue.Request(id, dimension, bx, bz, reason);
                REQUESTS.put(id, request);
                armTicket(server, request);
                LOG.debug("surface tp: requested column {} {} (point to point)", bx, bz);
            }
        }
    }

    public static boolean takeSurfaceTeleportLanded() {
        if (!surfaceTeleportLanded) {
            return false;
        }

        surfaceTeleportLanded = false;
        return true;
    }

    private static void armTicket(MinecraftServer server, SurfaceRescue.Request request) {
        try {
            ServerLevel level = server.getLevel(request.dimension);
            if (level == null) {
                return;
            }

            ChunkPos pos = new ChunkPos(request.x >> 4, request.z >> 4);
            request.ticket = pos;
            level.getChunkSource().addTicketWithRadius(TicketType.UNKNOWN, pos, 1);
        } catch (RuntimeException error) {
            LOG.debug("surface tp: ticket arm failed for column {},{}: {}", request.x, request.z, error.toString());
        }
    }

    private static void releaseTicket(MinecraftServer server, SurfaceRescue.Request request) {
        if (request.ticket != null) {
            try {
                ServerLevel level = server.getLevel(request.dimension);
                if (level != null) {
                    level.getChunkSource().removeTicketWithRadius(TicketType.UNKNOWN, request.ticket, 1);
                }
            } catch (RuntimeException error) {
                LOG.debug(
                        "surface tp: ticket release failed for column {},{}: {}",
                        request.x,
                        request.z,
                        error.toString());
            }

            request.ticket = null;
        }
    }

    private static double survivalTargetY(ServerLevel level, int x, int z, int reason) {
        if (level.dimension() == Level.NETHER) {
            return netherTargetY(level, x, z);
        }

        if (level.dimension() == Level.END && reason == 1) {
            return Math.min(200.0, (level.getMaxY() + 1) - 2.0);
        }

        if (level.hasChunkAt(new BlockPos(x, 0, z))) {
            int height = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (height > level.getMinY() + 1 && height < (level.getMaxY() + 1)) {
                return Math.min(height + 1.0, (level.getMaxY() + 1) - 2.0);
            }
        }

        for (int radius = 1; radius <= 8; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == radius) {
                        BlockPos ring = new BlockPos(x + dx, 0, z + dz);
                        if (level.hasChunkAt(ring)) {
                            int height = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, ring.getX(), ring.getZ());
                            if (height > level.getMinY() + 1 && height < (level.getMaxY() + 1)) {
                                return Math.min(height + 1.0, (level.getMaxY() + 1) - 2.0);
                            }
                        }
                    }
                }
            }
        }

        return level.dimension() == Level.END ? Math.min(200.0, (level.getMaxY() + 1) - 2.0) : 0.0 / 0.0;
    }

    private static double netherTargetY(ServerLevel level, int x, int z) {
        BlockPos base = new BlockPos(x, 0, z);
        if (!level.hasChunkAt(base)) {
            return 0.0 / 0.0;
        }

        int min = level.getMinY() + 1;
        int max = (level.getMaxY() + 1) - 3;

        for (int y = max; y >= min; y--) {
            BlockPos below = new BlockPos(x, y - 1, z);
            BlockPos feet = new BlockPos(x, y, z);
            BlockPos head = new BlockPos(x, y + 1, z);
            BlockState belowState = level.getBlockState(below);
            if (!belowState.getCollisionShape(level, below).isEmpty()
                    && belowState.getFluidState().isEmpty()) {
                BlockState feetState = level.getBlockState(feet);
                if (feetState.getCollisionShape(level, feet).isEmpty()
                        && feetState.getFluidState().isEmpty()) {
                    BlockState headState = level.getBlockState(head);
                    if (headState.getCollisionShape(level, head).isEmpty()) {
                        return y + 0.1;
                    }
                }
            }
        }

        return 0.0 / 0.0;
    }

    public static void onServerTick(MinecraftServer server) {
        if (server != null) {
            serverTicks++;
            if (!PREWARMS.isEmpty()) {
                Iterator<Entry<UUID, SurfaceRescue.Prewarm>> pi =
                        PREWARMS.entrySet().iterator();

                while (pi.hasNext()) {
                    SurfaceRescue.Prewarm p = pi.next().getValue();
                    if (serverTicks - p.refreshedAt > 100L) {
                        releasePrewarm(server, p);
                        pi.remove();
                    }
                }
            }

            if (!REQUESTS.isEmpty()) {
                Iterator<Entry<UUID, SurfaceRescue.Request>> iterator =
                        REQUESTS.entrySet().iterator();

                while (iterator.hasNext()) {
                    SurfaceRescue.Request request = iterator.next().getValue();
                    ServerPlayer player = server.getPlayerList().getPlayer(request.id);
                    ServerLevel level = server.getLevel(request.dimension);
                    if (player == null || level == null) {
                        surfaceTeleportFailed = true;
                        surfaceTeleportFailure = "player/level unavailable";
                        releaseTicket(server, request);
                        iterator.remove();
                    } else if (player.isPassenger()) {
                        surfaceTeleportFailed = true;
                        surfaceTeleportFailure = "player is riding";
                        releaseTicket(server, request);
                        iterator.remove();
                    } else if (level.getChunkSource().getChunkNow(request.x >> 4, request.z >> 4) == null) {
                        armTicket(server, request);
                    } else {
                        BlockPos column = new BlockPos(request.x, 0, request.z);
                        if (level.hasChunkAt(column)) {
                            double targetY = survivalTargetY(level, request.x, request.z, request.reason);
                            if (Double.isNaN(targetY)) {
                                LOG.info("surface tp: no safe target at {} {}", request.x, request.z);
                                surfaceTeleportFailed = true;
                                surfaceTeleportFailure = "no safe surface";
                                releaseTicket(server, request);
                                iterator.remove();
                            } else {
                                float yaw = player.getYRot();
                                float pitch = player.getXRot();
                                List<Entity> passengers = PassengerSync.snapshot(player);
                                player.connection.teleport(request.x + 0.5, targetY, request.z + 0.5, yaw, pitch);
                                PassengerSync.moveWithCarrier(
                                        player,
                                        level,
                                        passengers,
                                        request.x + 0.5,
                                        targetY,
                                        request.z + 0.5,
                                        yaw,
                                        pitch,
                                        true);
                                surfaceTeleportFailed = false;
                                surfaceTeleportFailure = "";
                                surfaceTeleportLanded = true;
                                LOG.debug(
                                        "surface tp: teleported the player to y={} at {} {}",
                                        new Object[] {String.format("%.1f", targetY), request.x, request.z});
                                releaseTicket(server, request);
                                iterator.remove();
                            }
                        }
                    }
                }
            }
        }
    }

    public static void onLoggedOut(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (server != null) {
            dropPrewarm(server, player.getUUID());
        }

        SurfaceRescue.Request request = REQUESTS.remove(player.getUUID());
        if (request != null && server != null) {
            releaseTicket(server, request);
        }
    }

    public static void onServerStopped(MinecraftServer server) {
        REQUESTS.clear();
        PREWARMS.clear();
        surfaceTeleportFailed = false;
        surfaceTeleportFailure = "";
    }

    private static final class Prewarm {
        final ResourceKey<Level> dimension;
        final ChunkPos pos;
        long refreshedAt;

        Prewarm(ResourceKey<Level> dimension, ChunkPos pos, long refreshedAt) {
            this.dimension = dimension;
            this.pos = pos;
            this.refreshedAt = refreshedAt;
        }
    }

    private static final class Request {
        final UUID id;
        final ResourceKey<Level> dimension;
        final int x;
        final int z;
        final int reason;
        ChunkPos ticket;

        Request(UUID id, ResourceKey<Level> dimension, int x, int z, int reason) {
            this.id = id;
            this.dimension = dimension;
            this.x = x;
            this.z = z;
            this.reason = reason;
        }
    }
}
