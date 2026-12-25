package one.ruri.superflight.client.world.skip;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.flight.elytra.ElytraFlightControl;
import one.ruri.superflight.client.flight.elytra.ElytraPhysics;
import one.ruri.superflight.client.world.bridge.RescueResult;
import one.ruri.superflight.client.world.bridge.ServerBridge;
import one.ruri.superflight.server.world.skip.SurfaceRescue;
import org.slf4j.Logger;

final class SurfaceTeleport {
    private static final Logger LOG = ModLog.forClass(SurfaceTeleport.class);
    private static final int SETTLE_COOLDOWN_TICKS = 100;
    private static final int FAIL_COOLDOWN_TICKS = 200;
    private static final int MAX_WAIT_TICKS = 600;
    private static final int RETRY_INTERVAL_TICKS = 40;
    private static final int VOID_RETRY_LEAD_TICKS = 36;
    private static final int WAIT_LOG_INTERVAL_TICKS = 200;
    private static final int LANDED_SETTLE_TICKS = 2;
    private static final int TICKS_PER_SECOND = 20;
    private static final int RESYNC_TICKS = 20;
    private static final int PREWARM_CONFIRM_TICKS = 10;
    private static final int BURROW_TRIGGER_TICKS = 10;
    private static final int SOLID_STUCK_TRIGGER_TICKS = 20;
    private static final double ARRIVAL_MOVE_THRESHOLD = 0.5;
    private static final double REMOTE_COLUMN_TOLERANCE = 2.0;
    private static final double REMOTE_MAX_SPEED_SQR = 0.01;
    private static final double PREWARM_MAX_HSPEED = 4.0;
    private static final double PREWARM_MAX_VY = -0.2;

    private static int settleCooldown;
    private static int failCooldown;
    private static int startTick;
    private static int lastRetick;
    private static int lastWaitLogTick = Integer.MIN_VALUE;
    private static double startX;
    private static double startY;
    private static double startZ;
    private static double targetX;
    private static double targetZ;
    private static int reason;
    private static boolean landed;
    private static int landedTick;
    private static int prewarmSurfaceTicks;
    private static int solidStuckTicks;
    private static int burrowTicks;

    private SurfaceTeleport() {}

    static boolean begin(LocalPlayer player, ServerBridge bridge, double x, double z, int rescueReason) {
        if (SkipState.is(SkipPhase.TELEPORTING)) {
            return true;
        }

        if (player == null || bridge == null) {
            return false;
        }

        if (rescueReason != SurfaceRescue.REASON_VOID && (settleCooldown > 0 || failCooldown > 0)) {
            return false;
        }

        if (rescueReason == SurfaceRescue.REASON_VOID) {
            settleCooldown = 0;
            failCooldown = 0;
        }

        bridge.takeRescueResult();
        Handback.clear();
        startTick = player.tickCount;
        lastRetick = player.tickCount;
        lastWaitLogTick = Integer.MIN_VALUE;
        startX = player.getX();
        startY = player.getY();
        startZ = player.getZ();
        targetX = x;
        targetZ = z;
        reason = rescueReason;
        landed = false;
        landedTick = 0;
        ElytraFlightControl.endFlight(player, "surface rescue");
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0.0F;
        SkipState.enter(
                SkipPhase.TELEPORTING, rescueReason == SurfaceRescue.REASON_VOID ? "void rescue" : "surface rescue");
        TerrainLoad.expect();
        ServerFlightView.requestResync(0);
        bridge.cancelPendingSync();
        ClientFlightView.clearHandoffWait();
        bridge.beginSurfaceRescue(player, x, startY, z, rescueReason);
        return true;
    }

    static boolean beginForStuck(LocalPlayer player, ServerBridge bridge) {
        settleCooldown = 0;
        return begin(player, bridge, player.getX(), player.getZ(), SurfaceRescue.REASON_SURFACE);
    }

    static void tick(LocalPlayer player, Minecraft mc, ServerBridge bridge) {
        if (settleCooldown > 0) {
            settleCooldown--;
        }

        if (failCooldown > 0) {
            failCooldown--;
        }

        if (!SkipState.is(SkipPhase.TELEPORTING)) {
            maybePrewarmSurfaceTarget(player, mc, bridge);
            return;
        }

        RescueResult result = bridge.takeRescueResult();
        if (result == RescueResult.FAILED) {
            fail(player, "surface teleport failed");
            return;
        }

        int elapsedTicks = player.tickCount - startTick;
        if (elapsedTicks > MAX_WAIT_TICKS) {
            LOG.warn(
                    "surface tp: timed out after {}s for column {} {}",
                    elapsedTicks / TICKS_PER_SECOND,
                    targetX,
                    targetZ);
            fail(player, "surface teleport timed out");
            return;
        }

        if (result == RescueResult.LANDED) {
            landed = true;
            landedTick = player.tickCount;
        }

        double dist = player.position().distanceTo(new Vec3(startX, startY, startZ));
        if (result == RescueResult.LANDED && dist <= ARRIVAL_MOVE_THRESHOLD && reason == SurfaceRescue.REASON_VOID) {
            lastRetick = Math.min(lastRetick, player.tickCount - VOID_RETRY_LEAD_TICKS);
        } else if (hasArrived(player, bridge, dist)) {
            landed = false;
            succeed(player);
            return;
        }

        if (elapsedTicks > 0 && elapsedTicks % WAIT_LOG_INTERVAL_TICKS == 0 && lastWaitLogTick != elapsedTicks) {
            lastWaitLogTick = elapsedTicks;
            LOG.debug(
                    "surface tp: still waiting after {}s for column {} {}",
                    elapsedTicks / TICKS_PER_SECOND,
                    targetX,
                    targetZ);
        }

        if (player.tickCount - lastRetick >= RETRY_INTERVAL_TICKS) {
            lastRetick = player.tickCount;
            bridge.beginSurfaceRescue(player, targetX, startY, targetZ, reason);
        }

        player.setPos(startX, startY, startZ);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0.0F;
        TerrainLoad.expect();
    }

