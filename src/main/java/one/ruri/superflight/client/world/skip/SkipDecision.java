package one.ruri.superflight.client.world.skip;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.world.bridge.ServerBridge;
import one.ruri.superflight.config.client.ChunkSkipSettings;
import org.slf4j.Logger;

final class SkipDecision {
    private static final Logger LOG = ModLog.forClass(SkipDecision.class);
    private static final double SAFE_PACKET_SPEED = 7.0;
    private static final double EXIT_HYSTERESIS_MARGIN = 0.5;
    private static final int PRESSURE_CONFIRM_TICKS = 2;
    private static final int REENGAGE_COOLDOWN_TICKS = 20;
    private static final int EXIT_CHUNK_GRACE_TICKS = 80;
    private static final double ENTRY_BLOCK_HORIZON_TICKS = 1.5;
    private static final double MIN_LOOKAHEAD_HSPEED = 0.05;
    private static final double MIN_LOOKAHEAD_DISTANCE = 8.0;
    private static final double TICKS_PER_SECOND = 20.0;
    private static final double[] LOOKAHEAD_SECONDS = {0.5, 1.0};
    private static final double DROP_MIN_CLEARANCE = 20.0;
    private static final double DROP_STEEP_VY = -0.15;
    private static final double DROP_STEEP_MIN_CLEARANCE = 80.0;

    private static int pressureTicks;
    private static int reengageCooldown;
    private static int chunkPressureGraceTicks;
    private static int exitBelowThresholdTicks;

    private SkipDecision() {}

    static boolean shouldEnter(LocalPlayer player, Minecraft mc, ServerBridge bridge) {
        exitBelowThresholdTicks = 0;
        if (mc.level == null || !bridge.canReanchor()) {
            pressureTicks = 0;
            return false;
        }

        Vec3 motion = player.getDeltaMovement();
        double speed = motion.length();
        double exitSpeed = ChunkSkipSettings.CHUNK_SKIP_EXIT_SPEED.get();
        double clampedExit = exitSpeed > 0.0 ? Math.min(exitSpeed, SAFE_PACKET_SPEED - EXIT_HYSTERESIS_MARGIN) : 0.0;
        boolean postExitRestoring = reengageCooldown > 0
                || chunkPressureGraceTicks > 0
                || SkipState.is(SkipPhase.HANDBACK)
                || bridge.syncPending()
                || ClientFlightView.shrunk()
                || (bridge.local() && ServerFlightView.resyncPending());
        boolean aboveExitBand = clampedExit <= 0.0 || speed > clampedExit;
        boolean safeToDrop = canDropCollisionNow(player, mc);
        boolean chunkPressure =
                !postExitRestoring && aboveExitBand && !chunkReadyWithMargin(mc, bridge, player, motion);
        boolean packetPressure = player.isFallFlying() && speed > SAFE_PACKET_SPEED;
        boolean wantsSkip = packetPressure || (chunkPressure && safeToDrop);
        boolean terrainBlocked =
                wantsSkip && TerrainProbe.impact(player, mc, motion, ENTRY_BLOCK_HORIZON_TICKS) != null;
        if (terrainBlocked || !wantsSkip) {
            pressureTicks = 0;
            return false;
        }

        pressureTicks = packetPressure ? PRESSURE_CONFIRM_TICKS : pressureTicks + 1;
        return pressureTicks >= PRESSURE_CONFIRM_TICKS;
    }

    static boolean slowEnoughToLeave(LocalPlayer player) {
        pressureTicks = 0;
        double exitSpeed = ChunkSkipSettings.CHUNK_SKIP_EXIT_SPEED.get();
        if (exitSpeed <= 0.0
                || !player.isFallFlying()
                || SkipState.is(SkipPhase.TELEPORTING)
                || SkipState.is(SkipPhase.RESCUING)) {
            exitBelowThresholdTicks = 0;
            return false;
        }

        double clampedExit = Math.min(exitSpeed, SAFE_PACKET_SPEED - EXIT_HYSTERESIS_MARGIN);
        double speed = player.getDeltaMovement().length();
        int holdTicks = Math.max(0, ChunkSkipSettings.CHUNK_SKIP_EXIT_HOLD_TICKS.get());
        if (speed > clampedExit) {
            exitBelowThresholdTicks = 0;
            return false;
        }

        exitBelowThresholdTicks++;
        if (exitBelowThresholdTicks < Math.max(1, holdTicks)) {
            return false;
        }

        exitBelowThresholdTicks = 0;
        LOG.debug(
                "chunk skip auto-off at {} blocks/tick (exit threshold {}, held {} ticks)",
                String.format("%.2f", speed),
                String.format("%.2f", clampedExit),
                holdTicks);
        return true;
    }

