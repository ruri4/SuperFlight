package one.ruri.superflight.client.world.skip;

import net.minecraft.client.Minecraft;
import one.ruri.superflight.client.world.bridge.ServerBridge;
import one.ruri.superflight.client.world.lod.DhTuning;
import one.ruri.superflight.config.client.ChunkSkipSettings;
import one.ruri.superflight.server.world.skip.PilotChunkRadius;

final class ClientFlightView {
    private static final int HANDOFF_VIEW_GRACE_TICKS = 20;
    private static final int INHIBIT_STABLE_TICKS = 20;
    private static final int GROUND_VIEW_RESYNC_TICKS = 20;
    private static final int FLIGHT_VIEW_DISTANCE = 2;
    private static final int MIN_OVERDRAW_CHUNKS = 2;
    private static final float MIN_OVERDRAW = 0.05F;
    private static final float MAX_OVERDRAW = 1.0F;

    private static int savedRenderDistance = -1;
    private static int playerRenderDistance = -1;
    private static boolean sharedFlightView;
    private static boolean anchorViewGraceActive;
    private static int inhibitStableOnTicks;
    private static int handoffViewWaitTicks;

    private ClientFlightView() {}

    static void tick(Minecraft mc) {
        if (mc.options == null) {
            return;
        }
        ServerBridge bridge = ServerBridge.current(mc);
        if (anchorViewGraceActive && !bridge.syncPending()) {
            anchorViewGraceActive = false;
            ServerFlightView.extendResync(GROUND_VIEW_RESYNC_TICKS);
        }
        boolean shared = ServerFlightView.othersOnline(bridge, mc.player);
        if (!tickShared(mc, bridge, shared)) {
            return;
        }
        inhibitStableOnTicks = SkipState.positionHeld() ? inhibitStableOnTicks + 1 : 0;
        if (!tickRestore(mc, bridge)) {
            return;
        }
        tickShrink(mc, shared);
    }

    static void tickOverdraw(Minecraft mc, ServerBridge bridge) {
        int clientChunks = Math.max(MIN_OVERDRAW_CHUNKS, mc.options.getEffectiveRenderDistance());
        int coveredChunks = Math.max(MIN_OVERDRAW_CHUNKS, bridge.trackingViewDistance());
        int lodStartChunks = Math.max(MIN_OVERDRAW_CHUNKS, coveredChunks - 1);
        float overdraw = SkipState.positionHeld()
                ? 0.0F
                : Math.max(MIN_OVERDRAW, Math.min(MAX_OVERDRAW, (float) lodStartChunks / clientChunks));
        if (ChunkSkipSettings.TEST_WRITE_DH_OVERDRAW.get()) {
            DhTuning.setOverdraw(overdraw);
            DhTuning.setDitherFade(false);
            return;
        }
        DhTuning.restoreOverdraw();
        DhTuning.restoreDitherFade();
    }

    static void onSkipStart() {
        handoffViewWaitTicks = 0;
        anchorViewGraceActive = false;
    }

    static void clearHandoffWait() {
        handoffViewWaitTicks = 0;
    }

    static boolean shrunk() {
        return savedRenderDistance >= 0;
    }

    static boolean anchorGrace() {
        return anchorViewGraceActive;
    }

    static int ownRenderDistance(Minecraft mc) {
        if (savedRenderDistance > 0) {
            return savedRenderDistance;
        }
        if (playerRenderDistance > 0) {
            return playerRenderDistance;
        }
        return RenderDistanceOption.get(mc);
    }

    static void onLevelUnload(Minecraft mc) {
        if (mc.options != null) {
            restoreSaved(mc, "collect (unload)");
        }
        DhTuning.restoreAll();
    }

    static void onLoggingOut(Minecraft mc) {
        if (mc.options != null) {
            restoreSaved(mc, "collect (logout)");
        }
        ServerFlightView.releasePilotView(ServerBridge.current(mc), mc.player);
        PilotChunkRadius.setSuppressIntegratedViewSync(false);
        sharedFlightView = false;
        DhTuning.restoreAll();
    }

    static void reset(Minecraft mc) {
        restoreSaved(mc, "reset state");
        if (playerRenderDistance > 0) {
            if (mc.options != null && RenderDistanceOption.get(mc) != playerRenderDistance) {
                RenderDistanceOption.set(mc, playerRenderDistance, "ground clamp released");
            }
            RenderDistanceOption.persist(playerRenderDistance);
            playerRenderDistance = -1;
        }
        DhTuning.restoreOverdraw();
        DhTuning.restoreDitherFade();
        PilotChunkRadius.setSuppressIntegratedViewSync(false);
        savedRenderDistance = -1;
        playerRenderDistance = -1;
        sharedFlightView = false;
        anchorViewGraceActive = false;
        inhibitStableOnTicks = 0;
        handoffViewWaitTicks = 0;
    }

