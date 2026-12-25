package one.ruri.superflight.client.world.bridge;

import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.mixin.ServerMoveBookkeepingAccessor;
import one.ruri.superflight.survival.guard.PassengerSync;
import org.slf4j.Logger;

final class LocalPlayerSync {
    private static final Logger LOG = ModLog.forClass(LocalPlayerSync.class);

    private volatile boolean syncPending;
    private volatile double syncX;
    private volatile double syncY;
    private volatile double syncZ;
    private volatile UUID syncPlayerId;
    private volatile ResourceKey<Level> syncDimension;
    private volatile int syncRequested;
    private volatile int syncDone;
    private volatile float syncYaw;
    private volatile float syncPitch;
    private int syncWaitTicks;
    private volatile boolean resumePending;
    private volatile double resumeX;
    private volatile double resumeY;
    private volatile double resumeZ;
    private volatile float resumeYaw;
    private volatile float resumePitch;
    private volatile UUID resumePlayerId;
    private volatile ResourceKey<Level> resumeDimension;
    private int resumeWaitTicks;

    // Only the client thread writes syncRequested, the server thread reads it.
    @SuppressWarnings("NonAtomicVolatileUpdate")
    boolean request(LocalPlayer player) {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server == null || player == null) {
            return false;
        }
        this.syncX = player.getX();
        this.syncY = player.getY();
        this.syncZ = player.getZ();
        this.syncYaw = player.getYRot();
        this.syncPitch = player.getXRot();
        this.syncPlayerId = player.getUUID();
        this.syncDimension = player.level().dimension();
        this.syncRequested++;
        this.syncPending = true;
        this.syncWaitTicks = 0;
        return true;
    }

    boolean pending() {
        return this.syncPending;
    }

    void cancel() {
        this.syncPending = false;
        this.syncWaitTicks = 0;
        this.syncRequested = this.syncDone;
    }

    boolean resumeAt(LocalPlayer player, double x, double y, double z, float yaw, float pitch) {
        if (player == null || player.level() == null) {
            return false;
        }
        this.resumeX = x;
        this.resumeY = y;
        this.resumeZ = z;
        this.resumeYaw = yaw;
        this.resumePitch = pitch;
        this.resumePlayerId = player.getUUID();
        this.resumeDimension = player.level().dimension();
        this.resumeWaitTicks = 0;
        this.resumePending = true;
        return true;
    }

    void tick(MinecraftServer server) {
        if (server == null) {
            this.syncPending = false;
            return;
        }
        this.pumpResume(server);
        this.pumpSync(server);
    }

    private void pumpResume(MinecraftServer server) {
        if (!this.resumePending) {
            return;
        }
        if (++this.resumeWaitTicks > 600) {
            this.resumePending = false;
            return;
        }
        UUID id = this.resumePlayerId;
        ResourceKey<Level> dimension = this.resumeDimension;
        if (id == null || dimension == null) {
            this.resumePending = false;
            return;
        }
        ServerLevel level = server.getLevel(dimension);
        if (level == null) {
            this.resumePending = false;
            return;
        }
        int chunkX = Mth.floor(this.resumeX) >> 4;
        int chunkZ = Mth.floor(this.resumeZ) >> 4;
        if (level.getChunkSource().getChunkNow(chunkX, chunkZ) == null) {
            level.getChunkSource().addTicketWithRadius(TicketType.UNKNOWN, new ChunkPos(chunkX, chunkZ), 0);
            return;
        }
        ServerPlayer serverPlayer = server.getPlayerList().getPlayer(id);
        if (serverPlayer == null) {
            return;
        }
        this.resumePending = false;
        try {
            serverPlayer.setDeltaMovement(0.0, 0.0, 0.0);
            serverPlayer.fallDistance = 0.0F;
            List<Entity> resumePassengers = PassengerSync.snapshot(serverPlayer);
            serverPlayer.connection.teleport(
                    this.resumeX, this.resumeY, this.resumeZ, this.resumeYaw, this.resumePitch);
            PassengerSync.moveWithCarrier(
                    serverPlayer,
                    level,
                    resumePassengers,
                    this.resumeX,
                    this.resumeY,
                    this.resumeZ,
                    this.resumeYaw,
                    this.resumePitch,
                    true);
        } catch (RuntimeException error) {
            LOG.debug("resume flight failed: {}", error.toString());
        }
    }

    private void pumpSync(MinecraftServer server) {
        if (!this.syncPending) {
            return;
        }
        if (++this.syncWaitTicks > 600) {
            this.syncPending = false;
            this.syncWaitTicks = 0;
            return;
        }
        UUID id = this.syncPlayerId;
        ResourceKey<Level> dimension = this.syncDimension;
        if (id == null || dimension == null) {
            this.syncPending = false;
            return;
        }
        ServerLevel level = server.getLevel(dimension);
        if (level == null) {
            this.syncPending = false;
            return;
        }
        int cx = Mth.floor(this.syncX) >> 4;
        int cz = Mth.floor(this.syncZ) >> 4;
        if (level.getChunkSource().getChunkNow(cx, cz) == null) {
            level.getChunkSource().addTicketWithRadius(TicketType.UNKNOWN, new ChunkPos(cx, cz), 0);
            return;
        }
        ServerPlayer serverPlayer = server.getPlayerList().getPlayer(id);
        if (serverPlayer == null) {
            this.syncPending = false;
            return;
        }
        int requested = this.syncRequested;
        try {
            serverPlayer.setPos(this.syncX, this.syncY, this.syncZ);
            serverPlayer.setYRot(this.syncYaw);
            serverPlayer.setXRot(this.syncPitch);
            resetMoveBookkeeping(serverPlayer, this.syncX, this.syncY, this.syncZ);
            PassengerSync.moveWithCarrier(
                    serverPlayer,
                    level,
                    PassengerSync.snapshot(serverPlayer),
                    this.syncX,
                    this.syncY,
                    this.syncZ,
                    this.syncYaw,
                    this.syncPitch,
                    false);
            this.syncDone = requested;
            this.syncPending = this.syncRequested != requested;
        } catch (RuntimeException error) {
            LOG.debug("player position sync failed: {}", error.toString());
        }
    }

    private static void resetMoveBookkeeping(ServerPlayer serverPlayer, double x, double y, double z) {
        Object listener = serverPlayer.connection;
        if (listener == null) {
            return;
        }
        if (listener instanceof ServerMoveBookkeepingAccessor accessor) {
            accessor.superflight$setFirstGoodX(x);
            accessor.superflight$setFirstGoodY(y);
            accessor.superflight$setFirstGoodZ(z);
            accessor.superflight$setLastGoodX(x);
            accessor.superflight$setLastGoodY(y);
            accessor.superflight$setLastGoodZ(z);
            return;
        }
        resetMoveField(listener, x, "firstGoodX");
        resetMoveField(listener, y, "firstGoodY");
        resetMoveField(listener, z, "firstGoodZ");
        resetMoveField(listener, x, "lastGoodX");
        resetMoveField(listener, y, "lastGoodY");
        resetMoveField(listener, z, "lastGoodZ");
    }

    private static void resetMoveField(Object target, double value, String name) {
        for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                field.setDouble(target, value);
                return;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                LOG.trace("move bookkeeping field {} not present: {}", name, error.toString());
            }
        }
    }
}
