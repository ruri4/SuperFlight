package one.ruri.superflight.client.world;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.server.world.skip.PathSurfaceProbe;
import one.ruri.superflight.server.world.skip.SurfaceRescue;
import one.ruri.superflight.survival.BodyGuard;
import org.slf4j.Logger;

final class LocalServerBridge implements ServerBridge {
    static final LocalServerBridge INSTANCE = new LocalServerBridge();
    private static final Logger LOG = ModLog.forClass(LocalServerBridge.class);

    private final LocalPlayerSync playerSync = new LocalPlayerSync();
    private final LocalViewDistance viewDistance = new LocalViewDistance();
    private final AtomicReference<RescueResult> rescueResult = new AtomicReference<>(RescueResult.NONE);
    private final ResendGate bodyProtectGate = new ResendGate();
    private final ResendGate bodyDamageProtectGate = new ResendGate();

    @Override
    public boolean local() {
        return true;
    }

    @Override
    public boolean canReanchor() {
        return true;
    }

    static ServerPlayer serverPlayer(LocalPlayer player) {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        return server == null || player == null ? null : server.getPlayerList().getPlayer(player.getUUID());
    }

    private ServerLevel level(LocalPlayer player) {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        return server != null && player != null ? server.getLevel(player.level().dimension()) : null;
    }

