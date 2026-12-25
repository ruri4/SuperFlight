package one.ruri.superflight.client.world.skip;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.Level;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.world.bridge.ServerBridge;
import one.ruri.superflight.config.client.ChunkSkipSettings;
import org.slf4j.Logger;

final class ServerFlightView {
    private static final Logger LOG = ModLog.forClass(ServerFlightView.class);
    private static final int MIN_VIEW_DISTANCE = 2;
    private static final int MAX_VIEW_DISTANCE = 32;
    private static final int VANILLA_FALLBACK_VIEW_DISTANCE = 12;
    private static final int GROUND_RESYNC_TICKS = 5;
    private static final GroundViewRamp GROUND_VIEW_RAMP = new GroundViewRamp();

    private static Level lastLevel;
    private static boolean viewDistanceApplied;
    private static int lastPlayerListViewDistance = -1;
    private static int groundViewResyncTicks;
    private static int appliedViewDistance = -1;
    private static boolean pilotViewActive;
    private static boolean restoreViewAfterFlightReopen;

    private ServerFlightView() {}

    static void trackLevel(Minecraft mc) {
        if (mc.level == null) {
            return;
        }
        if (mc.level != lastLevel) {
            lastLevel = mc.level;
            viewDistanceApplied = false;
            FlightShrink.onNewLevel();
            lastPlayerListViewDistance = -1;
            groundViewResyncTicks = 0;
        }
        FlightShrink.ageLevel();
    }

    // Runs outside flight state checks so a ramp completes after the drive is removed.
    static void tickRamp(Minecraft mc, ServerBridge bridge) {
        if (!GROUND_VIEW_RAMP.active()) {
            return;
        }
        if (mc.level == null
                || mc.player == null
                || !bridge.local()
                || othersOnline(bridge, mc.player)
                || GROUND_VIEW_RAMP.outdated(bridge.viewDistance())) {
            GROUND_VIEW_RAMP.cancel();
            return;
        }
        if (mc.isPaused() || SkipState.positionHeld() || groundViewResyncTicks > 0 || bridge.syncPending()) {
            return;
        }
        int current = bridge.trackingViewDistance();
        int target = groundViewDistance(mc);
        if (current >= target) {
            GROUND_VIEW_RAMP.cancel();
            return;
        }
        if (GROUND_VIEW_RAMP.stepDue(mc.level.getChunkSource(), mc.player.chunkPosition(), current)) {
            int next = Math.min(target, current + GroundViewRamp.STEP_CHUNKS);
            LOG.debug("ground view distance {} -> {} (target {})", current, next, target);
            reapply(bridge, next);
        }
    }

    static boolean othersOnline(ServerBridge bridge, LocalPlayer player) {
        return bridge != null && bridge.local() && bridge.hasOtherPlayers(player);
    }

    static void apply(ServerBridge bridge, int target) {
        if (!bridge.local()) {
            return;
        }
        int clamped = Math.max(MIN_VIEW_DISTANCE, target);
        LocalPlayer player = Minecraft.getInstance().player;
        if (othersOnline(bridge, player)) {
            appliedViewDistance = clamped;
            if (SkipState.positionHeld()
                    && clamped == MIN_VIEW_DISTANCE
                    && player != null
                    && bridge.setPilotViewDistance(player, clamped)) {
                pilotViewActive = true;
            }
            return;
        }
        if (clamped != appliedViewDistance) {
            appliedViewDistance = clamped;
            bridge.setViewDistance(clamped);
        }
    }

    static void beginFlight(ServerBridge bridge) {
        FlightShrink.begin();
        restoreViewAfterFlightReopen = false;
        groundViewResyncTicks = 0;
        if (ChunkSkipSettings.ENABLE_LANDING_RITUAL.get()
                && ChunkSkipSettings.TEST_SHRINK_SERVER_VIEW_DISTANCE.get()
                && FlightShrink.allowedAtStart()) {
            apply(bridge, MIN_VIEW_DISTANCE);
        }
    }

    static void requestResync(int ticks) {
        groundViewResyncTicks = ticks;
    }

    static void extendResync(int ticks) {
        groundViewResyncTicks = Math.max(groundViewResyncTicks, ticks);
    }

    static boolean resyncPending() {
        return groundViewResyncTicks > 0;
    }

    static void restoreAfterReopen(boolean restore) {
        restoreViewAfterFlightReopen = restore;
    }

    static boolean restoringAfterReopen() {
        return restoreViewAfterFlightReopen;
    }

    static void tickShrink(Minecraft mc, ServerBridge bridge) {
        FlightShrink.countSettled(bridge);
        if (!SkipState.positionHeld()
                || !ChunkSkipSettings.ENABLE_LANDING_RITUAL.get()
                || !ChunkSkipSettings.TEST_SHRINK_SERVER_VIEW_DISTANCE.get()
                || !FlightShrink.serverSettled()
                || appliedViewDistance == MIN_VIEW_DISTANCE
                || FlightShrink.abandoned()) {
            return;
        }
        int desiredFlightRd = ChunkSkipSettings.FLIGHT_RENDER_DISTANCE.get();
        if (FlightShrink.tooLate() && mc.options.renderDistance().get() != desiredFlightRd) {
            FlightShrink.abandon();
            return;
        }
        apply(bridge, MIN_VIEW_DISTANCE);
    }

