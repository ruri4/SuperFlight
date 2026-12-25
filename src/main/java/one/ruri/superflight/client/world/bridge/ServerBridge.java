package one.ruri.superflight.client.world.bridge;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;

public interface ServerBridge {
    // NoServer is only reached through this field, so two threads cannot initialize the pair in opposite order.
    @SuppressWarnings("ClassInitializationDeadlock")
    ServerBridge NONE = new NoServer();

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

    void requestChunk(LocalPlayer player, BlockPos pos);

    void pushChunk(LocalPlayer player, int chunkX, int chunkZ);

    boolean serverChunkReady(LocalPlayer player, int chunkX, int chunkZ);

    default void setBodyDamageProtected(LocalPlayer player, boolean protect) {}

    default void setBodyProtected(LocalPlayer player, boolean protect) {}

    boolean syncPlayer(LocalPlayer player);

    default void syncRotation(LocalPlayer player) {}

    default boolean syncPending() {
        return false;
    }

    default void cancelPendingSync() {}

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

    default void sample(Minecraft mc) {}

    default boolean canPathHeights() {
        return false;
    }

    default void requestPathHeights(LocalPlayer player, int[] xs, int[] zs) {}

    default void serverTick() {}

    default boolean beginSurfaceRescue(LocalPlayer player, double x, double y, double z, int reason) {
        return false;
    }

    default RescueResult takeRescueResult() {
        return RescueResult.NONE;
    }

    default void prewarmSurfaceRescue(LocalPlayer player, double x, double z) {}

    default boolean resumeFlightAt(LocalPlayer player, double x, double y, double z, float yaw, float pitch) {
        return false;
    }

    default boolean clearServerGlide(LocalPlayer player) {
        return false;
    }

    static ServerBridge current(Minecraft mc) {
        if (mc == null) {
            return NONE;
        }
        if (mc.getSingleplayerServer() != null) {
            return LocalServerBridge.INSTANCE;
        }
        return PeerServerBridge.active(mc) ? PeerServerBridge.INSTANCE : NONE;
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
        public void requestChunk(LocalPlayer player, BlockPos pos) {}

        @Override
        public void pushChunk(LocalPlayer player, int chunkX, int chunkZ) {}

        @Override
        public boolean serverChunkReady(LocalPlayer player, int chunkX, int chunkZ) {
            return false;
        }

        @Override
        public boolean syncPlayer(LocalPlayer player) {
            return false;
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
    }
}