    private static boolean tickShared(Minecraft mc, ServerBridge bridge, boolean shared) {
        if (!shared) {
            sharedFlightView = false;
        }
        if (ServerFlightView.pilotViewActive() && !shared && mc.player != null) {
            ServerFlightView.releasePilotView(bridge, mc.player);
            ServerFlightView.forgetApplied();
        }
        if (!shared) {
            PilotChunkRadius.setSuppressIntegratedViewSync(anchorViewGraceActive);
            return true;
        }
        bridge.clearViewDistanceOverride();
        if (savedRenderDistance >= 0 && !sharedFlightView) {
            PilotChunkRadius.setSuppressIntegratedViewSync(false);
            playerRenderDistance = savedRenderDistance;
            restoreSaved(mc, "restore for shared server");
            return false;
        }
        boolean sharedFlight = SkipState.positionHeld()
                || savedRenderDistance >= 0
                || ServerFlightView.pilotViewActive()
                || anchorViewGraceActive;
        PilotChunkRadius.setSuppressIntegratedViewSync(sharedFlight);
        if (SkipState.positionHeld() && mc.player != null && !ServerFlightView.pilotViewActive()) {
            ServerFlightView.apply(bridge, FLIGHT_VIEW_DISTANCE);
        }
        return true;
    }

    private static boolean tickRestore(Minecraft mc, ServerBridge bridge) {
        if (!ChunkSkipSettings.TEST_SHRINK_CLIENT_RENDER_DISTANCE.get()) {
            if (savedRenderDistance >= 0) {
                restoreSaved(mc, "bisect restore");
                sharedFlightView = false;
            }
            return false;
        }
        if (!SkipState.positionHeld() && savedRenderDistance < 0) {
            RenderDistanceOption.syncBackup(mc, playerRenderDistance);
        }
        if (!ServerFlightView.distantHorizonsLoaded()) {
            if (savedRenderDistance >= 0) {
                restoreSaved(mc, "restore (no DH)");
                sharedFlightView = false;
            }
            return false;
        }
        if (SkipState.is(SkipPhase.TELEPORTING)) {
            return false;
        }
        if (SkipState.positionHeld()) {
            return true;
        }
        if (savedRenderDistance < 0 || (!TerrainLoad.wanted(mc.player) && !ServerFlightView.restoringAfterReopen())) {
            return false;
        }
        if (bridge.syncPending()) {
            if (handoffViewWaitTicks < HANDOFF_VIEW_GRACE_TICKS) {
                handoffViewWaitTicks++;
                return false;
            }
            anchorViewGraceActive = true;
            PilotChunkRadius.setSuppressIntegratedViewSync(true);
            handoffViewWaitTicks = 0;
        } else {
            handoffViewWaitTicks = 0;
        }
        playerRenderDistance = savedRenderDistance;
        restoreSaved(mc, "restore after flight");
        sharedFlightView = false;
        return false;
    }

    private static void tickShrink(Minecraft mc, boolean shared) {
        int flightRd = ChunkSkipSettings.FLIGHT_RENDER_DISTANCE.get();
        if (savedRenderDistance < 0) {
            int playerRd = RenderDistanceOption.get(mc);
            if (playerRd <= flightRd) {
                return;
            }
            savedRenderDistance = playerRd;
            playerRenderDistance = playerRd;
            sharedFlightView = shared;
            RenderDistanceOption.persist(playerRd);
        }
        if (!ServerFlightView.canShrinkClient()) {
            return;
        }
        if (inhibitStableOnTicks < INHIBIT_STABLE_TICKS) {
            return;
        }
        if (FlightShrink.abandoned() || RenderDistanceOption.get(mc) == flightRd) {
            return;
        }
        if (FlightShrink.tooLate()) {
            FlightShrink.abandon();
            return;
        }
        RenderDistanceOption.set(mc, flightRd, "shrink for flight");
    }

    private static void restoreSaved(Minecraft mc, String reason) {
        if (savedRenderDistance < 0) {
            return;
        }
        int restored = savedRenderDistance;
        savedRenderDistance = -1;
        if (mc.options != null) {
            RenderDistanceOption.set(mc, restored, reason);
        }
        RenderDistanceOption.persist(restored);
    }
}
