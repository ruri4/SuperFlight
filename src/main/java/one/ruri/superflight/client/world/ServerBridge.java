package one.ruri.superflight.client.world;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheRadiusPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.storage.LevelResource;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.mixin.ServerMoveBookkeepingAccessor;
import one.ruri.superflight.survival.BodyGuard;
import one.ruri.superflight.survival.PassengerSync;
import one.ruri.superflight.survival.PathSurfaceProbe;
import one.ruri.superflight.survival.SurfaceRescue;
import org.slf4j.Logger;

public interface ServerBridge {
    Logger LOG = ModLog.forClass(ServerBridge.class);
    ServerBridge NONE = new ServerBridge.NoServer();
    ServerBridge LOCAL = new ServerBridge.Local();
    int RESCUE_SURFACE = 0;
    int RESCUE_VOID = 1;

    boolean local();

    default boolean hasOtherPlayers(LocalPlayer player) {
        return false;
    }

    default boolean carriesPlayer(LocalPlayer player) {
        return false;
    }

    default boolean canReanchor() {
        return false;
    }

    default long observedServerTickAgeMs() {
        return -1L;
    }

    default long observedServerTickMs() {
        return -1L;
    }

    boolean hasChunk(LocalPlayer player, BlockPos pos);

    int surface(LocalPlayer player, int x, int z);

    boolean isFluid(LocalPlayer player, BlockPos pos);

    void requestChunk(LocalPlayer player, BlockPos pos);

    void pushChunk(LocalPlayer player, int chunkX, int chunkZ);

    void pregenerateChunk(LocalPlayer player, int chunkX, int chunkZ);

    boolean serverChunkReady(LocalPlayer player, int chunkX, int chunkZ);

    boolean chunkExistsOnDisk(LocalPlayer player, int chunkX, int chunkZ);

    void forceLoadChunk(LocalPlayer player, int chunkX, int chunkZ);

    void unforceChunk(LocalPlayer player, int chunkX, int chunkZ);

    default void setBodyDamageProtected(LocalPlayer player, boolean protect) {}

    boolean syncPlayer(LocalPlayer player);

    default boolean syncPlayerTo(LocalPlayer player, double x, double y, double z) {
        return false;
    }

    void alignPlayer(LocalPlayer player);

    default void syncRotation(LocalPlayer player) {}

    void widenClientCache(LocalPlayer player, int radiusChunks);

    float tickRatio();

    int pendingTasks();

    int viewDistance();

    int trackingViewDistance();

    boolean setViewDistance(int distance);

    default void clearViewDistanceOverride() {}

    default boolean setPilotViewDistance(LocalPlayer player, int distance) {
        return false;
    }

    default boolean clearPilotViewDistance(LocalPlayer player) {
        return this.setPilotViewDistance(player, 0);
    }

    void sample(Minecraft mc);

    default void requestSurface(LocalPlayer player, int blockX, int blockZ) {}

    default int sampledSurface(int blockX, int blockZ) {
        return -2147483648;
    }

    default boolean canPathHeights() {
        return false;
    }

    default void requestPathHeights(LocalPlayer player, int[] xs, int[] zs) {}

    default int landingSurface() {
        return -2147483648;
    }

    default void serverTick() {}

    default boolean syncPending() {
        return false;
    }

    default void cancelPendingSync() {}

    default boolean syncApplied() {
        return true;
    }

    default void setBodyProtected(LocalPlayer player, boolean protect) {}

    default boolean beginSurfaceRescue(LocalPlayer player, double x, double y, double z) {
        return this.beginSurfaceRescue(player, x, y, z, 0);
    }

    default boolean beginSurfaceRescue(LocalPlayer player, double x, double y, double z, int reason) {
        return false;
    }

    default void prewarmSurfaceRescue(LocalPlayer player, double x, double z) {}

    default boolean canSurfaceRescue() {
        return false;
    }

    default boolean resumeFlightAt(LocalPlayer player, double x, double y, double z, float yaw, float pitch) {
        return false;
    }

    default boolean clearServerGlide(LocalPlayer player) {
        return false;
    }