    static void tickGround(LocalPlayer player, ServerBridge bridge) {
        if (bridge.local()) {
            syncPlayerListViewDistance(bridge);
            tickResync(player, bridge);
        }
        if (restoreViewAfterFlightReopen
                && !SkipState.positionHeld()
                && !ClientFlightView.shrunk()
                && (!bridge.local() || groundViewResyncTicks == 0)
                && !bridge.syncPending()
                && !SkipState.is(SkipPhase.HANDBACK)) {
            restoreViewAfterFlightReopen = false;
        }
    }

    static void applyInitial(ServerBridge bridge) {
        if (!viewDistanceApplied && bridge.local()) {
            apply(bridge, configuredViewDistance(bridge));
            viewDistanceApplied = true;
        }
    }

    static void enforceGround(Minecraft mc, ServerBridge bridge) {
        if (mc == null
                || mc.options == null
                || SkipState.positionHeld()
                || ClientFlightView.shrunk()
                || ClientFlightView.anchorGrace()
                || !distantHorizonsLoaded()
                || bridge == null) {
            return;
        }
        reapply(bridge, groundViewDistance(mc));
    }

    static boolean canShrinkClient() {
        return FlightShrink.allowedForClient(appliedViewDistance == MIN_VIEW_DISTANCE);
    }

    static boolean pilotViewActive() {
        return pilotViewActive;
    }

    static void forgetApplied() {
        appliedViewDistance = -1;
    }

    static boolean distantHorizonsLoaded() {
        return FabricLoader.getInstance().isModLoaded("distanthorizons");
    }

    static void releasePilotView(ServerBridge bridge, LocalPlayer player) {
        if (pilotViewActive) {
            bridge.clearPilotViewDistance(player);
            pilotViewActive = false;
        }
    }

    static void reset(Minecraft mc) {
        ServerBridge bridge = ServerBridge.current(mc);
        restoreAbandonedFlightView(mc, bridge);
        forgetApplied();
        releasePilotView(bridge, mc.player);
        groundViewResyncTicks = 0;
        FlightShrink.reset();
        restoreViewAfterFlightReopen = false;
    }

    private static void syncPlayerListViewDistance(ServerBridge bridge) {
        int playerListRd = bridge.viewDistance();
        if (playerListRd < MIN_VIEW_DISTANCE || playerListRd == lastPlayerListViewDistance) {
            return;
        }
        boolean settingChanged = lastPlayerListViewDistance >= MIN_VIEW_DISTANCE;
        lastPlayerListViewDistance = playerListRd;
        if (SkipState.positionHeld()) {
            return;
        }
        if (settingChanged) {
            reapply(bridge, playerListRd);
        }
        groundViewResyncTicks = GROUND_RESYNC_TICKS;
    }

    private static void tickResync(LocalPlayer player, ServerBridge bridge) {
        if (SkipState.positionHeld()
                || groundViewResyncTicks <= 0
                || bridge.syncPending()
                || (!TerrainLoad.wanted(player) && !restoreViewAfterFlightReopen)) {
            return;
        }
        groundViewResyncTicks--;
        if (groundViewResyncTicks == 0) {
            restoreGroundView(Minecraft.getInstance(), bridge);
        }
    }

    private static int effectiveServerViewDistance() {
        if (!distantHorizonsLoaded()) {
            return VANILLA_FALLBACK_VIEW_DISTANCE;
        }
        return Math.max(MIN_VIEW_DISTANCE, ChunkSkipSettings.SERVER_VIEW_DISTANCE.get());
    }

    private static int configuredViewDistance(ServerBridge bridge) {
        return Math.min(effectiveServerViewDistance(), Math.max(MIN_VIEW_DISTANCE, bridge.viewDistance()));
    }

    private static int groundViewDistance(Minecraft mc) {
        int own = ClientFlightView.ownRenderDistance(mc);
        return own > 0 ? Math.max(MIN_VIEW_DISTANCE, Math.min(MAX_VIEW_DISTANCE, own)) : effectiveServerViewDistance();
    }

    private static void reapply(ServerBridge bridge, int target) {
        if (!bridge.local()) {
            return;
        }
        int clamped = Math.max(MIN_VIEW_DISTANCE, target);
        appliedViewDistance = clamped;
        LocalPlayer player = Minecraft.getInstance().player;
        if (!othersOnline(bridge, player)) {
            bridge.setViewDistance(clamped);
            return;
        }
        if (bridge.syncPending() || !pilotViewActive || player == null) {
            return;
        }
        bridge.clearPilotViewDistance(player);
        pilotViewActive = false;
        appliedViewDistance = Math.max(MIN_VIEW_DISTANCE, bridge.viewDistance());
    }

    private static void restoreGroundView(Minecraft mc, ServerBridge bridge) {
        int target = groundViewDistance(mc);
        if (!othersOnline(bridge, mc.player) && bridge.trackingViewDistance() < target) {
            GROUND_VIEW_RAMP.start(bridge.viewDistance());
            return;
        }
        GROUND_VIEW_RAMP.cancel();
        reapply(bridge, target);
    }

    // Restores view distance after flights that end without landing, such as death or removing the drive.
    private static void restoreAbandonedFlightView(Minecraft mc, ServerBridge bridge) {
        if (mc.level != null
                && bridge.local()
                && appliedViewDistance > 0
                && appliedViewDistance < groundViewDistance(mc)) {
            restoreGroundView(mc, bridge);
        }
    }
}
