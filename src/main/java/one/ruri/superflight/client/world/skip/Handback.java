package one.ruri.superflight.client.world.skip;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.flight.elytra.ElytraPhysics;
import one.ruri.superflight.client.world.bridge.ServerBridge;
import one.ruri.superflight.config.client.PhysicsSettings;
import org.slf4j.Logger;

final class Handback {
    private static final Logger LOG = ModLog.forClass(Handback.class);
    private static final double HOST_HOVER_ANCHOR_SPEED = 2.0;
    private static final int HOST_HOVER_ANCHOR_TIMEOUT_TICKS = 80;
    private static final double PEER_HOVER_SETTLE_SPEED = 0.08;
    private static final int PEER_HOVER_SETTLE_TIMEOUT_TICKS = 80;
    private static final double REANCHOR_SURFACE_MARGIN = 2.5;
    private static final double MIN_REANCHOR_MARGIN = 1.0;
    private static final int RESYNC_TICKS = 20;

    private static boolean hoverCatchUpRequested;
    private static int hostHoverAnchorTicks;
    private static boolean peerHoverSettling;
    private static int peerHoverSettleTicks;

    private Handback() {}

    static void tick(LocalPlayer player, Minecraft mc, ServerBridge bridge) {
        if (!SkipState.positionHeld() || !ElytraPhysics.isHoverActive()) {
            hoverCatchUpRequested = false;
        }

        if (SkipState.is(SkipPhase.HANDBACK) && !peerHoverSettling && !bridge.syncPending()) {
            SkipState.enter(SkipPhase.NORMAL, "server caught up");
        }

        if (SkipState.is(SkipPhase.COASTING)) {
            tickCoasting(player, mc, bridge);
        }

        if (peerHoverSettling) {
            tickPeerSettling(player, bridge);
        }
    }

    static void noteHover() {
        if (SkipState.positionHeld()) {
            hoverCatchUpRequested = true;
        }
    }

    static boolean settling() {
        return peerHoverSettling;
    }

    static void clear() {
        peerHoverSettling = false;
        peerHoverSettleTicks = 0;
        hostHoverAnchorTicks = 0;
    }

    static void reset() {
        clear();
        hoverCatchUpRequested = false;
    }

    private static void tickCoasting(LocalPlayer player, Minecraft mc, ServerBridge bridge) {
        Vec3 motion = player.getDeltaMovement();
        double horizontalSpeed = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        if (holdHoverAnchor(player, bridge, horizontalSpeed)) {
            TerrainLoad.expect();
            return;
        }

        reopen(player, mc, bridge);
    }

    private static boolean holdHoverAnchor(LocalPlayer player, ServerBridge bridge, double horizontalSpeed) {
        if (!ElytraPhysics.isHoverActive() || !bridge.local() || !hoverCatchUpRequested || player.onGround()) {
            hostHoverAnchorTicks = 0;
            return false;
        }

        if (hostHoverAnchorTicks == 0 && horizontalSpeed > HOST_HOVER_ANCHOR_SPEED) {
            LOG.debug(
                    "hover: coasting at {} blocks/tick, holding the anchor until it slows",
                    String.format("%.2f", horizontalSpeed));
        }

        if (horizontalSpeed > HOST_HOVER_ANCHOR_SPEED && hostHoverAnchorTicks < HOST_HOVER_ANCHOR_TIMEOUT_TICKS) {
            hostHoverAnchorTicks++;
            return true;
        }

        if (hostHoverAnchorTicks > 0) {
            LOG.debug(
                    "hover: anchor released after {} ticks at {} blocks/tick",
                    hostHoverAnchorTicks,
                    String.format("%.2f", horizontalSpeed));
        }

        hostHoverAnchorTicks = 0;
        return false;
    }

    private static void reopen(LocalPlayer player, Minecraft mc, ServerBridge bridge) {
        if (!prepareSafeReanchor(player, mc, bridge)) {
            ServerFlightView.restoreAfterReopen(false);
            return;
        }

        boolean restore = !TerrainLoad.wanted(player) && player.isFallFlying();
        SkipState.enter(SkipPhase.HANDBACK, "reopen");
        ServerFlightView.restoreAfterReopen(restore);
        ViewCenter.follow(mc, player);
        LOG.debug(
                "chunk center aligned to {},{} for gate reopen",
                player.blockPosition().getX() >> 4,
                player.blockPosition().getZ() >> 4);
        bridge.syncPlayer(player);
        if (ElytraPhysics.isHoverActive()) {
            TerrainLoad.expect();
            if (!bridge.local()) {
                peerHoverSettling = true;
                peerHoverSettleTicks = 0;
            }
        }

        ServerFlightView.requestResync(RESYNC_TICKS);
    }

    private static boolean prepareSafeReanchor(LocalPlayer player, Minecraft mc, ServerBridge bridge) {
        BlockPos feet = player.blockPosition();
        boolean hasClientChunk = mc.level != null && mc.level.hasChunkAt(feet);
        boolean stuck = hasClientChunk && TerrainProbe.stuckInSolid(player, mc);
        boolean airborne = !player.onGround();
        if (hasClientChunk || airborne) {
            double ground = TerrainProbe.surfaceEstimate(player, mc, feet);
            if (Double.isNaN(ground)) {
                ground = LodHeights.coarse(player, mc, feet);
            }

            if (!Double.isNaN(ground) && (stuck || airborne) && player.getY() < ground + REANCHOR_SURFACE_MARGIN) {
                double margin = PhysicsSettings.SAFE_LANDING_MARGIN.get();
                double to = ground + Math.max(MIN_REANCHOR_MARGIN, margin) + 1.0;
                player.setPos(player.getX(), Math.max(player.getY(), to), player.getZ());
                player.setDeltaMovement(Vec3.ZERO);
                player.fallDistance = 0.0F;
                feet = player.blockPosition();
                stuck = mc.level != null && mc.level.hasChunkAt(feet) && TerrainProbe.stuckInSolid(player, mc);
            }
        }

        return !stuck || !SurfaceTeleport.beginForStuck(player, bridge);
    }

    private static void tickPeerSettling(LocalPlayer player, ServerBridge bridge) {
        peerHoverSettleTicks++;
        double settleSpeed = player.getDeltaMovement().length();
        boolean stillHover = ElytraPhysics.isHoverActive() && SkipState.is(SkipPhase.HANDBACK);
        if (stillHover
                && settleSpeed > PEER_HOVER_SETTLE_SPEED
                && peerHoverSettleTicks < PEER_HOVER_SETTLE_TIMEOUT_TICKS) {
            return;
        }

        peerHoverSettling = false;
        bridge.syncPlayer(player);
    }
}