    static void tickStuck(LocalPlayer player, Minecraft mc, ServerBridge bridge) {
        BlockPos feet = player.blockPosition();
        boolean insideSolid = mc.level.hasChunkAt(feet) && TerrainProbe.stuckInSolid(player, mc);
        tickBurrow(insideSolid);
        if (!insideSolid || !ElytraPhysics.wearingUnit(player)) {
            solidStuckTicks = 0;
            return;
        }

        solidStuckTicks++;
        if (solidStuckTicks >= SOLID_STUCK_TRIGGER_TICKS && !SkipState.is(SkipPhase.TELEPORTING)) {
            if (beginForStuck(player, bridge)) {
                solidStuckTicks = 0;
            }
        }
    }

    static int waitSeconds(LocalPlayer player) {
        if (player == null || !SkipState.is(SkipPhase.TELEPORTING)) {
            return 0;
        }

        return Math.max(0, (player.tickCount - startTick) / TICKS_PER_SECOND);
    }

    static void clearCooldowns() {
        settleCooldown = 0;
        failCooldown = 0;
    }

    static void reset() {
        clearCooldowns();
        startTick = 0;
        lastRetick = 0;
        lastWaitLogTick = Integer.MIN_VALUE;
        startX = 0.0;
        startY = 0.0;
        startZ = 0.0;
        targetX = 0.0;
        targetZ = 0.0;
        reason = SurfaceRescue.REASON_SURFACE;
        landed = false;
        landedTick = 0;
        prewarmSurfaceTicks = 0;
        solidStuckTicks = 0;
        burrowTicks = 0;
    }

    private static boolean hasArrived(LocalPlayer player, ServerBridge bridge, double dist) {
        boolean resultArrived = landed
                && (dist > ARRIVAL_MOVE_THRESHOLD
                        || (reason != SurfaceRescue.REASON_VOID
                                && player.tickCount - landedTick >= LANDED_SETTLE_TICKS));
        if (resultArrived) {
            return true;
        }

        if (bridge.local()) {
            return false;
        }

        boolean atTargetColumn = Math.abs(player.getX() - (targetX + 0.5)) <= REMOTE_COLUMN_TOLERANCE
                && Math.abs(player.getZ() - (targetZ + 0.5)) <= REMOTE_COLUMN_TOLERANCE;
        return dist > ARRIVAL_MOVE_THRESHOLD
                && atTargetColumn
                && player.getDeltaMovement().lengthSqr() < REMOTE_MAX_SPEED_SQR;
    }

    private static void succeed(LocalPlayer player) {
        SkipState.enter(SkipPhase.NORMAL, "teleport landed");
        settleCooldown = SETTLE_COOLDOWN_TICKS;
        solidStuckTicks = 0;
        burrowTicks = 0;
        TerrainRescue.markSettled(player.getY());
        TerrainLoad.expect();
        ServerFlightView.requestResync(RESYNC_TICKS);
        LOG.debug("chunk skip: surface tp done at y={}", String.format("%.1f", player.getY()));
    }

    private static void fail(LocalPlayer player, String exitReason) {
        failCooldown = FAIL_COOLDOWN_TICKS;
        TerrainLoad.expect();
        if (ElytraFlightControl.hoverAvailable() && !player.isSpectator()) {
            ElytraFlightControl.requestHover();
        }

        SkipState.enter(SkipPhase.COASTING, exitReason);
    }

    private static void tickBurrow(boolean insideSolid) {
        if (!SkipState.skipping() || !insideSolid) {
            burrowTicks = 0;
            return;
        }

        burrowTicks++;
        if (burrowTicks >= BURROW_TRIGGER_TICKS) {
            burrowTicks = 0;
            SkipState.enter(SkipPhase.COASTING, "stuck in terrain");
        }
    }

    private static void maybePrewarmSurfaceTarget(LocalPlayer player, Minecraft mc, ServerBridge bridge) {
        if (!bridge.local() || !ElytraPhysics.wearingUnit(player)) {
            prewarmSurfaceTicks = 0;
            return;
        }

        Vec3 motion = player.getDeltaMovement();
        double hspeed = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        boolean hovering = ElytraPhysics.isHoverActive();
        boolean slowDescent = hspeed < PREWARM_MAX_HSPEED && motion.y < PREWARM_MAX_VY;
        if (!hovering && (!slowDescent || !SkipState.positionHeld())) {
            prewarmSurfaceTicks = 0;
            return;
        }

        if (++prewarmSurfaceTicks < PREWARM_CONFIRM_TICKS) {
            return;
        }

        prewarmSurfaceTicks = 0;
        if (!TerrainProbe.underFootReady(mc, player.blockPosition())) {
            bridge.prewarmSurfaceRescue(player, player.getX(), player.getZ());
        }
    }
}
