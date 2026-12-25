package one.ruri.superflight.client.world.skip;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.flight.elytra.ElytraFlightControl;
import one.ruri.superflight.client.world.bridge.ServerBridge;
import one.ruri.superflight.config.client.PhysicsSettings;
import one.ruri.superflight.server.world.skip.SurfaceRescue;
import org.slf4j.Logger;

final class TerrainRescue {
    private static final Logger LOG = ModLog.forClass(TerrainRescue.class);
    private static final double SETTLE_TOLERANCE = 2.0;
    private static final int SETTLE_GRACE_TICKS = 40;
    private static final int RETRY_TICKS = 5;
    private static final int CLIENT_CHUNK_PATIENCE = 60;
    private static final int LOG_INTERVAL_ATTEMPTS = 10;
    private static final double MIN_FLOOR_MARGIN = 1.0;

    private static double settledY = Double.NaN;
    private static int settleGrace;
    private static int rescueCooldown;
    private static int rescueAttempts;

    private TerrainRescue() {}

    static void tick(LocalPlayer player, Minecraft mc, ServerBridge bridge) {
        if (settleGrace > 0) {
            settleGrace--;
        }

        if (!SkipState.skipping()) {
            return;
        }

        BlockPos feet = player.blockPosition();
        boolean inFluid = player.isInWater() || player.isInLava();
        double columnY = TerrainProbe.columnSurface(mc, feet);
        boolean belowGround = player.isFallFlying() && !inFluid && !Double.isNaN(columnY) && player.getY() < columnY;
        if (!belowGround) {
            if (SkipState.is(SkipPhase.RESCUING)) {
                SkipState.enter(SkipPhase.SKIPPING, "clear of terrain");
            }

            return;
        }

        if (SkipState.is(SkipPhase.SKIPPING)) {
            if (settleGrace > 0 && Double.isFinite(settledY) && player.getY() >= settledY - SETTLE_TOLERANCE) {
                return;
            }

            rescueAttempts = 0;
            rescueCooldown = 0;
            SkipState.enter(SkipPhase.RESCUING, "below ground");
        }

        attempt(player, mc, bridge, feet);
    }

    static void markSettled(double y) {
        settledY = y;
        settleGrace = SETTLE_GRACE_TICKS;
    }

    static void clearSettled() {
        settledY = Double.NaN;
        settleGrace = 0;
    }

    static void reset() {
        clearSettled();
        rescueCooldown = 0;
        rescueAttempts = 0;
    }

    private static void attempt(LocalPlayer player, Minecraft mc, ServerBridge bridge, BlockPos feet) {
        if (TerrainProbe.stuckInSolid(player, mc)) {
            SurfaceTeleport.begin(player, bridge, player.getX(), player.getZ(), SurfaceRescue.REASON_SURFACE);
            return;
        }

        if (rescueCooldown > 0) {
            rescueCooldown--;
            return;
        }

        rescueCooldown = RETRY_TICKS;
        rescueAttempts++;
        player.fallDistance = 0.0F;
        boolean serverChunk = bridge.hasChunk(player, feet);
        boolean clientChunk = TerrainProbe.chunkUsable(mc, feet.getX() >> 4, feet.getZ() >> 4);
        if (!serverChunk || !clientChunk) {
            bridge.syncPlayer(player);
        }

        if (!serverChunk) {
            bridge.requestChunk(player, feet);
        }

        boolean impatient = rescueAttempts > CLIENT_CHUNK_PATIENCE;
        if (!serverChunk || (!clientChunk && !impatient)) {
            if (rescueAttempts == 1 || rescueAttempts % LOG_INTERVAL_ATTEMPTS == 0) {
                LOG.debug(
                        "chunk skip rescue: waiting for chunk {} {} (attempt {}, server {}, client {})",
                        feet.getX() >> 4,
                        feet.getZ() >> 4,
                        rescueAttempts,
                        serverChunk,
                        clientChunk);
            }

            return;
        }

        double estimate = TerrainProbe.surfaceEstimate(player, mc, feet);
        if (Double.isNaN(estimate)) {
            return;
        }

        double margin = PhysicsSettings.SAFE_LANDING_MARGIN.get();
        double target = Math.max(estimate + margin, mc.level.getMinY() + MIN_FLOOR_MARGIN);
        boolean safeTarget = TerrainProbe.safeTeleportSpot(mc, player.getX(), target, player.getZ());
        if (player.getY() < target && safeTarget) {
            player.setPos(player.getX(), target, player.getZ());
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0.0F;
            LOG.debug(
                    "chunk skip rescue: lifted onto the surface at y={} after {} attempts",
                    String.format("%.1f", target),
                    rescueAttempts);
            markSettled(player.getY());
            ElytraFlightControl.endFlight(player, "landing rescue");
            SkipState.enter(SkipPhase.COASTING, "lifted onto the surface");
            return;
        }

        markSettled(player.getY());
        SkipState.enter(SkipPhase.SKIPPING, "clear of terrain");
    }
}
