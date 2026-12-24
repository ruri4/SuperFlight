package one.ruri.superflight.server.world.skip;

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
import one.ruri.superflight.ModLog;
import one.ruri.superflight.survival.PassengerSync;
import org.slf4j.Logger;

public final class SurfaceRescue {
    private static final Logger LOG = ModLog.forClass(SurfaceRescue.class);
    private static final long REQUEST_EXPIRY_TICKS = 100L;
    public static final int REASON_SURFACE = 0;
    public static final int REASON_VOID = 1;
    private static final Map<UUID, SurfaceRescue.Request> REQUESTS = new HashMap<>();
    private static long serverTicks;

    @FunctionalInterface
    public interface Outcome {
        void done(boolean landed);
    }

    private SurfaceRescue() {}

    public static void prewarm(MinecraftServer server, UUID id, ResourceKey<Level> dimension, double x, double z) {
        SurfacePrewarm.request(server, id, dimension, x, z, serverTicks);
    }

    public static void request(
            MinecraftServer server,
            UUID id,
            ResourceKey<Level> dimension,
            double x,
            double y,
            double z,
            int reason,
            Outcome outcome) {
        if (server == null || id == null || dimension == null) {
            return;
        }

        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        SurfacePrewarm.drop(server, id);
        SurfaceRescue.Request existing = REQUESTS.get(id);
        if (existing != null && existing.dimension.equals(dimension) && existing.x == bx && existing.z == bz) {
            existing.outcome = outcome;
            existing.refreshedAt = serverTicks;
            return;
        }

        if (existing != null) {
            releaseTicket(server, existing);
        }

        SurfaceRescue.Request request = new SurfaceRescue.Request(id, dimension, bx, bz, reason, outcome, serverTicks);
        REQUESTS.put(id, request);
        armTicket(server, request);
        LOG.debug("surface tp: requested column {} {} (point to point)", bx, bz);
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

    public static void onServerTick(MinecraftServer server) {
        if (server == null) {
            return;
        }

        serverTicks++;
        SurfacePrewarm.expire(server, serverTicks);
        processRequests(server);
    }

    private static void processRequests(MinecraftServer server) {
        if (REQUESTS.isEmpty()) {
            return;
        }

        Iterator<Entry<UUID, SurfaceRescue.Request>> iterator =
                REQUESTS.entrySet().iterator();
        while (iterator.hasNext()) {
            if (handleRequest(server, iterator.next().getValue())) {
                iterator.remove();
            }
        }
    }

    private static boolean handleRequest(MinecraftServer server, SurfaceRescue.Request request) {
        if (serverTicks - request.refreshedAt > REQUEST_EXPIRY_TICKS) {
            LOG.debug("surface tp: expired request for column {} {}", request.x, request.z);
            releaseTicket(server, request);
            return true;
        }

        ServerPlayer player = server.getPlayerList().getPlayer(request.id);
        ServerLevel level = server.getLevel(request.dimension);
        if (player == null || level == null) {
            failRequest(server, request, "player/level unavailable");
            return true;
        }

        if (player.isPassenger()) {
            failRequest(server, request, "player is riding");
            return true;
        }

        if (level.getChunkSource().getChunkNow(request.x >> 4, request.z >> 4) == null) {
            armTicket(server, request);
            return false;
        }

        if (!level.hasChunkAt(new BlockPos(request.x, 0, request.z))) {
            return false;
        }

        return teleportToSurface(server, player, level, request);
    }

    private static boolean teleportToSurface(
            MinecraftServer server, ServerPlayer player, ServerLevel level, SurfaceRescue.Request request) {
        double targetY = RescueTarget.height(level, request.x, request.z, request.reason);
        if (Double.isNaN(targetY)) {
            LOG.info("surface tp: no safe target at {} {}", request.x, request.z);
            failRequest(server, request, "no safe surface");
            return true;
        }

        float yaw = player.getYRot();
        float pitch = player.getXRot();
        List<Entity> passengers = PassengerSync.snapshot(player);
        player.connection.teleport(request.x + 0.5, targetY, request.z + 0.5, yaw, pitch);
        PassengerSync.moveWithCarrier(
                player, level, passengers, request.x + 0.5, targetY, request.z + 0.5, yaw, pitch, true);
        LOG.debug(
                "surface tp: teleported the player to y={} at {} {}",
                String.format("%.1f", targetY),
                request.x,
                request.z);
        releaseTicket(server, request);
        request.outcome.done(true);
        return true;
    }

    private static void failRequest(MinecraftServer server, SurfaceRescue.Request request, String reason) {
        LOG.debug("surface tp: failed for column {} {}: {}", request.x, request.z, reason);
        releaseTicket(server, request);
        request.outcome.done(false);
    }

    public static void onLoggedOut(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (server != null) {
            SurfacePrewarm.drop(server, player.getUUID());
        }

        SurfaceRescue.Request request = REQUESTS.remove(player.getUUID());
        if (request != null && server != null) {
            releaseTicket(server, request);
        }
    }

    public static void onServerStopped(MinecraftServer server) {
        REQUESTS.clear();
        SurfacePrewarm.clear();
    }

    private static final class Request {
        final UUID id;
        final ResourceKey<Level> dimension;
        final int x;
        final int z;
        final int reason;
        Outcome outcome;
        long refreshedAt;
        ChunkPos ticket;

        Request(UUID id, ResourceKey<Level> dimension, int x, int z, int reason, Outcome outcome, long refreshedAt) {
            this.id = id;
            this.dimension = dimension;
            this.x = x;
            this.z = z;
            this.reason = reason;
            this.outcome = outcome;
            this.refreshedAt = refreshedAt;
        }
    }
}
