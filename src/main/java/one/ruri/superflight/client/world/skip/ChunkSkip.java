package one.ruri.superflight.client.world.skip;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.flight.elytra.ElytraPhysics;
import one.ruri.superflight.client.flight.route.VoidLimits;
import one.ruri.superflight.client.world.ChunkHoleRepair;
import one.ruri.superflight.client.world.bridge.ServerBridge;
import one.ruri.superflight.client.world.lod.DhCompat;
import one.ruri.superflight.config.client.ChunkSkipSettings;
import one.ruri.superflight.server.world.skip.SurfaceRescue;
import org.slf4j.Logger;

public final class ChunkSkip {
    private static final Logger LOG = ModLog.forClass(ChunkSkip.class);
    private static final double IMPACT_HORIZON_TICKS = 1.25;
    private static final double BLOCK_CENTER_OFFSET = 0.5;
    private static final int PRIME_DH_TICK_MASK = 19;
    private static final long NANOS_PER_MS = 1000000L;
    private static final long SLOW_CLIENT_TICK_MS = 40L;
    private static LocalPlayer trackedPlayer;

    private ChunkSkip() {}

    public static boolean shouldSkipCollision(LocalPlayer player) {
        if (player == null
                || player.isSpectator()
                || !ChunkSkipSettings.chunkSkipEnabled(player.level())
                || !ElytraPhysics.wearingUnit(player)
                || !player.isFallFlying()) {
            if (SkipState.skipping()) {
                SkipState.enter(SkipPhase.COASTING, "flight ended");
            }
            return false;
        }

        if (SkipState.is(SkipPhase.TELEPORTING)) {
            return false;
        }

        Minecraft mc = Minecraft.getInstance();
        ServerBridge bridge = ServerBridge.current(mc);
        if (SkipState.skipping()) {
            if (SkipDecision.slowEnoughToLeave(player)) {
                SkipState.enter(SkipPhase.COASTING, "slow");
                return false;
            }
        } else {
            if (!SkipDecision.shouldEnter(player, mc, bridge)) {
                return false;
            }
            SkipDecision.begin(player, mc, bridge);
        }

        BlockPos impact = TerrainProbe.impact(player, mc, player.getDeltaMovement(), IMPACT_HORIZON_TICKS);
        if (impact != null) {
            double targetX = impact.getX() + BLOCK_CENTER_OFFSET;
            double targetZ = impact.getZ() + BLOCK_CENTER_OFFSET;
            if (!SurfaceTeleport.begin(player, bridge, targetX, targetZ, SurfaceRescue.REASON_SURFACE)) {
                SkipState.enter(SkipPhase.COASTING, "terrain ahead");
            }
            return false;
        }

        return true;
    }

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        ServerClock.observePause(mc.isPaused());
        ServerBridge bridge = ServerBridge.current(mc);
        bridge.sample(mc);
        ServerFlightView.trackLevel(mc);
        ServerFlightView.tickRamp(mc, bridge);
        RenderDistanceOption.recover(mc);
        ClientFlightView.tick(mc);

        LocalPlayer player = mc.player;
        // A respawn or dimension change replaces the player, which restarts the tick count the timers use.
        if (player != trackedPlayer) {
            trackedPlayer = player;
            reset(mc);
        }

        if (player == null
                || mc.level == null
                || player.isSpectator()
                || player.isPassenger()
                || player.getVehicle() != null) {
            reset(mc);
            return;
        }

        ChunkHoleRepair.tick(mc, player, bridge);
        if (!ChunkSkipSettings.chunkSkipEnabled(mc.level) || !ElytraPhysics.wearingUnit(player)) {
            reset(mc);
            return;
        }

        if (mc.isPaused()) {
            return;
        }

        tickFlight(player, mc, bridge);
    }

    private static void tickFlight(LocalPlayer player, Minecraft mc, ServerBridge bridge) {
        long tickStart = System.nanoTime();
        LodHeights.refillBudget();
        if ((player.tickCount & PRIME_DH_TICK_MASK) == 0) {
            DhCompat.primeLevelWrapper();
        }

        SurfaceTeleport.tick(player, mc, bridge);
        TerrainContact.tick(player, mc, bridge);
        if (!player.isFallFlying() && SkipState.skipping()) {
            SkipState.enter(SkipPhase.COASTING, "flight ended");
        }

        SkipDecision.tick(player);
        ViewCenter.tickRelease(mc, player);
        SurfaceTeleport.tickStuck(player, mc, bridge);
        Handback.tick(player, mc, bridge);
        ServerFlightView.tickShrink(mc, bridge);
        ServerFlightView.tickGround(player, bridge);
        TerrainLoad.tick(player, mc);
        ClientFlightView.tickOverdraw(mc, bridge);
        if (RoofCatch.tick(player, mc)) {
            return;
        }

        if (SkipState.positionHeld() && VoidLimits.voidFall(player, mc)) {
            SurfaceTeleport.begin(player, bridge, player.getX(), player.getZ(), SurfaceRescue.REASON_VOID);
        }

        ViewCenter.tick(mc, player);
        TerrainRescue.tick(player, mc, bridge);
        ServerFlightView.applyInitial(bridge);
        ServerFlightView.enforceGround(mc, bridge);

        long tickMs = (System.nanoTime() - tickStart) / NANOS_PER_MS;
        if (tickMs >= SLOW_CLIENT_TICK_MS) {
            LOG.debug(
                    "slow client tick {} ms (phase={} clientRd={} tracking={})",
                    tickMs,
                    SkipState.phase(),
                    mc.options.renderDistance().get(),
                    bridge.trackingViewDistance());
        }
    }

    public static void onServerTick(MinecraftServer server) {
        try {
            ServerBridge.current(Minecraft.getInstance()).serverTick();
        } catch (RuntimeException error) {
            LOG.debug("server tick bridge failed: {}", error.toString());
        }

        ServerClock.markServerTick();
    }

    public static void onLevelUnload(Level level) {
        if (level == null || !level.isClientSide()) {
            return;
        }

        ClientFlightView.onLevelUnload(Minecraft.getInstance());
    }

    public static void onLoggingOut() {
        ClientFlightView.onLoggingOut(Minecraft.getInstance());
    }

    public static void onHoverEntered(LocalPlayer player) {
        Handback.noteHover();
        if (player != null) {
            ServerBridge.current(Minecraft.getInstance()).setBodyProtected(player, false);
        }
    }

    public static boolean isSkipping() {
        return SkipState.skipping();
    }

    public static boolean isPositionStale() {
        return SkipState.positionHeld();
    }

    public static boolean isSurfaceTpPending() {
        return SkipState.is(SkipPhase.TELEPORTING);
    }

    public static boolean isTerrainLoading() {
        if (SkipState.is(SkipPhase.TELEPORTING)) {
            return true;
        }

        if (!TerrainLoad.expected()) {
            return false;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.level == null) {
            return false;
        }

        return !TerrainProbe.underFootReady(mc, mc.player.blockPosition());
    }

    public static int surfaceTpWaitSeconds() {
        if (!SkipState.is(SkipPhase.TELEPORTING)) {
            return 0;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null) {
            return 0;
        }

        return SurfaceTeleport.waitSeconds(mc.player);
    }

    private static void reset(Minecraft mc) {
        SkipState.enter(SkipPhase.NORMAL, "reset");
        SkipDecision.reset();
        SurfaceTeleport.reset();
        TerrainRescue.reset();
        Handback.reset();
        TerrainLoad.reset();
        RoofCatch.reset();
        ViewCenter.reset();
        ClientFlightView.reset(mc);
        ServerFlightView.reset(mc);
    }
}