    static ServerBridge current(Minecraft mc) {
        if (mc == null) {
            return NONE;
        } else if (mc.getSingleplayerServer() != null) {
            return LOCAL;
        } else {
            return PeerServerBridge.active(mc) ? PeerServerBridge.INSTANCE : NONE;
        }
    }

    final class Local implements ServerBridge {
        private int lastServerTick = -1;
        private int accServer;
        private int accClient;
        private float ratio = -1.0F;
        private int viewDistanceOverride = -1;
        private int viewDistanceBeforeOverride = -1;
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
        private volatile int probeX = -2147483648;
        private volatile int probeZ = -2147483648;
        private volatile ResourceKey<Level> probeDimension;
        private volatile int probeSurface = -2147483648;
        private volatile int probeChunkX = -2147483648;
        private volatile int probeChunkZ = -2147483648;
        private volatile int anchorSurface = -2147483648;
        private final Map<Path, byte[]> regionHeaders = new HashMap<>();
        private final Map<Path, Long> regionStamps = new HashMap<>();
        private boolean bodyProtected;
        private long bodyProtectedSentAt;
        private boolean bodyDamageProtected;
        private long bodyDamageProtectedSentAt;

        @Override
        public boolean local() {
            return true;
        }

        @Override
        public boolean canReanchor() {
            return true;
        }

        private ServerLevel level(LocalPlayer player) {
            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            return server != null && player != null
                    ? server.getLevel(player.level().dimension())
                    : null;
        }

        private ServerPlayer serverPlayer(LocalPlayer player) {
            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            if (server != null && player != null) {
                for (ServerPlayer candidate : server.getPlayerList().getPlayers()) {
                    if (candidate.getUUID().equals(player.getUUID())) {
                        return candidate;
                    }
                }

                return null;
            } else {
                return null;
            }
        }

        @Override
        public boolean hasChunk(LocalPlayer player, BlockPos pos) {
            ServerLevel level = this.level(player);
            return level != null && level.hasChunkAt(pos);
        }

        @Override
        public int surface(LocalPlayer player, int x, int z) {
            if (player != null && player.level() != null) {
                ChunkAccess chunk = player.level().getChunkSource().getChunk(x >> 4, z >> 4, ChunkStatus.FULL, false);
                return chunk == null ? -2147483648 : chunk.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15);
            } else {
                return -2147483648;
            }
        }

        @Override
        public boolean isFluid(LocalPlayer player, BlockPos pos) {
            return player != null && player.level() != null
                    ? player.level()
                                            .getChunkSource()
                                            .getChunk(pos.getX() >> 4, pos.getZ() >> 4, ChunkStatus.FULL, false)
                                    instanceof LevelChunk levelChunk
                            && !levelChunk.getFluidState(pos).isEmpty()
                    : false;
        }

        @Override
        public void pushChunk(LocalPlayer player, int chunkX, int chunkZ) {
            if (!validChunkCoord(chunkX, chunkZ)) {
                return;
            }

            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            ServerLevel level = this.level(player);
            if (server != null && level != null) {
                server.execute(() -> {
                    try {
                        ServerPlayer serverPlayer = this.serverPlayer(player);
                        if (serverPlayer == null) {
                            return;
                        }

                        LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                        if (chunk == null) {
                            return;
                        }

                        ClientboundLevelChunkWithLightPacket packet =
                                new ClientboundLevelChunkWithLightPacket(chunk, level.getLightEngine(), null, null);
                        serverPlayer.connection.send(packet);
                    } catch (RuntimeException error) {
                        LOG.debug("chunk push for {} {} failed: {}", chunkX, chunkZ, error.toString());
                    }
                });
            }
        }

        @Override
        public void pregenerateChunk(LocalPlayer player, int chunkX, int chunkZ) {
            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            ServerLevel level = this.level(player);
            if (server != null && level != null) {
                server.execute(() -> {
                    try {
                        if (level.getChunkSource().hasChunk(chunkX, chunkZ)) {
                            return;
                        }

                        ChunkPos pos = new ChunkPos(chunkX, chunkZ);
                        level.getChunkSource().addTicketWithRadius(TicketType.UNKNOWN, pos, 0);
                    } catch (RuntimeException error) {
                        LOG.debug("chunk pregenerate for {} {} failed: {}", chunkX, chunkZ, error.toString());
                    }
                });
            }
        }