    @Override
    public boolean hasOtherPlayers(LocalPlayer player) {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server == null) {
            return false;
        }
        for (ServerPlayer candidate : server.getPlayerList().getPlayers()) {
            if (player == null || !candidate.getUUID().equals(player.getUUID())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean carriesPlayer(LocalPlayer player) {
        ServerPlayer carrier = serverPlayer(player);
        if (carrier == null) {
            return false;
        }
        for (Entity passenger : carrier.getPassengers()) {
            if (passenger instanceof Player) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean hasChunk(LocalPlayer player, BlockPos pos) {
        ServerLevel level = this.level(player);
        return level != null && level.hasChunkAt(pos);
    }

    @Override
    public void requestChunk(LocalPlayer player, BlockPos pos) {
        ServerLevel level = this.level(player);
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        if (level == null || server == null || level.hasChunkAt(pos)) {
            return;
        }
        int cx = pos.getX() >> 4;
        int cz = pos.getZ() >> 4;
        server.execute(() -> {
            try {
                if (level.getChunkSource().hasChunk(cx, cz)) {
                    return;
                }
                level.getChunkSource().addTicketWithRadius(TicketType.UNKNOWN, new ChunkPos(cx, cz), 0);
            } catch (RuntimeException error) {
                LOG.debug("chunk request for {} {} failed: {}", cx, cz, error.toString());
            }
        });
    }

    @Override
    public void pushChunk(LocalPlayer player, int chunkX, int chunkZ) {
        ServerLevel level = validChunkCoord(chunkX, chunkZ) ? this.level(player) : null;
        if (level == null) {
            return;
        }
        this.runForPlayer(
                player,
                sp -> {
                    LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                    if (chunk != null) {
                        sp.connection.send(
                                new ClientboundLevelChunkWithLightPacket(chunk, level.getLightEngine(), null, null));
                    }
                },
                "chunk push " + chunkX + " " + chunkZ);
    }

    @Override
    public boolean serverChunkReady(LocalPlayer player, int chunkX, int chunkZ) {
        ServerLevel level = this.level(player);
        return level != null && level.getChunkSource().hasChunk(chunkX, chunkZ);
    }

    private static boolean validChunkCoord(int chunkX, int chunkZ) {
        return Math.abs((long) chunkX) <= 2000000L && Math.abs((long) chunkZ) <= 2000000L;
    }

    @Override
    public void setBodyDamageProtected(LocalPlayer player, boolean protect) {
        if (this.bodyDamageProtectGate.pass(protect)) {
            this.runForPlayer(player, sp -> BodyGuard.protectDamageOnly(sp, protect), "damage protection toggle");
        }
    }

    @Override
    public void setBodyProtected(LocalPlayer player, boolean protect) {
        if (this.bodyProtectGate.pass(protect)) {
            this.runForPlayer(player, sp -> BodyGuard.protect(sp, protect), "body protection toggle");
        }
    }

    @Override
    public boolean syncPlayer(LocalPlayer player) {
        return this.playerSync.request(player);
    }

    @Override
    public void syncRotation(LocalPlayer player) {
        if (player == null) {
            return;
        }
        float yaw = player.getYRot();
        float pitch = player.getXRot();
        this.runForPlayer(
                player,
                sp -> {
                    sp.setYRot(yaw);
                    sp.setXRot(pitch);
                    sp.setDeltaMovement(0.0, 0.0, 0.0);
                    sp.fallDistance = 0.0F;
                },
                "rotation sync");
    }

    @Override
    public boolean syncPending() {
        return this.playerSync.pending();
    }

    @Override
    public void cancelPendingSync() {
        this.playerSync.cancel();
    }

    @Override
    public int viewDistance() {
        return this.viewDistance.viewDistance();
    }

    @Override
    public int trackingViewDistance() {
        LocalPlayer player = Minecraft.getInstance().player;
        return this.viewDistance.trackingViewDistance(player, this.hasOtherPlayers(player));
    }

    @Override
    public boolean setViewDistance(int distance) {
        return this.viewDistance.setViewDistance(distance, this.hasOtherPlayers(Minecraft.getInstance().player));
    }

    @Override
    public void clearViewDistanceOverride() {
        this.viewDistance.clearViewDistanceOverride();
    }

    @Override
    public boolean setPilotViewDistance(LocalPlayer player, int distance) {
        return this.viewDistance.setPilotViewDistance(player, distance);
    }

    @Override
    public boolean canPathHeights() {
        return Minecraft.getInstance().getSingleplayerServer() != null;
    }

    @Override
    public void requestPathHeights(LocalPlayer player, int[] xs, int[] zs) {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server != null && player != null && player.level() != null) {
            PathSurfaceProbe.request(server, player.level().dimension(), xs, zs);
        }
    }

    @Override
    public void serverTick() {
        this.playerSync.tick(Minecraft.getInstance().getSingleplayerServer());
    }

    @Override
    public boolean beginSurfaceRescue(LocalPlayer player, double x, double y, double z, int reason) {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server == null || player == null || player.level() == null) {
            return false;
        }
        UUID id = player.getUUID();
        ResourceKey<Level> dimension = player.level().dimension();
        SurfaceRescue.Outcome outcome =
                landed -> this.rescueResult.set(landed ? RescueResult.LANDED : RescueResult.FAILED);
        server.execute(() -> SurfaceRescue.request(server, id, dimension, x, y, z, reason, outcome));
        return true;
    }

    @Override
    public RescueResult takeRescueResult() {
        return this.rescueResult.getAndSet(RescueResult.NONE);
    }

    @Override
    public void prewarmSurfaceRescue(LocalPlayer player, double x, double z) {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server == null || player == null || player.level() == null) {
            return;
        }
        UUID id = player.getUUID();
        ResourceKey<Level> dimension = player.level().dimension();
        server.execute(() -> SurfaceRescue.prewarm(server, id, dimension, x, z));
    }

    @Override
    public boolean resumeFlightAt(LocalPlayer player, double x, double y, double z, float yaw, float pitch) {
        return this.playerSync.resumeAt(player, x, y, z, yaw, pitch);
    }

    @Override
    public boolean clearServerGlide(LocalPlayer player) {
        return this.runForPlayer(
                player,
                sp -> {
                    if (sp.isFallFlying()) {
                        sp.stopFallFlying();
                    }
                },
                "server glide clear");
    }

    private boolean runForPlayer(LocalPlayer player, Consumer<ServerPlayer> action, String task) {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server == null || player == null) {
            return false;
        }
        UUID id = player.getUUID();
        server.execute(() -> {
            try {
                ServerPlayer serverPlayer = server.getPlayerList().getPlayer(id);
                if (serverPlayer != null) {
                    action.accept(serverPlayer);
                }
            } catch (RuntimeException error) {
                LOG.debug("{} for {} failed: {}", task, id, error.toString());
            }
        });
        return true;
    }
}
