package one.ruri.superflight.client.world.bridge;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.server.world.skip.PilotChunkRadius;
import one.ruri.superflight.server.world.skip.PilotViewDistanceServer;
import org.slf4j.Logger;

final class LocalViewDistance {
    private static final Logger LOG = ModLog.forClass(LocalViewDistance.class);

    private int override = -1;
    private int beforeOverride = -1;

    int viewDistance() {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        return server == null ? -1 : server.getPlayerList().getViewDistance();
    }

    int trackingViewDistance(LocalPlayer player, boolean hasOtherPlayers) {
        ServerPlayer pilot = LocalServerBridge.serverPlayer(player);
        if (pilot != null) {
            int pilotRadius = PilotChunkRadius.radius(pilot);
            if (pilotRadius > 0) {
                return pilotRadius;
            }
        }
        if (hasOtherPlayers) {
            return this.viewDistance();
        }
        return this.override >= 0 ? this.override : this.viewDistance();
    }

    void clearViewDistanceOverride() {
        if (this.override < 0) {
            return;
        }
        int restore = this.beforeOverride;
        this.override = -1;
        this.beforeOverride = -1;
        if (restore < 2) {
            return;
        }
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server == null) {
            return;
        }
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

    boolean setPilotViewDistance(LocalPlayer player, int distance) {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        ServerPlayer target = LocalServerBridge.serverPlayer(player);
        if (server == null || target == null) {
            return false;
        }
        server.execute(() -> {
            try {
                PilotViewDistanceServer.set(target, distance);
            } catch (RuntimeException error) {
                LOG.warn("pilot view distance {} failed: {}", distance, error.toString());
            }
        });
        return true;
    }

    boolean setViewDistance(int distance, boolean hasOtherPlayers) {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server == null) {
            return false;
        }
        if (hasOtherPlayers) {
            this.clearViewDistanceOverride();
            return false;
        }
        if (this.override < 0) {
            this.beforeOverride = Math.max(2, this.viewDistance());
        }
        this.override = distance;
        server.execute(() -> applyViewDistance(server, distance));
        return true;
    }

    private static void applyViewDistance(MinecraftServer server, int distance) {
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
    }
}