        @Override
        public boolean serverChunkReady(LocalPlayer player, int chunkX, int chunkZ) {
            ServerLevel level = this.level(player);
            return level != null && level.getChunkSource().hasChunk(chunkX, chunkZ);
        }

        @Override
        public boolean chunkExistsOnDisk(LocalPlayer player, int chunkX, int chunkZ) {
            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            ServerLevel level = this.level(player);
            if (server != null && level != null) {
                try {
                    Path root = server.getWorldPath(LevelResource.ROOT);
                    String dimFolder = dimensionFolder(level.dimension().identifier());
                    Path regionDir = dimFolder.isEmpty()
                            ? root.resolve("region")
                            : root.resolve(dimFolder).resolve("region");
                    Path file = regionDir.resolve("r." + (chunkX >> 5) + "." + (chunkZ >> 5) + ".mca");
                    byte[] header = this.regionHeader(file);
                    if (header == null) {
                        return false;
                    }

                    int index = (chunkX & 31) + (chunkZ & 31) * 32;
                    int i = index * 4;
                    int sectorOffset = (header[i] & 255) << 16 | (header[i + 1] & 255) << 8 | header[i + 2] & 255;
                    int sectorCount = header[i + 3] & 255;
                    return sectorOffset != 0 && sectorCount != 0;
                } catch (RuntimeException error) {
                    LOG.debug("chunk disk check for {} {} failed: {}", chunkX, chunkZ, error.toString());
                    return false;
                }
            } else {
                return false;
            }
        }

        private static boolean validChunkCoord(int chunkX, int chunkZ) {
            return Math.abs((long) chunkX) <= 2000000L && Math.abs((long) chunkZ) <= 2000000L;
        }

        private byte[] regionHeader(Path file) {
            try {
                long stamp = Files.getLastModifiedTime(file).toMillis();
                Long cachedStamp = this.regionStamps.get(file);
                byte[] cached = this.regionHeaders.get(file);
                if (cached != null && cachedStamp != null && cachedStamp == stamp) {
                    return cached;
                }

                byte[] header = new byte[4096];
                try (RandomAccessFile raf = new RandomAccessFile(file.toFile(), "r")) {
                    raf.readFully(header);
                }
                if (this.regionHeaders.size() > 24) {
                    this.regionHeaders.clear();
                    this.regionStamps.clear();
                }

                this.regionHeaders.put(file, header);
                this.regionStamps.put(file, stamp);
                return header;
            } catch (IOException ignored) {
                // Missing or unreadable region files are treated as absent.
                return null;
            }
        }

        @Override
        public void forceLoadChunk(LocalPlayer player, int chunkX, int chunkZ) {
            if (!validChunkCoord(chunkX, chunkZ)) {
                return;
            }

            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            ServerLevel level = this.level(player);
            if (server != null && level != null) {
                server.execute(() -> {
                    try {
                        ChunkPos pos = new ChunkPos(chunkX, chunkZ);
                        if (!level.getChunkSource().hasChunk(chunkX, chunkZ)) {
                            level.getChunkSource().addTicketWithRadius(TicketType.FORCED, pos, 0);
                        }
                    } catch (RuntimeException error) {
                        LOG.debug("chunk force load for {} {} failed: {}", chunkX, chunkZ, error.toString());
                    }
                });
            }
        }

        @Override
        public void unforceChunk(LocalPlayer player, int chunkX, int chunkZ) {
            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            ServerLevel level = this.level(player);
            if (server != null && level != null) {
                server.execute(() -> {
                    try {
                        ChunkPos pos = new ChunkPos(chunkX, chunkZ);
                        level.getChunkSource().removeTicketWithRadius(TicketType.FORCED, pos, 0);
                    } catch (RuntimeException error) {
                        LOG.debug("chunk unforce for {} {} failed: {}", chunkX, chunkZ, error.toString());
                    }
                });
            }
        }