    static void begin(LocalPlayer player, Minecraft mc, ServerBridge bridge) {
        pressureTicks = 0;
        exitBelowThresholdTicks = 0;
        chunkPressureGraceTicks = 0;
        SurfaceTeleport.clearCooldowns();
        LodHeights.restartProbe();
        TerrainRescue.clearSettled();
        bridge.cancelPendingSync();
        Handback.clear();
        ClientFlightView.onSkipStart();
        ViewCenter.clear();
        SkipState.enter(SkipPhase.SKIPPING, "too fast for chunks");
        ServerFlightView.beginFlight(bridge);
        double speed = player.getDeltaMovement().length();
        int clientRd = mc.options != null ? mc.options.renderDistance().get() : -1;
        LOG.debug(
                "chunk skip on at {} blocks/tick (clientRd={}, tracking={})",
                String.format("%.1f", speed),
                clientRd,
                bridge.trackingViewDistance());
    }

    static void startCooldown() {
        reengageCooldown = REENGAGE_COOLDOWN_TICKS;
        chunkPressureGraceTicks = EXIT_CHUNK_GRACE_TICKS;
        exitBelowThresholdTicks = 0;
    }

    static void tick(LocalPlayer player) {
        if (reengageCooldown > 0) {
            reengageCooldown--;
        }

        if (chunkPressureGraceTicks > 0) {
            chunkPressureGraceTicks--;
        }

        if (!player.isFallFlying()) {
            pressureTicks = 0;
            exitBelowThresholdTicks = 0;
        }
    }

    static void reset() {
        pressureTicks = 0;
        reengageCooldown = 0;
        chunkPressureGraceTicks = 0;
        exitBelowThresholdTicks = 0;
    }

    private static boolean chunkReadyWithMargin(Minecraft mc, ServerBridge bridge, LocalPlayer player, Vec3 motion) {
        BlockPos feet = player.blockPosition();
        if (mc.level == null || !mc.level.hasChunkAt(feet) || !bridge.hasChunk(player, feet)) {
            return false;
        }

        double hspeed = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        if (hspeed < MIN_LOOKAHEAD_HSPEED) {
            return true;
        }

        double dirX = motion.x / hspeed;
        double dirZ = motion.z / hspeed;
        for (double seconds : LOOKAHEAD_SECONDS) {
            double dist = Math.max(MIN_LOOKAHEAD_DISTANCE, hspeed * TICKS_PER_SECOND * seconds);
            int aheadX = (int) Math.floor(player.getX() + dirX * dist);
            int aheadZ = (int) Math.floor(player.getZ() + dirZ * dist);
            if (!bridge.hasChunk(player, new BlockPos(aheadX, feet.getY(), aheadZ))) {
                return false;
            }
        }

        return true;
    }

    private static boolean canDropCollisionNow(LocalPlayer player, Minecraft mc) {
        double above = Double.NaN;
        BlockPos feet = player.blockPosition();
        if (mc.level != null && mc.level.hasChunkAt(feet)) {
            double surface = TerrainProbe.surfaceEstimate(player, mc, feet);
            if (!Double.isNaN(surface)) {
                above = player.getY() - surface;
            }
        }

        if (!Double.isNaN(above) && above < DROP_MIN_CLEARANCE) {
            return false;
        }

        double vy = player.getDeltaMovement().y;
        return !(vy < DROP_STEEP_VY) || (!Double.isNaN(above) && !(above < DROP_STEEP_MIN_CLEARANCE));
    }
}