        private static String dimensionFolder(Identifier id) {
            if (id.equals(Level.OVERWORLD.identifier())) {
                return "";
            } else if (id.equals(Level.NETHER.identifier())) {
                return "DIM-1";
            } else {
                return id.equals(Level.END.identifier())
                        ? "DIM1"
                        : "dimensions/" + id.getNamespace() + "/" + id.getPath();
            }
        }

        @Override
        public void requestChunk(LocalPlayer player, BlockPos pos) {
            ServerLevel level = this.level(player);
            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            if (level != null && server != null) {
                int cx = pos.getX() >> 4;
                int cz = pos.getZ() >> 4;
                if (!level.hasChunkAt(pos)) {
                    server.execute(() -> {
                        try {
                            if (level.getChunkSource().hasChunk(cx, cz)) {
                                return;
                            }

                            ChunkPos ticketPos = new ChunkPos(cx, cz);
                            level.getChunkSource().addTicketWithRadius(TicketType.UNKNOWN, ticketPos, 0);
                        } catch (RuntimeException error) {
                            LOG.debug("chunk request for {} {} failed: {}", cx, cz, error.toString());
                        }
                    });
                }
            }
        }

        @Override
        public boolean syncPlayer(LocalPlayer player) {
            return player == null ? false : this.syncPlayerTo(player, player.getX(), player.getY(), player.getZ());
        }

        @Override
        public boolean syncPlayerTo(LocalPlayer player, double x, double y, double z) {
            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            if (server != null && player != null) {
                this.syncX = x;
                this.syncY = y;
                this.syncZ = z;
                this.syncYaw = player.getYRot();
                this.syncPitch = player.getXRot();
                this.syncPlayerId = player.getUUID();
                this.syncDimension = player.level().dimension();
                this.syncRequested++;
                this.syncPending = true;
                this.syncWaitTicks = 0;
                return true;
            } else {
                return false;
            }
        }

        @Override
        public boolean syncPending() {
            return this.syncPending;
        }

        @Override
        public void cancelPendingSync() {
            this.syncPending = false;
            this.syncWaitTicks = 0;
            this.syncRequested = this.syncDone;
        }

        @Override
        public boolean syncApplied() {
            return !this.syncPending && this.syncRequested > 0 && this.syncDone >= this.syncRequested;
        }

        @Override
        public void syncRotation(LocalPlayer player) {
            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            if (server != null && player != null) {
                float yaw = player.getYRot();
                float pitch = player.getXRot();
                UUID id = player.getUUID();
                server.execute(() -> {
                    try {
                        ServerPlayer serverPlayer = server.getPlayerList().getPlayer(id);
                        if (serverPlayer != null) {
                            serverPlayer.setYRot(yaw);
                            serverPlayer.setXRot(pitch);
                            serverPlayer.setDeltaMovement(0.0, 0.0, 0.0);
                            serverPlayer.fallDistance = 0.0F;
                        }
                    } catch (RuntimeException error) {
                        LOG.debug("rotation sync for {} failed: {}", id, error.toString());
                    }
                });
            }
        }

        @Override
        public void setBodyDamageProtected(LocalPlayer player, boolean protect) {
            long now = System.nanoTime();
            if (protect != this.bodyDamageProtected || now - this.bodyDamageProtectedSentAt >= 1000000000L) {
                this.bodyDamageProtected = protect;
                this.bodyDamageProtectedSentAt = now;
                MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
                if (server != null && player != null) {
                    UUID id = player.getUUID();
                    server.execute(() -> {
                        try {
                            ServerPlayer sp = server.getPlayerList().getPlayer(id);
                            if (sp != null) {
                                BodyGuard.protectDamageOnly(sp, protect);
                            }
                        } catch (RuntimeException error) {
                            LOG.debug("damage protection toggle failed: {}", error.toString());
                        }
                    });
                }
            }
        }

        @Override
        public void setBodyProtected(LocalPlayer player, boolean protect) {
            long now = System.nanoTime();
            if (protect != this.bodyProtected || now - this.bodyProtectedSentAt >= 1000000000L) {
                this.bodyProtected = protect;
                this.bodyProtectedSentAt = now;
                MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
                if (server != null && player != null) {
                    UUID id = player.getUUID();
                    server.execute(() -> {
                        try {
                            ServerPlayer serverPlayer = server.getPlayerList().getPlayer(id);
                            if (serverPlayer != null) {
                                BodyGuard.protect(serverPlayer, protect);
                            }
                        } catch (RuntimeException error) {
                            LOG.debug("body protection toggle failed: {}", error.toString());
                        }
                    });
                }
            }
        }

        @Override
        public boolean beginSurfaceRescue(LocalPlayer player, double x, double y, double z, int reason) {
            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            if (server != null && player != null && player.level() != null) {
                UUID id = player.getUUID();
                ResourceKey<Level> dimension = player.level().dimension();
                server.execute(() -> SurfaceRescue.request(server, id, dimension, x, y, z, reason));
                return true;
            } else {
                return false;
            }
        }

        @Override
        public void prewarmSurfaceRescue(LocalPlayer player, double x, double z) {
            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            if (server != null && player != null && player.level() != null) {
                UUID id = player.getUUID();
                ResourceKey<Level> dimension = player.level().dimension();
                server.execute(() -> SurfaceRescue.prewarm(server, id, dimension, x, z));
            }
        }

        @Override
        public boolean canSurfaceRescue() {
            return true;
        }

        @Override
        public boolean resumeFlightAt(LocalPlayer player, double x, double y, double z, float yaw, float pitch) {
            if (player != null && player.level() != null) {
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
            } else {
                return false;
            }
        }

        private void pumpResume(MinecraftServer server) {
            if (this.resumePending) {
                if (++this.resumeWaitTicks > 600) {
                    this.resumePending = false;
                } else {
                    UUID id = this.resumePlayerId;
                    ResourceKey<Level> dimension = this.resumeDimension;
                    if (id != null && dimension != null) {
                        ServerLevel level = server.getLevel(dimension);
                        if (level == null) {
                            this.resumePending = false;
                        } else {
                            int chunkX = Mth.floor(this.resumeX) >> 4;
                            int chunkZ = Mth.floor(this.resumeZ) >> 4;
                            if (level.getChunkSource().getChunkNow(chunkX, chunkZ) == null) {
                                ChunkPos pos = new ChunkPos(chunkX, chunkZ);
                                level.getChunkSource().addTicketWithRadius(TicketType.UNKNOWN, pos, 0);
                            } else {
                                ServerPlayer serverPlayer =
                                        server.getPlayerList().getPlayer(id);
                                if (serverPlayer != null) {
                                    this.resumePending = false;

                                    try {
                                        serverPlayer.setDeltaMovement(0.0, 0.0, 0.0);
                                        serverPlayer.fallDistance = 0.0F;
                                        List<Entity> resumePassengers = PassengerSync.snapshot(serverPlayer);
                                        serverPlayer.connection.teleport(
                                                this.resumeX,
                                                this.resumeY,
                                                this.resumeZ,
                                                this.resumeYaw,
                                                this.resumePitch);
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
                            }
                        }
                    } else {
                        this.resumePending = false;
                    }
                }
            }
        }

        @Override
        public boolean clearServerGlide(LocalPlayer player) {
            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            if (server != null && player != null) {
                UUID id = player.getUUID();
                server.execute(() -> {
                    try {
                        for (ServerPlayer candidate : server.getPlayerList().getPlayers()) {
                            if (candidate.getUUID().equals(id) && candidate.isFallFlying()) {
                                candidate.stopFallFlying();
                            }
                        }
                    } catch (RuntimeException error) {
                        LOG.debug("server glide clear for {} failed: {}", id, error.toString());
                    }
                });
                return true;
            } else {
                return false;
            }
        }

        @Override
        public void requestSurface(LocalPlayer player, int blockX, int blockZ) {
            if (player != null && player.level() != null) {
                this.probeX = blockX;
                this.probeZ = blockZ;
                this.probeDimension = player.level().dimension();
            }
        }

        @Override
        public int sampledSurface(int blockX, int blockZ) {
            return this.probeSurface != -2147483648
                            && this.probeChunkX == blockX >> 4
                            && this.probeChunkZ == blockZ >> 4
                    ? this.probeSurface
                    : -2147483648;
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
        public int landingSurface() {
            return this.anchorSurface;
        }

        private void pumpProbe(MinecraftServer server) {
            int px = this.probeX;
            int pz = this.probeZ;
            ResourceKey<Level> dimension = this.probeDimension;
            if (px != -2147483648 && dimension != null) {
                ServerLevel level = server.getLevel(dimension);
                if (level != null) {
                    int cx = px >> 4;
                    int cz = pz >> 4;
                    LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                    if (chunk == null) {
                        ChunkPos ticketPos = new ChunkPos(cx, cz);
                        level.getChunkSource().addTicketWithRadius(TicketType.UNKNOWN, ticketPos, 0);
                    } else {
                        int surface = sampleLandingSurface(chunk, px, pz);
                        this.probeSurface = surface;
                        this.probeChunkX = cx;
                        this.probeChunkZ = cz;
                    }
                }
            }
        }

        private static int sampleLandingSurface(LevelChunk chunk, int blockX, int blockZ) {
            int best = -2147483648;
            int minY = chunk.getMinY();

            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    int h = chunk.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, blockX + dx & 15, blockZ + dz & 15);
                    if (h > minY && h > best) {
                        best = h;
                    }
                }
            }

            return best;
        }

        @Override
        public void serverTick() {
            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            if (server == null) {
                this.syncPending = false;
            } else {
                this.pumpProbe(server);
                this.pumpResume(server);
                if (this.syncPending) {
                    if (++this.syncWaitTicks > 600) {
                        this.syncPending = false;
                        this.syncWaitTicks = 0;
                    } else if (this.syncPlayerId != null && this.syncDimension != null) {
                        ServerLevel level = server.getLevel(this.syncDimension);
                        if (level == null) {
                            this.syncPending = false;
                        } else {
                            int cx = Mth.floor(this.syncX) >> 4;
                            int cz = Mth.floor(this.syncZ) >> 4;
                            LevelChunk ready = level.getChunkSource().getChunkNow(cx, cz);
                            if (ready == null) {
                                ChunkPos ticketPos = new ChunkPos(cx, cz);
                                level.getChunkSource().addTicketWithRadius(TicketType.UNKNOWN, ticketPos, 0);
                            } else {
                                ServerPlayer serverPlayer = null;

                                for (ServerPlayer candidate :
                                        server.getPlayerList().getPlayers()) {
                                    if (candidate.getUUID().equals(this.syncPlayerId)) {
                                        serverPlayer = candidate;
                                        break;
                                    }
                                }

                                if (serverPlayer == null) {
                                    this.syncPending = false;
                                } else {
                                    int requested = this.syncRequested;

                                    try {
                                        this.anchorSurface = sampleLandingSurface(
                                                ready, Mth.floor(this.syncX), Mth.floor(this.syncZ));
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
                            }
                        }
                    } else {
                        this.syncPending = false;
                    }
                }
            }
        }

        private static void resetMoveBookkeeping(ServerPlayer serverPlayer, double x, double y, double z) {
            Object listener = serverPlayer.connection;
            if (listener != null) {
                if (listener instanceof ServerMoveBookkeepingAccessor accessor) {
                    accessor.superflight$setFirstGoodX(x);
                    accessor.superflight$setFirstGoodY(y);
                    accessor.superflight$setFirstGoodZ(z);
                    accessor.superflight$setLastGoodX(x);
                    accessor.superflight$setLastGoodY(y);
                    accessor.superflight$setLastGoodZ(z);
                } else {
                    resetMoveField(listener, x, "firstGoodX", "firstGoodX");
                    resetMoveField(listener, y, "firstGoodY", "firstGoodY");
                    resetMoveField(listener, z, "firstGoodZ", "firstGoodZ");
                    resetMoveField(listener, x, "lastGoodX", "lastGoodX");
                    resetMoveField(listener, y, "lastGoodY", "lastGoodY");
                    resetMoveField(listener, z, "lastGoodZ", "lastGoodZ");
                }
            }
        }

        private static void resetMoveField(Object target, double value, String srg, String official) {
            for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
                for (String name : new String[] {srg, official}) {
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

        @Override
        public void alignPlayer(LocalPlayer player) {
            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            if (server != null && player != null && player.level() != null) {
                double px = player.getX();
                double py = player.getY();
                double pz = player.getZ();
                float yaw = player.getYRot();
                float pitch = player.getXRot();
                ResourceKey<Level> dimension = player.level().dimension();
                server.execute(() -> {
                    try {
                        ServerLevel level = server.getLevel(dimension);
                        if (level == null) {
                            return;
                        }

                        if (level.getChunkSource().getChunkNow(Mth.floor(px) >> 4, Mth.floor(pz) >> 4) == null) {
                            return;
                        }

                        ServerPlayer serverPlayer = this.serverPlayer(player);
                        if (serverPlayer == null) {
                            return;
                        }

                        serverPlayer.setDeltaMovement(0.0, 0.0, 0.0);
                        serverPlayer.fallDistance = 0.0F;
                        List<Entity> alignPassengers = PassengerSync.snapshot(serverPlayer);
                        serverPlayer.teleportTo(level, px, py, pz, java.util.Set.of(), yaw, pitch, false);
                        PassengerSync.moveWithCarrier(
                                serverPlayer, level, alignPassengers, px, py, pz, yaw, pitch, true);
                    } catch (RuntimeException error) {
                        LOG.debug("player align failed: {}", error.toString());
                    }
                });
            }
        }

        @Override
        public void widenClientCache(LocalPlayer player, int radiusChunks) {
            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            if (server != null) {
                int radius = Math.min(64, Math.max(12, radiusChunks));
                server.execute(() -> {
                    try {
                        ServerPlayer serverPlayer = this.serverPlayer(player);
                        if (serverPlayer != null) {
                            serverPlayer.connection.send(new ClientboundSetChunkCacheRadiusPacket(radius));
                        }
                    } catch (RuntimeException error) {
                        LOG.debug("chunk cache radius widening for {} failed: {}", radius, error.toString());
                    }
                });
            }
        }

        @Override
        public float tickRatio() {
            return this.ratio;
        }

        @Override
        public int pendingTasks() {
            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            ServerLevel level = server == null ? null : server.overworld();
            return level == null ? -1 : level.getChunkSource().getPendingTasksCount();
        }

        @Override
        public int viewDistance() {
            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            return server == null ? -1 : server.getPlayerList().getViewDistance();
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
            ServerPlayer carrier = this.serverPlayer(player);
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
        public int trackingViewDistance() {
            ServerPlayer pilot = this.serverPlayer(Minecraft.getInstance().player);
            if (pilot != null) {
                int pilotRadius = PilotChunkRadius.radius(pilot);
                if (pilotRadius > 0) {
                    return pilotRadius;
                }
            }

            if (this.hasOtherPlayers(Minecraft.getInstance().player)) {
                return this.viewDistance();
            } else {
                return this.viewDistanceOverride >= 0 ? this.viewDistanceOverride : this.viewDistance();
            }
        }

        @Override
        public void clearViewDistanceOverride() {
            if (this.viewDistanceOverride >= 0) {
                int restore = this.viewDistanceBeforeOverride;
                this.viewDistanceOverride = -1;
                this.viewDistanceBeforeOverride = -1;
                if (restore >= 2) {
                    MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
                    if (server != null) {
                        server.execute(() -> {
                            try {
                                for (ServerLevel level : server.getAllLevels()) {
                                    level.getChunkSource().setViewDistance(restore);
                                }
                            } catch (RuntimeException error) {
                                LOG.warn("view distance restore to {} failed: {}", restore, error.toString());
                            }
                        });
                    }
                }
            }
        }

        @Override
        public boolean setPilotViewDistance(LocalPlayer player, int distance) {
            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            ServerPlayer target = this.serverPlayer(player);
            if (server != null && target != null) {
                server.execute(() -> {
                    try {
                        PilotViewDistanceServer.set(target, distance);
                    } catch (RuntimeException error) {
                        LOG.warn("pilot view distance {} failed: {}", distance, error.toString());
                    }
                });
                return true;
            } else {
                return false;
            }
        }

        @Override
        public boolean setViewDistance(int distance) {
            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            if (server == null) {
                return false;
            }

            if (this.hasOtherPlayers(Minecraft.getInstance().player)) {
                this.clearViewDistanceOverride();
                return false;
            }

            if (this.viewDistanceOverride < 0) {
                this.viewDistanceBeforeOverride = Math.max(2, this.viewDistance());
            }

            this.viewDistanceOverride = distance;
            server.execute(() -> {
                long startedNs = System.nanoTime();

                try {
                    for (ServerLevel level : server.getAllLevels()) {
                        level.getChunkSource().setViewDistance(distance);
                    }
                } catch (RuntimeException error) {
                    LOG.warn("view distance change to {} failed: {}", distance, error.toString());
                }

                long tookMs = (System.nanoTime() - startedNs) / 1000000L;
                if (tookMs >= 30L) {
                    LOG.debug(
                            "server setViewDistance({}) took {} ms (thread {})",
                            distance,
                            tookMs,
                            Thread.currentThread().getName());
                }
            });
            return true;
        }

        @Override
        public void sample(Minecraft mc) {
            MinecraftServer server = mc == null ? null : mc.getSingleplayerServer();
            if (server == null) {
                this.lastServerTick = -1;
                this.accServer = 0;
                this.accClient = 0;
                this.ratio = -1.0F;
            } else {
                int tick = server.getTickCount();
                if (this.lastServerTick >= 0 && tick >= this.lastServerTick) {
                    this.accServer = this.accServer + (tick - this.lastServerTick);
                }

                this.lastServerTick = tick;
                this.accClient++;
                if (this.accClient >= 20) {
                    this.ratio = (float) this.accServer / this.accClient;
                    this.accServer = 0;
                    this.accClient = 0;
                }
            }
        }
    }

    final class NoServer implements ServerBridge {
        @Override
        public boolean local() {
            return false;
        }

        @Override
        public boolean hasChunk(LocalPlayer player, BlockPos pos) {
            return player != null && player.level().hasChunkAt(pos);
        }

        @Override
        public int surface(LocalPlayer player, int x, int z) {
            return -2147483648;
        }

        @Override
        public boolean isFluid(LocalPlayer player, BlockPos pos) {
            return player != null
                    && player.level() != null
                    && player.level().hasChunkAt(pos)
                    && !player.level().getFluidState(pos).isEmpty();
        }

        @Override
        public void requestChunk(LocalPlayer player, BlockPos pos) {}

        @Override
        public void pushChunk(LocalPlayer player, int chunkX, int chunkZ) {}

        @Override
        public void pregenerateChunk(LocalPlayer player, int chunkX, int chunkZ) {}

        @Override
        public boolean serverChunkReady(LocalPlayer player, int chunkX, int chunkZ) {
            return false;
        }

        @Override
        public boolean chunkExistsOnDisk(LocalPlayer player, int chunkX, int chunkZ) {
            return false;
        }

        @Override
        public void forceLoadChunk(LocalPlayer player, int chunkX, int chunkZ) {}

        @Override
        public void unforceChunk(LocalPlayer player, int chunkX, int chunkZ) {}

        @Override
        public boolean syncPlayer(LocalPlayer player) {
            return false;
        }

        @Override
        public void alignPlayer(LocalPlayer player) {}

        @Override
        public void widenClientCache(LocalPlayer player, int radiusChunks) {}

        @Override
        public float tickRatio() {
            return -1.0F;
        }

        @Override
        public int pendingTasks() {
            return -1;
        }

        @Override
        public int viewDistance() {
            return -1;
        }

        @Override
        public int trackingViewDistance() {
            return -1;
        }

        @Override
        public boolean setViewDistance(int distance) {
            return false;
        }

        @Override
        public void sample(Minecraft mc) {}
    }
}
