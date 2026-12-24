package one.ruri.superflight.client.world;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.flight.ElytraPhysics;
import one.ruri.superflight.client.flight.VoidLimits;
import one.ruri.superflight.survival.PathHeights;
import one.ruri.superflight.survival.SurfaceRescue;
import org.slf4j.Logger;

public class ChunkSkip {
    private static final Logger LOG = ModLog.forClass(ChunkSkip.class);
    private static final double SAFE_PACKET_SPEED = 7.0;
    private static final double SAFE_LOOKAHEAD_SECONDS = 1.0;
    private static final long SAFE_SERVER_TICK_MS = 55L;
    private static final long SAFE_SERVER_AGE_MS = 90L;
    private static final int PRESSURE_CONFIRM_TICKS = 2;
    private static final int HANDOFF_VIEW_GRACE_TICKS = 20;
    private static final double PEER_HOVER_SETTLE_SPEED = 0.08;
    private static final int PEER_HOVER_SETTLE_TIMEOUT_TICKS = 80;
    private static final double HOST_HOVER_ANCHOR_SPEED = 2.0;
    private static final int HOST_HOVER_ANCHOR_TIMEOUT_TICKS = 80;
    private static final int SKIP_PHASE_NORMAL = 0;
    private static final int SKIP_PHASE_SKIP = 1;
    private static final int SKIP_PHASE_HANDOFF = 2;
    private static final int SKIP_PHASE_SURFACE_TP = 3;
    private static final int REENGAGE_COOLDOWN_TICKS = 20;
    private static final int EXIT_CHUNK_GRACE_TICKS = 80;
    private static final double EXIT_HYSTERESIS_MARGIN = 0.5;
    private static final int RESCUE_RETRY_TICKS = 5;
    private static final double VOID_MARGIN = 1.0;
    private static final int VOID_RESCUE_TICKS = 60;
    private static final double TERRAIN_SIGNAL_SPEED = 10.0;
    private static final double HEALTH_SIGNAL_SPEED = 8.0;
    private static final double SETTLE_TOLERANCE = 2.0;
    private static final int SETTLE_GRACE_TICKS = 40;
    private static final int CLIENT_CHUNK_PATIENCE = 60;
    private static final int BURROW_TICKS = 10;
    private static final int LANDING_SYNC_DELAY_TICKS = 40;
    private static final int POST_LOAD_GRACE_TICKS = 40;
    private static final double LOD_LOAD_MARGIN = 8.0;
    private static final double LOD_CONTACT_MARGIN = 12.0;
    private static final int LOD_SAMPLES_PER_TICK = 12;
    private static final int PATH_REQUEST_LIMIT = 6;
    private static final int LOD_LOAD_COOLDOWN_TICKS = 20;
    private static final int FLIGHT_VIEW_DISTANCE = 2;
    private static final long SERVER_LAG_TICK_MS = 70L;
    private static final double SERVER_SKIP_MIN_ENGAGE_SPEED = 1.5;
    private static final double TERRAIN_SKIP_MIN_ENGAGE_SPEED = 5.0;
    private static final double SERVER_SKIP_MIN_HEIGHT = 20.0;
    private static final int SERVER_SKIP_HOLD_TICKS = 60;
    private static final long CLIENT_LAG_TICK_MS = 100L;
    private static final long FLIGHT_SHRINK_ENTRY_WINDOW_MS = 3000L;
    private static double threshold;
    private static boolean initialised;
    private static boolean skipWanted;
    private static int pressureTicks;
    private static int terrainVetoNotice;
    private static int handoffViewWaitTicks;
    private static boolean anchorViewGraceActive;
    private static boolean peerHoverSettling;
    private static int peerHoverSettleTicks;
    private static int hostHoverAnchorTicks;
    private static int skipPhase = 0;
    private static int surfaceTpNoLiftTicks;
    private static boolean surfaceTpFallbackUsed;
    private static boolean lastKnownGroundValid;
    private static double lastKnownGroundX;
    private static double lastKnownGroundY;
    private static double lastKnownGroundZ;
    private static String entryReason = "none";
    private static long entryTickMs;
    private static long entryAgeMs;
    private static boolean skipThisTick;
    private static boolean wasSkipping;
    private static boolean rescuePending;
    private static int rescueCooldown;
    private static int rescueAttempts;
    private static boolean voidHold;
    private static int voidEscapeTicks;
    private static int voidStuckTicks;
    private static int roofFloorGrace;
    private static final int ROOF_FLOOR_GRACE_TICKS = 240;
    private static double settledY = 0.0 / 0.0;
    private static int settleGrace;
    private static boolean inhibitPackets;
    private static Object lastLevel;
    private static boolean viewDistanceApplied;
    private static int burrowTicks;
    private static int lowSpeedWaitTicks;
    private static boolean lowSpeedWaitActive;
    private static Vec3 lowSpeedHoldVelocity;
    private static long flightShrinkStartedMs;
    private static boolean flightShrinkAbandoned;
    private static boolean forceLanding;
    private static int reengageCooldown;
    private static int exitBelowThresholdTicks;
    private static int chunkPressureGraceTicks;
    private static int preloadChunkX = -2147483648;
    private static int preloadChunkZ = -2147483648;
    private static int preloadAttempts;
    private static int preloadCooldown;
    private static int preloadHoldTicks;
    private static boolean preloadDone;
    private static int preloadBudget;
    private static int forcedChunkX = -2147483648;
    private static int forcedChunkZ = -2147483648;
    private static boolean landingApproachSynced;
    private static int pushCooldown;
    private static int pushProbeX = -2147483648;
    private static int pushProbeZ;
    private static boolean pushProbePending;
    private static final int[][] LANDING_PATCH = new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static int patchIndex;
    private static int patchCooldown;
    private static int landingSyncDelay;
    private static int predictChunkX = -2147483648;
    private static int predictChunkZ = -2147483648;
    private static int predictCooldown;
    private static boolean landingHoldActive;
    private static int landingHoldTicks;
    private static final int LANDING_HOLD_TIMEOUT_TICKS = 400;
    private static int postLandingCountdown;
    private static int terrainLoadGrace;
    private static int terrainLoadedTicks;
    private static int postLandingPushTicks;
    private static int skipOnTicks;
    private static int inhibitStableOnTicks;
    private static int inhibitStableOffTicks;
    private static int skipOffTicks;
    private static int appliedViewDistance = -1;
    private static int catchUpCooldown;
    private static boolean hoverCatchUpRequested;
    private static int gateHoldTicks;
    private static final int STALE_FLIGHT_GATE_TICKS = 20;
    private static boolean restoreViewAfterFlightReopen;
    private static boolean pilotViewActive;
    private static boolean sharedFlightView;
    private static int viewCenterAlignTicks;
    private static boolean gateWasInhibited;
    private static boolean surfaceTpPending;
    private static int surfaceTpStartTick;
    private static double surfaceTpTargetX;
    private static double surfaceTpTargetZ;
    private static volatile boolean surfaceTpAcked;
    private static int surfaceTpAckTick;
    private static int surfaceTpLastRetick;
    private static final int SURFACE_TP_MAX_WAIT_TICKS = 300;
    private static int surfaceTpCancelCooldown;
    private static int surfaceTpReason;
    private static double surfaceTpStartX;
    private static double surfaceTpStartY;
    private static double surfaceTpStartZ;
    private static int solidStuckTicks;
    private static final int SOLID_STUCK_TRIGGER_TICKS = 20;
    private static final ConcurrentHashMap<Long, double[]> LOD_HEIGHT_CACHE = new ConcurrentHashMap<>();
    private static final Set<Long> LOD_HEIGHT_PENDING = ConcurrentHashMap.newKeySet();
    private static final ExecutorService LOD_HEIGHT_POOL = Executors.newFixedThreadPool(3, runnable -> {
        Thread thread = new Thread(runnable, "superflight-lod-height");
        thread.setDaemon(true);
        return thread;
    });
    private static final ExecutorService LOD_URGENT_POOL = Executors.newFixedThreadPool(3, runnable -> {
        Thread thread = new Thread(runnable, "superflight-lod-urgent");
        thread.setDaemon(true);
        return thread;
    });
    private static final AtomicInteger LOD_URGENT_INFLIGHT = new AtomicInteger();
    private static final int LOD_URGENT_LIMIT = 28;
    private static int lodHeightBudget;
    private static volatile double lodHitX = 0.0 / 0.0;
    private static volatile double lodHitY = 0.0 / 0.0;
    private static volatile double lodHitZ = 0.0 / 0.0;
    private static volatile double lodHitDist = 0.0 / 0.0;
    private static volatile double lodCastX = 0.0 / 0.0;
    private static volatile double lodCastY = 0.0 / 0.0;
    private static volatile double lodCastZ = 0.0 / 0.0;
    private static volatile long lodHitAtMs;
    private static volatile boolean lodRayPending;
    private static final AtomicInteger LOD_QUERY_COUNT = new AtomicInteger();
    private static final AtomicInteger LOD_RAY_COUNT = new AtomicInteger();
    private static final AtomicLong PATH_SAMPLES_REQUESTED = new AtomicLong();
    private static final AtomicLong PATH_SAMPLES_RESOLVED = new AtomicLong();
    private static Level lodHeightLevel;
    private static final long LOD_HEIGHT_TTL_MS = 2000L;
    private static final long LOD_HEIGHT_NAN_TTL_MS = 2000L;
    private static int savedRenderDistance = -1;
    private static int playerRenderDistance = -1;
    private static final Path RENDER_DISTANCE_FILE =
            FabricLoader.getInstance().getConfigDir().resolve("superflight-flight-render-distance.txt");
    private static boolean renderDistanceRecovered;
    private static boolean preloadActive;
    private static int preloadRadius;
    private static int preloadTotal;
    private static int keyPreloadDone;
    private static boolean preloadMode;
    private static boolean preloadGiveUp;
    private static int preloadRetarget;
    private static int modeNoticeTicks;
    private static boolean fallbackLoad;
    private static final GroundViewRamp GROUND_VIEW_RAMP = new GroundViewRamp();
    /** Null when Carry On is not installed. Resolved once because a failed lookup throws. */
    private static final Class<?> CARRY_ON_MANAGER = findCarryOnManager();

    private static int shrinkSettleTicks;
    private static int levelAgeTicks;
    private static int groundViewResyncTicks;
    private static int lastPlayerListViewDistance = -1;
    private static final int PLAYER_LIST_RESYNC_TICKS = 5;
    private static boolean landingAnchorStarted;
    private static int landingAnchorTicks;
    private static boolean hoverLoadPending;
    private static int hoverLoadPendingTicks;
    private static boolean modeNoticeOn;
    private static int preloadCacheRadius = 12;
    private static int intentDescentTicks;
    private static int intentPullUpTicks;
    private static double intentLastVy;
    private static boolean intentCommitted;
    private static double preloadMarkX;
    private static double preloadMarkY;
    private static double preloadMarkZ;
    private static boolean preloadMarkValid;
    private static boolean scanActive;
    private static double scanEyeX;
    private static double scanEyeY;
    private static double scanEyeZ;
    private static double scanDirX;
    private static double scanDirY;
    private static double scanDirZ;
    private static double scanDistance;
    private static int scanCooldown;
    private static boolean refineActive;
    private static double refineLo;
    private static double refineHi;
    private static int refineIter;
    private static int markerIdleTicks;
    private static double markerLastDistance = 0.0 / 0.0;
    private static int markerCheckTicks;
    private static final Set<Long> SCAN_TICKETED = new HashSet<>();
    private static int keyPreloadChunkX;
    private static int keyPreloadChunkZ;
    private static int keyPreloadDoneFlash;
    private static int preloadTicks;
    private static final Set<Long> PRELOAD_TICKETED = new HashSet<>();
    private static volatile long lastServerTickMs;
    private static volatile long lastServerAgeMs;
    private static int serverSlowTicks;
    private static long lastClientTickMs;
    private static int clientSlowTicks;
    private static int landingPushCooldown;
    private static int serverSkipHold;
    private static int landingSurfaceChunkX = -2147483648;
    private static int landingSurfaceChunkZ = -2147483648;
    private static volatile long lastServerTickEndNs;
    private static volatile boolean serverTickClockValid;
    private static long lastSlowServerLogNs;
    private static Field optionValueField;
    private static Field lastViewDistanceField;
    private static boolean directRenderDistanceWarned;
    private static long pauseStartedNs;
    private static long pauseEndedNs;
    private static final int LOD_EV_UNKNOWN = 0;
    private static final int LOD_EV_QUERYING = 1;
    private static final int LOD_EV_KNOWN = 2;
    private static final int LOD_EV_NO_DATA = 3;
    private static volatile long lastDhAnswerMs;
    private static volatile long lastDhQueryDoneMs;
    private static volatile boolean skipProbePaused;
    private static volatile long lastProbeRetryMs;
    private static final double REANCHOR_SURFACE_MARGIN = 2.5;
    private static int prewarmSurfaceTicks;
    private static int surfaceTpPreRetick = -2147483648;

    private static boolean testShrinkClientRd() {
        return !FxConfig.SPEC.isLoaded() || FxConfig.TEST_SHRINK_CLIENT_RENDER_DISTANCE.get();
    }

    private static boolean testShrinkServerViewDistance() {
        return !FxConfig.SPEC.isLoaded() || FxConfig.TEST_SHRINK_SERVER_VIEW_DISTANCE.get();
    }

    private static boolean testWriteDhOverdraw() {
        return !FxConfig.SPEC.isLoaded() || FxConfig.TEST_WRITE_DH_OVERDRAW.get();
    }

    private static boolean testBypassRenderDistanceRebuild() {
        return FxConfig.SPEC.isLoaded() && FxConfig.TEST_BYPASS_RENDER_DISTANCE_REBUILD.get();
    }

    private static boolean setRenderDistanceDirect(Minecraft mc, int value) {
        try {
            if (optionValueField == null) {
                optionValueField = findField(OptionInstance.class, "value", "value");
            }

            if (lastViewDistanceField == null) {
                lastViewDistanceField = findField(LevelRenderer.class, "lastViewDistance", "lastViewDistance");
            }

            optionValueField.set(mc.options.renderDistance(), value);
            lastViewDistanceField.setInt(mc.levelRenderer, mc.options.getEffectiveRenderDistance());
            if (mc.level != null) {
                mc.level.getChunkSource().updateViewRadius(mc.options.getEffectiveRenderDistance());
            }

            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            if (!directRenderDistanceWarned) {
                directRenderDistanceWarned = true;
                LOG.warn("direct render distance change unavailable: {}", error.toString());
            }

            return false;
        }
    }

    private static Field findField(Class<?> type, String official, String srg) throws NoSuchFieldException {
        for (String name : new String[] {official, srg}) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException error) {
                LOG.trace("no declared field named {} on {}", name, type.getName(), error);
            }
        }

        throw new NoSuchFieldException(official);
    }

    private static void setClientRenderDistance(Minecraft mc, int value, String reason) {
        if (mc.options != null) {
            int before = (Integer) mc.options.renderDistance().get();
            if (before != value) {
                boolean direct = testBypassRenderDistanceRebuild() && setRenderDistanceDirect(mc, value);
                long start = System.nanoTime();
                if (!direct) {
                    mc.options.renderDistance().set(value);
                }

                long ms = (System.nanoTime() - start) / 1000000L;
                LOG.debug(
                        "client render distance {} -> {} ({}) took {} ms{}",
                        new Object[] {before, value, reason, ms, direct ? " [direct, no allChanged]" : ""});
            }
        }
    }

    private static void onSkipEntry() {
        surfaceTpCancelCooldown = 0;
        long now = System.currentTimeMillis();
        lastDhAnswerMs = now;
        lastDhQueryDoneMs = now;
        skipProbePaused = false;
        lastProbeRetryMs = 0L;
        exitBelowThresholdTicks = 0;
    }

    public static boolean shouldSkipCollision(LocalPlayer player, double horizontalSpeed) {
        if (player == null
                || player.isSpectator()
                || !FxConfig.SPEC.isLoaded()
                || !FxConfig.chunkSkipEnabled(Minecraft.getInstance().level)) {
            skipWanted = false;
            skipThisTick = false;
            serverSkipHold = 0;
            serverSlowTicks = 0;
            clientSlowTicks = 0;
            return false;
        }

        if (!ElytraPhysics.wearingUnit(player) || !player.isFallFlying()) {
            skipWanted = false;
            skipThisTick = false;
            serverSkipHold = 0;
            serverSlowTicks = 0;
            clientSlowTicks = 0;
            return false;
        }

        if (forceLanding) {
            skipWanted = false;
            skipThisTick = false;
            serverSkipHold = 0;
            serverSlowTicks = 0;
            clientSlowTicks = 0;
            return false;
        }

        boolean wasSkippingBefore = skipWanted;
        skipWanted = evaluate(player, horizontalSpeed);
        if (skipWanted && !wasSkippingBefore) {
            onSkipEntry();
        }

        if (skipWanted) {
            Minecraft mc = Minecraft.getInstance();
            Vec3 motion = player.getDeltaMovement();
            BlockPos impact = realTerrainImpact(player, mc, motion, 1.25);
            if (impact != null) {
                ServerBridge guardBridge = ServerBridge.current(mc);
                if (guardBridge != null) {
                    beginSurfaceTp(player, mc, guardBridge, impact.getX() + 0.5, impact.getZ() + 0.5);
                }

                skipWanted = false;
                skipThisTick = false;
                return false;
            }
        }

        skipThisTick = skipWanted || rescuePending;
        return skipThisTick;
    }

    public static Vec3 guardLowSpeedTerrain(LocalPlayer player, Vec3 next) {
        clearLowSpeedHold();
        return next;
    }

    private static void clearLowSpeedHold() {
        lowSpeedWaitTicks = 0;
        lowSpeedWaitActive = false;
        lowSpeedHoldVelocity = null;
    }

    private static boolean lowSpeedChunksReady(
            Minecraft mc, ServerBridge bridge, LocalPlayer player, BlockPos feet, Vec3 step) {
        BlockPos ahead = new BlockPos((int) Math.floor(player.getX() + step.x), (int) Math.floor(player.getY()), (int)
                Math.floor(player.getZ() + step.z));
        return mc.level != null
                && mc.level.hasChunkAt(feet)
                && mc.level.hasChunkAt(ahead)
                && bridge.hasChunk(player, feet)
                && bridge.hasChunk(player, ahead);
    }

    private static boolean evaluate(LocalPlayer player, double horizontalSpeed) {
        Minecraft mc = Minecraft.getInstance();
        if (terrainVetoNotice > 0) {
            terrainVetoNotice--;
        }

        if (!wasSkipping && !skipWanted) {
            exitBelowThresholdTicks = 0;
            ServerBridge bridge = ServerBridge.current(mc);
            if (mc.level != null && bridge != null && bridge.canReanchor()) {
                Vec3 motion = player.getDeltaMovement();
                double speed = motion.length();
                double exitSpeed = FxConfig.chunkSkipExitSpeed();
                double clampedExit =
                        exitSpeed > 0.0 ? Math.min(exitSpeed, SAFE_PACKET_SPEED - EXIT_HYSTERESIS_MARGIN) : 0.0;
                boolean postExitRestoring = reengageCooldown > 0
                        || chunkPressureGraceTicks > 0
                        || skipPhase == 2
                        || bridge.syncPending()
                        || savedRenderDistance >= 0
                        || (bridge.local() && groundViewResyncTicks > 0);
                boolean aboveExitBand = clampedExit <= 0.0 || speed > clampedExit;
                long observedTick = bridge.observedServerTickMs();
                long tickMs = observedTick >= 0L ? observedTick : lastServerTickMs;
                long serverAgeMs = 0L;
                if (serverTickClockValid && lastServerTickEndNs != 0L) {
                    serverAgeMs = (System.nanoTime() - lastServerTickEndNs) / 1000000L;
                    if (serverAgeMs > 10000L) {
                        serverAgeMs = 0L;
                    }
                }

                lastServerAgeMs = serverAgeMs;
                boolean tickPressure = tickMs > 0L && tickMs >= 55L;
                boolean agePressure = serverAgeMs >= 90L;
                boolean safeToDrop = canDropCollisionNow(player, mc);
                boolean chunkPressure = !postExitRestoring
                        && aboveExitBand
                        && !chunkReadyWithMargin(mc, bridge, player, motion, horizontalSpeed);
                boolean packetPressure = player.isFallFlying() && speed > SAFE_PACKET_SPEED;
                boolean terrainBlocked =
                        (packetPressure || chunkPressure && safeToDrop) && realTerrainBlocksEntry(player, mc, motion);
                if (terrainBlocked && terrainVetoNotice <= 0) {
                    terrainVetoNotice = 40;
                }

                String reason = packetPressure && !terrainBlocked
                        ? "packet-margin speed=" + String.format("%.2f", speed) + " limit="
                                + String.format("%.1f", SAFE_PACKET_SPEED)
                        : (chunkPressure && safeToDrop && !terrainBlocked
                                ? "chunk-margin hspeed=" + String.format("%.2f", horizontalSpeed)
                                        + (tickPressure ? " +server-tick " + tickMs + "ms" : "")
                                        + (agePressure ? " +server-age " + serverAgeMs + "ms" : "")
                                : null);
                if (reason == null) {
                    pressureTicks = 0;
                    return false;
                }

                if (packetPressure) {
                    pressureTicks = 2;
                } else {
                    pressureTicks++;
                }

                if (pressureTicks < 2) {
                    return false;
                }

                threshold = horizontalSpeed;
                entryReason = reason;
                entryTickMs = tickMs;
                entryAgeMs = serverAgeMs;
                return true;
            } else {
                pressureTicks = 0;
                return false;
            }
        } else {
            pressureTicks = 0;
            double exitSpeed = FxConfig.chunkSkipExitSpeed();
            if (exitSpeed > 0.0 && player.isFallFlying() && !surfaceTpPending && !rescuePending && !landingHoldActive) {
                double clampedExit = Math.min(exitSpeed, SAFE_PACKET_SPEED - EXIT_HYSTERESIS_MARGIN);
                double speed = player.getDeltaMovement().length();
                int holdTicks = Math.max(0, FxConfig.chunkSkipExitHoldTicks());
                if (speed <= clampedExit) {
                    exitBelowThresholdTicks++;
                    if (exitBelowThresholdTicks >= Math.max(1, holdTicks)) {
                        exitBelowThresholdTicks = 0;
                        LOG.debug(
                                "chunk skip auto-off at {} blocks/tick (exit threshold {}, held {} ticks)",
                                String.format("%.2f", speed),
                                String.format("%.2f", clampedExit),
                                holdTicks);
                        return false;
                    }
                } else {
                    exitBelowThresholdTicks = 0;
                }
            } else {
                exitBelowThresholdTicks = 0;
            }

            return true;
        }
    }

    private static boolean realTerrainBlocksEntry(LocalPlayer player, Minecraft mc, Vec3 motion) {
        return mc != null && mc.level != null ? realTerrainImpact(player, mc, motion, 1.5) != null : false;
    }

    private static BlockPos realTerrainImpact(LocalPlayer player, Minecraft mc, Vec3 motion, double horizonTicks) {
        if (player != null && mc != null && mc.level != null && motion != null) {
            double speed = motion.length();
            double span = speed * horizonTicks;
            int steps = Math.max(4, Math.min(140, (int) Math.ceil(span)));
            int lastCx = -2147483648;
            int lastCz = -2147483648;
            boolean lastLoaded = false;

            for (int i = 0; i <= steps; i++) {
                double t = horizonTicks * i / steps;
                double px = player.getX() + motion.x * t;
                double py = player.getY() + motion.y * t;
                double pz = player.getZ() + motion.z * t;
                int bx = (int) Math.floor(px);
                int bz = (int) Math.floor(pz);
                int cx = bx >> 4;
                int cz = bz >> 4;
                if (cx != lastCx || cz != lastCz) {
                    lastCx = cx;
                    lastCz = cz;
                    lastLoaded = clientChunkUsable(mc, cx, cz);
                }

                if (lastLoaded) {
                    for (double dy : new double[] {0.15, 0.95, 1.7}) {
                        BlockPos centre = new BlockPos(bx, (int) Math.floor(py + dy), bz);
                        if (!mc.level
                                .getBlockState(centre)
                                .getCollisionShape(mc.level, centre)
                                .isEmpty()) {
                            return centre;
                        }
                    }

                    for (double dy : new double[] {0.15, 1.7}) {
                        for (double ox : new double[] {-0.3, 0.3}) {
                            int qx = (int) Math.floor(px + ox);
                            int qz = (int) Math.floor(pz - ox);
                            BlockPos corner = new BlockPos(qx, (int) Math.floor(py + dy), qz);
                            if (!mc.level
                                    .getBlockState(corner)
                                    .getCollisionShape(mc.level, corner)
                                    .isEmpty()) {
                                return corner;
                            }
                        }
                    }
                }
            }

            return null;
        } else {
            return null;
        }
    }

    private static boolean chunkReadyWithMargin(
            Minecraft mc, ServerBridge bridge, LocalPlayer player, Vec3 motion, double horizontalSpeed) {
        BlockPos feet = player.blockPosition();
        if (mc.level != null && mc.level.hasChunkAt(feet)) {
            if (!bridge.hasChunk(player, feet)) {
                return false;
            }

            double hspeed = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
            if (hspeed < 0.05) {
                return true;
            }

            double dirX = motion.x / hspeed;
            double dirZ = motion.z / hspeed;

            for (double seconds : new double[] {0.5, 1.0}) {
                double dist = Math.max(8.0, hspeed * 20.0 * seconds);
                int aheadX = (int) Math.floor(player.getX() + dirX * dist);
                int aheadZ = (int) Math.floor(player.getZ() + dirZ * dist);
                if (!bridge.hasChunk(player, new BlockPos(aheadX, feet.getY(), aheadZ))) {
                    return false;
                }
            }

            return true;
        } else {
            return false;
        }
    }

    private static boolean canDropCollisionNow(LocalPlayer player, Minecraft mc) {
        if (isLandingIntent()) {
            return false;
        }

        double above = 0.0 / 0.0;
        if (mc.level != null && mc.level.hasChunkAt(player.blockPosition())) {
            BlockPos feet = player.blockPosition();
            double surface = surfaceEstimate(player, mc, null, feet);
            if (!Double.isNaN(surface)) {
                above = player.getY() - surface;
            }
        }

        if (!Double.isNaN(above) && above < 20.0) {
            return false;
        }

        double vy = player.getDeltaMovement().y;
        return !(vy < -0.15) || !Double.isNaN(above) && !(above < 80.0);
    }

    private static boolean terrainMissing(LocalPlayer player, ServerBridge bridge) {
        BlockPos feet = player.blockPosition();
        if (!bridge.hasChunk(player, feet)) {
            return true;
        }

        Vec3 motion = player.getDeltaMovement();
        double horizontal = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        if (horizontal < 0.05) {
            return false;
        }

        int aheadX = feet.getX() + (int) Math.round(motion.x / horizontal * 16.0);
        int aheadZ = feet.getZ() + (int) Math.round(motion.z / horizontal * 16.0);
        return !bridge.hasChunk(player, new BlockPos(aheadX, feet.getY(), aheadZ));
    }

    private static boolean serverUnhealthy(ServerBridge bridge) {
        float ratio = bridge.tickRatio();
        return ratio >= 0.0F && ratio < 0.9F;
    }

    private static double clientColumnSurface(Minecraft mc, BlockPos feet) {
        if (mc != null && mc.level != null && mc.level.hasChunkAt(feet)) {
            if (mc.level.dimension() == Level.NETHER) {
                return 0.0 / 0.0;
            } else {
                int surface = mc.level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, feet.getX(), feet.getZ());
                if (surface > mc.level.getMinY() && surface <= mc.level.getMaxY()) {
                    return mc.level
                                    .getBlockState(new BlockPos(feet.getX(), surface - 1, feet.getZ()))
                                    .isAir()
                            ? 0.0 / 0.0
                            : surface;
                } else {
                    return 0.0 / 0.0;
                }
            }
        } else {
            return 0.0 / 0.0;
        }
    }

    private static double surfaceEstimate(LocalPlayer player, Minecraft mc, ServerBridge bridge, BlockPos feet) {
        if (isNether(mc)) {
            return netherSurfaceEstimate(player, mc, feet);
        }

        if (bridge != null) {
            int sampled = bridge.sampledSurface(feet.getX(), feet.getZ());
            if (sampled != -2147483648) {
                return sampled;
            }
        }

        if (mc.level != null && mc.level.hasChunkAt(feet)) {
            int surface = mc.level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, feet.getX(), feet.getZ());
            if (surface > mc.level.getMinY()) {
                return surface;
            }
        }

        return 0.0 / 0.0;
    }

    public static double radarAltitude(LocalPlayer player) {
        if (player != null && player.level() != null) {
            Minecraft mc = Minecraft.getInstance();
            BlockPos feet = player.blockPosition();
            double ground = 0.0 / 0.0;
            if (isNether(mc)) {
                ground = netherSurfaceEstimate(player, mc, feet);
            }

            if (Double.isNaN(ground) && player.level().hasChunkAt(feet)) {
                int h = player.level().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, feet.getX(), feet.getZ());
                if (h > player.level().getMinY()
                        && h <= player.level().getMaxY()
                        && !player.level()
                                .getBlockState(new BlockPos(feet.getX(), h - 1, feet.getZ()))
                                .isAir()) {
                    ground = h;
                }
            }

            if (Double.isNaN(ground)) {
                ServerBridge bridge = ServerBridge.current(mc);
                if (bridge != null) {
                    int sampled = bridge.sampledSurface(feet.getX(), feet.getZ());
                    if (sampled != -2147483648) {
                        ground = sampled;
                    }
                }
            }

            if (Double.isNaN(ground)) {
                if (player.onGround() && !player.isFallFlying()) {
                    return 0.0;
                }

                ground = player.level().getSeaLevel();
            }

            return Math.max(0.0, player.getY() - ground);
        } else {
            return 0.0 / 0.0;
        }
    }

    private static boolean isNether(Minecraft mc) {
        return mc.level != null && mc.level.dimension() == Level.NETHER;
    }

    private static boolean isEnd(Minecraft mc) {
        return mc.level != null && mc.level.dimension() == Level.END;
    }

    private static boolean netherBlocked(Minecraft mc, BlockPos column, int y) {
        BlockPos pos = new BlockPos(column.getX(), y, column.getZ());
        return !mc.level.getBlockState(pos).getCollisionShape(mc.level, pos).isEmpty();
    }

    private static boolean netherFluid(Minecraft mc, BlockPos column, int y) {
        BlockPos pos = new BlockPos(column.getX(), y, column.getZ());
        return !mc.level.getBlockState(pos).getFluidState().isEmpty();
    }

    private static double netherSurfaceEstimate(LocalPlayer player, Minecraft mc, BlockPos feet) {
        if (mc.level != null && mc.level.hasChunkAt(feet)) {
            int minY = mc.level.getMinY();
            int maxY = mc.level.getMaxY();
            int startY = Math.max(minY, Math.min(maxY, Mth.floor(player.getY())));
            if (netherBlocked(mc, feet, startY)) {
                int y = startY;

                while (y < maxY && netherBlocked(mc, feet, y + 1)) {
                    y++;
                }

                return y + 1.0;
            } else {
                for (int y = startY; y >= minY; y--) {
                    if (netherBlocked(mc, feet, y) || netherFluid(mc, feet, y)) {
                        return y + 1.0;
                    }
                }

                for (int y = minY + 1; y < maxY; y++) {
                    if (netherBlocked(mc, feet, y - 1)
                            && !netherBlocked(mc, feet, y)
                            && !netherBlocked(mc, feet, y + 1)
                            && !netherFluid(mc, feet, y)) {
                        return y;
                    }
                }

                return 0.0 / 0.0;
            }
        } else {
            return 0.0 / 0.0;
        }
    }

    private static boolean safeTeleportSpot(Minecraft mc, double x, double y, double z) {
        if (mc.level == null) {
            return false;
        }

        int bx = Mth.floor(x);
        int bz = Mth.floor(z);
        int by = Mth.floor(y);
        BlockPos feet = new BlockPos(bx, by, bz);
        if (mc.level.getFluidState(feet).isEmpty()
                && mc.level.getFluidState(feet.above()).isEmpty()
                && mc.level.getFluidState(feet.below()).isEmpty()) {
            for (int dy = 1; dy <= 4; dy++) {
                BlockPos below = feet.below(dy);
                if (!mc.level
                        .getBlockState(below)
                        .getCollisionShape(mc.level, below)
                        .isEmpty()) {
                    return true;
                }
            }

            return false;
        } else {
            return false;
        }
    }

    private static int netherLowestStand(Minecraft mc, BlockPos column) {
        if (mc.level != null && mc.level.hasChunkAt(column)) {
            int minY = mc.level.getMinY();
            int maxY = mc.level.getMaxY();

            for (int y = minY + 1; y < maxY; y++) {
                new BlockPos(column.getX(), y, column.getZ());
                boolean solidFloor = netherBlocked(mc, column, y - 1);
                boolean airHere = !netherBlocked(mc, column, y) && !netherBlocked(mc, column, y + 1);
                boolean dry = !netherFluid(mc, column, y)
                        && !netherFluid(mc, column, y + 1)
                        && !netherFluid(mc, column, y - 1);
                if (solidFloor && airHere && dry) {
                    return y;
                }
            }

            return minY - 1;
        } else {
            return mc.level == null ? -2147483648 : mc.level.getMinY() - 1;
        }
    }

    private static double netherRoofFloor(Minecraft mc) {
        if (mc.level != null && mc.player != null) {
            BlockPos feet = mc.player.blockPosition();
            int minY = mc.level.getMinY();
            int maxY = mc.level.getMaxY();

            for (int y = maxY; y >= minY; y--) {
                BlockPos pos = new BlockPos(feet.getX(), y, feet.getZ());
                if (!mc.level
                        .getBlockState(pos)
                        .getCollisionShape(mc.level, pos)
                        .isEmpty()) {
                    return y + 1.0;
                }
            }

            return 128.0;
        } else {
            return 128.0;
        }
    }

    private static boolean aboveNetherRoof(LocalPlayer player, Minecraft mc) {
        return isNether(mc) && player.getY() >= netherRoofFloor(mc) - 2.0;
    }

    private static double landingGround(LocalPlayer player, Minecraft mc, ServerBridge bridge) {
        if (!isNether(mc) && bridge != null) {
            int landing = bridge.landingSurface();
            if (landing != -2147483648 && mc.level != null && landing > mc.level.getMinY()) {
                return landing;
            }
        }

        double estimate = surfaceEstimate(player, mc, bridge, player.blockPosition());
        if (!Double.isNaN(estimate)) {
            return estimate;
        } else {
            return aboveNetherRoof(player, mc) ? Math.max(player.getY() - 1.0, netherRoofFloor(mc)) : 0.0 / 0.0;
        }
    }

    public static Vec3 landingFlare(LocalPlayer player, Vec3 next) {
        if (player != null && !(next.y >= -1.0) && ElytraPhysics.wearingUnit(player)) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) {
                return next;
            }

            double surface = surfaceEstimate(player, mc, ServerBridge.current(mc), player.blockPosition());
            if (Double.isNaN(surface)) {
                return next;
            }

            double above = player.getY() - surface;
            if (above <= 0.0) {
                return next;
            }

            BlockPos surfaceBlock =
                    new BlockPos(Mth.floor(player.getX()), (int) Math.floor(surface) - 1, Mth.floor(player.getZ()));
            if (!player.level().getFluidState(surfaceBlock).isEmpty()) {
                return next;
            }

            double descent = -next.y;
            double window = Math.max(6.0, descent * 10.0);
            if (above > window) {
                return next;
            }

            double allowed = Math.max(0.3, Math.min(descent, above / 5.0));
            return new Vec3(next.x, -allowed, next.z);
        } else {
            return next;
        }
    }

    private static boolean isStuckInSolid(LocalPlayer player, Minecraft mc) {
        if (player == null || mc.level == null) {
            return false;
        }

        if (player.isInWall()) {
            return true;
        }

        BlockPos feet = player.blockPosition();
        if (!mc.level.hasChunkAt(feet)) {
            return false;
        }

        BlockState state = player.level().getBlockState(feet);
        VoxelShape shape = state.getCollisionShape(player.level(), feet);
        if (shape.isEmpty()) {
            return false;
        }

        if (!state.isCollisionShapeFullBlock(player.level(), feet)) {
            return false;
        }

        double top = feet.getY() + shape.max(Axis.Y);
        return player.getY() < top - 0.001;
    }

    private static boolean isAtVoidFloor(LocalPlayer player, Minecraft mc) {
        return VoidLimits.atOrBelowBottom(player, mc);
    }

    private static boolean clientChunkUsable(Minecraft mc, int chunkX, int chunkZ) {
        if (mc.level == null) {
            return false;
        }

        LevelChunk chunk = mc.level.getChunkSource().getChunk(chunkX, chunkZ, ChunkStatus.FULL, false);
        return chunk != null && chunk.getHighestFilledSectionIndex() >= 0;
    }

    private static boolean terrainUnderFootReady(Minecraft mc, BlockPos feet) {
        if (mc.level == null) {
            return false;
        }

        int cx = feet.getX() >> 4;
        int cz = feet.getZ() >> 4;
        if (!clientChunkUsable(mc, cx, cz)) {
            return false;
        }

        int minY = mc.level.getMinY();

        for (int y = Math.min(feet.getY(), mc.level.getMaxY() - 1); y > minY; y--) {
            BlockPos pos = new BlockPos(feet.getX(), y, feet.getZ());
            BlockState state = mc.level.getBlockState(pos);
            if (!state.isAir() && !state.getCollisionShape(mc.level, pos).isEmpty()) {
                return true;
            }
        }

        return false;
    }

    private static void updateLodRay(LocalPlayer player, Minecraft mc) {
        if (!lodRayPending) {
            Vec3 motion = player.getDeltaMovement();
            double speed = motion.length();
            if (!(speed < 0.05)) {
                double eyeX = player.getX();
                double eyeY = player.getY() + 1.0;
                double eyeZ = player.getZ();
                double dirX = motion.x / speed;
                double dirY = motion.y / speed;
                double dirZ = motion.z / speed;
                int maxDistance = (int) Math.max(64.0, Math.min(512.0, 48.0 + speed * 3.0));
                lodCastX = eyeX;
                lodCastY = eyeY;
                lodCastZ = eyeZ;
                lodRayPending = true;
                LOD_HEIGHT_POOL.execute(() -> {
                    try {
                        long rayStart = System.nanoTime();
                        Vec3 hit = LodTerrain.raycast(
                                Minecraft.getInstance(),
                                new Vec3(eyeX, eyeY, eyeZ),
                                new Vec3(dirX, dirY, dirZ),
                                maxDistance);
                        if (LOD_RAY_COUNT.incrementAndGet() % 10 == 0) {
                            LOG.debug("lod ray speed={} maxD={} hit={} took={}ms", new Object[] {
                                String.format("%.1f", speed),
                                maxDistance,
                                hit == null ? "null" : String.format("%.1f,%.1f,%.1f", hit.x, hit.y, hit.z),
                                (System.nanoTime() - rayStart) / 1000000L
                            });
                        }

                        if (hit != null) {
                            lodHitX = hit.x;
                            lodHitY = hit.y;
                            lodHitZ = hit.z;
                            lodHitDist = Math.sqrt((hit.x - eyeX) * (hit.x - eyeX)
                                    + (hit.y - eyeY) * (hit.y - eyeY)
                                    + (hit.z - eyeZ) * (hit.z - eyeZ));
                            lodHitAtMs = System.currentTimeMillis();
                        }
                    } catch (RuntimeException | LinkageError error) {
                        LOG.debug("lod ray probe failed: {}", error.toString());
                    } finally {
                        lodRayPending = false;
                    }
                });
            }
        }
    }

    private static boolean lodRayContact(LocalPlayer player) {
        if (!Double.isNaN(lodHitX) && System.currentTimeMillis() - lodHitAtMs <= 800L) {
            double speed = player.getDeltaMovement().length();
            double travelled = Math.sqrt((player.getX() - lodCastX) * (player.getX() - lodCastX)
                    + (player.getY() + 1.0 - lodCastY) * (player.getY() + 1.0 - lodCastY)
                    + (player.getZ() - lodCastZ) * (player.getZ() - lodCastZ));
            double remaining = lodHitDist - travelled;
            double margin = Math.max(8.0, speed * 1.2 + 8.0);
            if (remaining <= margin && remaining > -speed * 2.0) {
                return true;
            }

            double dx = player.getX() - lodHitX;
            double dy = player.getY() - lodHitY;
            double dz = player.getZ() - lodHitZ;
            double reach = Math.max(10.0, speed + 6.0);
            return dx * dx + dy * dy + dz * dz <= reach * reach;
        } else {
            return false;
        }
    }

    private static boolean holdHoverAnchor(
            LocalPlayer player, Minecraft mc, ServerBridge bridge, double horizontalSpeed) {
        if (inhibitPackets
                && !skipWanted
                && !surfaceTpPending
                && !rescuePending
                && !landingHoldActive
                && ElytraPhysics.isHoverActive()
                && bridge != null
                && bridge.local()
                && hoverCatchUpRequested
                && !player.onGround()) {
            if (hostHoverAnchorTicks == 0 && horizontalSpeed > 2.0) {
                LOG.debug(
                        "hover: coasting at {} blocks/tick, holding the anchor until it slows",
                        String.format("%.2f", horizontalSpeed));
            }

            if (!(horizontalSpeed <= 2.0) && hostHoverAnchorTicks < 80) {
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
        } else {
            hostHoverAnchorTicks = 0;
            return false;
        }
    }

    private static boolean lodCollisionEnabled() {
        return FxConfig.SPEC.isLoaded() && FxConfig.SKIP_SMART_LOD_PROBE.get() ? LodTerrain.isInstalled() : false;
    }

    private static void maybeLoadForTerrainContact(LocalPlayer player, Minecraft mc, ServerBridge bridge) {
        if (player != null && mc != null && mc.level != null && bridge != null) {
            if (!surfaceTpPending && player.isFallFlying()) {
                if (skipWanted) {
                    if (lodCollisionEnabled()) {
                        if (player.tickCount % 100 == 0) {
                            LOG.debug(
                                    "lod stats pending={} urgent={} budget={} queries={} rays={} pathReq={} pathHit={}",
                                    new Object[] {
                                        LOD_HEIGHT_PENDING.size(),
                                        LOD_URGENT_INFLIGHT.get(),
                                        lodHeightBudget,
                                        LOD_QUERY_COUNT.get(),
                                        LOD_RAY_COUNT.get(),
                                        PATH_SAMPLES_REQUESTED.get(),
                                        PATH_SAMPLES_RESOLVED.get()
                                    });
                        }

                        Vec3 flightMotion = player.getDeltaMovement();
                        boolean lodProbeMuted = skipLodProbeMuted();
                        if (lodProbeMuted) {
                            retrySkipProbe();
                        }

                        if (flightMotion.length() > 1.0 && !lodProbeMuted) {
                            int samples = 12;
                            int hullX = Mth.floor(player.getX());
                            int hullZ = Mth.floor(player.getZ());
                            int nextHullX = Mth.floor(player.getX() + flightMotion.x);
                            int nextHullZ = Mth.floor(player.getZ() + flightMotion.z);
                            lodHeightUrgent(hullX, hullZ);
                            lodHeightUrgent(nextHullX, nextHullZ);
                            boolean sweep = bridge.canPathHeights() && !isJjtOverworldClient(mc);
                            int[] pathX = sweep ? new int[6] : null;
                            int[] pathZ = sweep ? new int[6] : null;
                            int pathCount = 0;

                            for (int i = 1; i <= samples; i++) {
                                double t = 1.0 + 2.0 * i / samples;
                                int pfX = Mth.floor(player.getX() + flightMotion.x * t);
                                int pfZ = Mth.floor(player.getZ() + flightMotion.z * t);
                                lodHeightUrgent(pfX, pfZ);
                                if (pathX != null && pathCount < 6 && PathHeights.get(pfX, pfZ) == -2147483648) {
                                    pathX[pathCount] = pfX;
                                    pathZ[pathCount] = pfZ;
                                    pathCount++;
                                }
                            }

                            if (pathX != null && pathCount > 0) {
                                int[] reqX = Arrays.copyOf(pathX, pathCount);
                                int[] reqZ = Arrays.copyOf(pathZ, pathCount);
                                bridge.requestPathHeights(player, reqX, reqZ);
                                PATH_SAMPLES_REQUESTED.addAndGet(pathCount);
                            }
                        }

                        if (!lodProbeMuted) {
                            updateLodRay(player, mc);
                        }

                        BlockPos hullColumn = player.blockPosition();
                        double hullSurface = coarseTerrainHeight(player, mc, bridge, hullColumn);
                        if (!Double.isNaN(hullSurface) && player.getY() + 1.0 < hullSurface) {
                            beginSurfaceTp(player, mc, bridge, hullColumn.getX() + 0.5, hullColumn.getZ() + 0.5);
                        } else if (lodRayContact(player)) {
                            int hitX = Mth.floor(lodHitX);
                            int hitZ = Mth.floor(lodHitZ);
                            lodHitX = 0.0 / 0.0;
                            beginSurfaceTp(player, mc, bridge, hitX + 0.5, hitZ + 0.5);
                        } else {
                            Vec3 motion = player.getDeltaMovement();
                            if (player.tickCount % 20 == 0) {
                                int probeX = Mth.floor(player.getX());
                                int probeZ = Mth.floor(player.getZ());
                                int probe2X = Mth.floor(player.getX() + motion.x * 2.0);
                                int probe2Z = Mth.floor(player.getZ() + motion.z * 2.0);
                                int probe4X = Mth.floor(player.getX() + motion.x * 4.0);
                                int probe4Z = Mth.floor(player.getZ() + motion.z * 4.0);
                                if (!lodProbeMuted) {
                                    LOG.debug(
                                            "lod probe y={} feet={}({}) ahead2={}({}) ahead4={}({}) lod={} chunkFeet={} chunkAhead2={}",
                                            new Object[] {
                                                String.format("%.1f", player.getY()),
                                                String.format("%.1f", lodHeightCached(probeX, probeZ)),
                                                lodEvidenceName(lodEvidenceState(probeX, probeZ)),
                                                String.format("%.1f", lodHeightCached(probe2X, probe2Z)),
                                                lodEvidenceName(lodEvidenceState(probe2X, probe2Z)),
                                                String.format("%.1f", lodHeightCached(probe4X, probe4Z)),
                                                lodEvidenceName(lodEvidenceState(probe4X, probe4Z)),
                                                LodTerrain.isAvailable(),
                                                clientChunkUsable(mc, probeX >> 4, probeZ >> 4),
                                                clientChunkUsable(mc, probe2X >> 4, probe2Z >> 4)
                                            });
                                }
                            }

                            int samplesNow = 12;
                            int slamX = Mth.floor(player.getX() + motion.x);
                            int slamZ = Mth.floor(player.getZ() + motion.z);
                            double slamSurface = 0.0 / 0.0;
                            boolean slamChunkUsable = clientChunkUsable(mc, slamX >> 4, slamZ >> 4);
                            if (slamChunkUsable) {
                                slamSurface = clientColumnSurface(mc, new BlockPos(slamX, 0, slamZ));
                            }

                            int slamServerHeight = PathHeights.get(slamX, slamZ);
                            if (Double.isNaN(slamSurface) && slamServerHeight != -2147483648) {
                                slamSurface = slamServerHeight;
                            }

                            if (Double.isNaN(slamSurface) && !slamChunkUsable) {
                                slamSurface = lodHeightCached(slamX, slamZ);
                            }

                            if (isNether(mc) && !Double.isNaN(slamSurface) && slamSurface >= mc.level.getMaxY() - 2.0) {
                                slamSurface = 0.0 / 0.0;
                            }

                            if (!Double.isNaN(slamSurface) && player.getY() + motion.y * 2.0 <= slamSurface + 12.0) {
                                beginSurfaceTp(player, mc, bridge, slamX + 0.5, slamZ + 0.5);
                            } else {
                                double contactMargin = 12.0;
                                int scanKnown = 0;
                                int scanQuerying = 0;
                                int scanNoData = 0;
                                int scanUnknown = 0;
                                double scanMinGap = 1.7976931348623157E308;

                                for (int i = 1; i <= samplesNow; i++) {
                                    double t = 2.0 * i / samplesNow;
                                    double px = player.getX() + motion.x * t;
                                    double py = player.getY() + motion.y * t;
                                    double pz = player.getZ() + motion.z * t;
                                    int bx = Mth.floor(px);
                                    int bz = Mth.floor(pz);
                                    int serverHeight = PathHeights.get(bx, bz);
                                    double surface;
                                    if (clientChunkUsable(mc, bx >> 4, bz >> 4)) {
                                        surface = clientColumnSurface(mc, new BlockPos(bx, 0, bz));
                                        if (Double.isNaN(surface)) {
                                            continue;
                                        }
                                    } else if (serverHeight != -2147483648) {
                                        surface = serverHeight;
                                        PATH_SAMPLES_RESOLVED.incrementAndGet();
                                    } else {
                                        surface = lodHeightCached(bx, bz);
                                        if (Double.isNaN(surface)) {
                                            int ev = lodEvidenceState(bx, bz);
                                            if (ev == 1) {
                                                scanQuerying++;
                                            } else if (ev == 3) {
                                                scanNoData++;
                                            } else {
                                                scanUnknown++;
                                            }
                                        }
                                    }

                                    if (isNether(mc) && !Double.isNaN(surface) && surface >= mc.level.getMaxY() - 2.0) {
                                        surface = 0.0 / 0.0;
                                    }

                                    if (!Double.isNaN(surface)) {
                                        scanKnown++;
                                        double gap = py - surface;
                                        if (gap < scanMinGap) {
                                            scanMinGap = gap;
                                        }
                                    }

                                    if (!Double.isNaN(surface) && !(py > surface + contactMargin)) {
                                        beginSurfaceTp(player, mc, bridge, bx + 0.5, bz + 0.5);
                                        return;
                                    }
                                }

                                if (player.tickCount % 10 == 0) {
                                    LOG.debug(
                                            "seg scan known={}/{} querying={} noData={} unknown={} minGap={} y={} vy={} spd={}",
                                            new Object[] {
                                                scanKnown,
                                                samplesNow,
                                                scanQuerying,
                                                scanNoData,
                                                scanUnknown,
                                                scanMinGap == 1.7976931348623157E308
                                                        ? "none"
                                                        : String.format("%.1f", scanMinGap),
                                                String.format("%.1f", player.getY()),
                                                String.format("%.2f", motion.y),
                                                String.format("%.1f", motion.length())
                                            });
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static double lodHeightCached(int x, int z) {
        long key = (long) x << 32 ^ z & 4294967295L;
        double[] cached = LOD_HEIGHT_CACHE.get(key);
        if (cached == null) {
            return 0.0 / 0.0;
        }

        long ttl = Double.isNaN(cached[0]) ? 2000L : 2000L;
        return System.currentTimeMillis() - (long) cached[1] >= ttl ? 0.0 / 0.0 : cached[0];
    }

    private static void ensureLodLevel() {
        Minecraft mcNow = Minecraft.getInstance();
        if (mcNow != null && mcNow.level != lodHeightLevel) {
            lodHeightLevel = mcNow.level;
            LOD_HEIGHT_CACHE.clear();
            LOD_HEIGHT_PENDING.clear();
            PathHeights.clear();
        }
    }

    private static void lodHeightQuery(int x, int z) {
        long key = (long) x << 32 ^ z & 4294967295L;
        double height = 0.0 / 0.0;
        long queryStartNs = System.nanoTime();

        try {
            height = LodTerrain.surfaceHeightAt(x, z);
        } catch (RuntimeException | LinkageError error) {
            LOG.debug("lod surface height lookup failed at {} {}", x, z, error);
        }

        long queryMs = (System.nanoTime() - queryStartNs) / 1000000L;
        long doneMs = System.currentTimeMillis();
        LOD_HEIGHT_CACHE.put(key, new double[] {height, doneMs});
        lastDhQueryDoneMs = doneMs;
        if (!Double.isNaN(height)) {
            lastDhAnswerMs = doneMs;
            skipProbePaused = false;
        }

        if (LOD_QUERY_COUNT.incrementAndGet() % 40 == 0) {
            LOG.debug("lod column {} {} height={} took={}ms pending={} points={}", new Object[] {
                x, z, String.format("%.1f", height), queryMs, LOD_HEIGHT_PENDING.size(), DhCompat.describeColumn(x, z)
            });
        }

        LOD_HEIGHT_PENDING.remove(key);
        if (LOD_HEIGHT_CACHE.size() > 4096) {
            LOD_HEIGHT_CACHE.clear();
        }
    }

    private static double lodHeightAsync(int x, int z) {
        ensureLodLevel();
        long key = (long) x << 32 ^ z & 4294967295L;
        long now = System.currentTimeMillis();
        double[] cached = LOD_HEIGHT_CACHE.get(key);
        if (cached != null) {
            long ttl = Double.isNaN(cached[0]) ? 2000L : 2000L;
            if (now - (long) cached[1] < ttl) {
                return cached[0];
            }
        }

        if (lodHeightBudget > 0 && LOD_HEIGHT_PENDING.size() < 48 && LOD_HEIGHT_PENDING.add(key)) {
            lodHeightBudget--;

            try {
                LOD_HEIGHT_POOL.execute(() -> lodHeightQuery(x, z));
            } catch (RuntimeException error) {
                LOG.trace("lod height query rejected: {}", error.toString());
                LOD_HEIGHT_PENDING.remove(key);
            }
        }

        return cached == null ? 0.0 / 0.0 : cached[0];
    }

    private static void lodHeightUrgent(int x, int z) {
        ensureLodLevel();
        long key = (long) x << 32 ^ z & 4294967295L;
        long now = System.currentTimeMillis();
        double[] cached = LOD_HEIGHT_CACHE.get(key);
        if (cached != null) {
            long ttl = Double.isNaN(cached[0]) ? 2000L : 2000L;
            if (now - (long) cached[1] < ttl) {
                return;
            }
        }

        if (!LOD_HEIGHT_PENDING.contains(key)) {
            if (LOD_URGENT_INFLIGHT.get() < 28) {
                if (LOD_HEIGHT_PENDING.add(key)) {
                    LOD_URGENT_INFLIGHT.incrementAndGet();

                    try {
                        LOD_URGENT_POOL.execute(() -> {
                            try {
                                lodHeightQuery(x, z);
                            } finally {
                                LOD_URGENT_INFLIGHT.decrementAndGet();
                            }
                        });
                    } catch (RuntimeException error) {
                        LOG.trace("lod urgent height query rejected: {}", error.toString());
                        LOD_HEIGHT_PENDING.remove(key);
                        LOD_URGENT_INFLIGHT.decrementAndGet();
                    }
                }
            }
        }
    }

    private static int lodEvidenceState(int x, int z) {
        long key = (long) x << 32 ^ z & 4294967295L;
        double[] e = LOD_HEIGHT_CACHE.get(key);
        long now = System.currentTimeMillis();
        if (e != null) {
            long ttl = Double.isNaN(e[0]) ? 2000L : 2000L;
            if (now - (long) e[1] < ttl) {
                return Double.isNaN(e[0]) ? 3 : 2;
            }
        }

        return LOD_HEIGHT_PENDING.contains(key) ? 1 : 0;
    }

    private static String lodEvidenceName(int state) {
        return switch (state) {
            case 1 -> "q";
            case 2 -> "ok";
            case 3 -> "nd";
            default -> "?";
        };
    }

    private static boolean isJjtOverworldClient(Minecraft mc) {
        try {
            return !FabricLoader.getInstance().isModLoaded("jjthunder_to_the_max")
                    ? false
                    : mc != null && mc.level != null && mc.level.dimension() == Level.OVERWORLD;
        } catch (RuntimeException error) {
            LOG.trace("jjthunder check failed: {}", error.toString());
            return false;
        }
    }

    private static boolean smartLodProbeEnabled() {
        return !FxConfig.SPEC.isLoaded() ? false : FxConfig.SKIP_SMART_LOD_PROBE.get() && LodTerrain.isInstalled();
    }

    private static boolean skipLodProbeMuted() {
        if (!skipWanted) {
            skipProbePaused = false;
            return false;
        } else if (!FxConfig.SPEC.isLoaded()) {
            return false;
        } else if (!smartLodProbeEnabled()) {
            return true;
        } else if (skipProbePaused) {
            return true;
        } else {
            long now = System.currentTimeMillis();
            long lastSeen = Math.max(lastDhAnswerMs, lastDhQueryDoneMs);
            if (lastSeen != 0L && now - lastSeen > 2500L && LOD_HEIGHT_PENDING.isEmpty()) {
                skipProbePaused = true;
                lastProbeRetryMs = now;
                return true;
            } else {
                return false;
            }
        }
    }

    private static void retrySkipProbe() {
        if (skipWanted && smartLodProbeEnabled()) {
            if (skipProbePaused) {
                long now = System.currentTimeMillis();
                if (now - lastProbeRetryMs >= 2000L) {
                    lastProbeRetryMs = now;
                    Minecraft mc = Minecraft.getInstance();
                    if (mc != null && mc.player != null) {
                        lodHeightUrgent(Mth.floor(mc.player.getX()), Mth.floor(mc.player.getZ()));
                    }
                }
            }
        }
    }

    private static void noteDhAnswer() {
        lastDhAnswerMs = System.currentTimeMillis();
        if (skipProbePaused) {
            skipProbePaused = false;
        }
    }

    private static double coarseTerrainHeight(LocalPlayer player, Minecraft mc, ServerBridge bridge, BlockPos feet) {
        double result = 0.0 / 0.0;
        if (clientChunkUsable(mc, feet.getX() >> 4, feet.getZ() >> 4)) {
            double client = surfaceEstimate(player, mc, bridge, feet);
            if (!Double.isNaN(client)) {
                result = client;
            }
        }

        if (Double.isNaN(result) && !skipLodProbeMuted()) {
            double lod = lodHeightAsync(feet.getX(), feet.getZ());
            if (!Double.isNaN(lod)) {
                result = lod;
            }
        }

        if (Double.isNaN(result) && bridge != null) {
            int sampled = bridge.sampledSurface(feet.getX(), feet.getZ());
            if (sampled != -2147483648) {
                result = sampled;
            }
        }

        return isNether(mc) && !Double.isNaN(result) && result >= mc.level.getMaxY() - 2.0 ? 0.0 / 0.0 : result;
    }

    private static boolean nearTerrainContact(LocalPlayer player, Minecraft mc, ServerBridge bridge, BlockPos feet) {
        if (player != null && mc != null && mc.level != null) {
            double surface = coarseTerrainHeight(player, mc, bridge, feet);
            return !Double.isNaN(surface) && player.getY() <= surface + 8.0;
        } else {
            return false;
        }
    }

    private static void preloadLandingChunks(LocalPlayer player, Minecraft mc, ServerBridge bridge, BlockPos feet) {
        int chunkX = feet.getX() >> 4;
        int chunkZ = feet.getZ() >> 4;
        if (chunkX != preloadChunkX || chunkZ != preloadChunkZ) {
            preloadChunkX = chunkX;
            preloadChunkZ = chunkZ;
            preloadAttempts = 0;
            preloadDone = false;
            preloadHoldTicks = 0;
        }

        if (!preloadDone) {
            if (clientChunkUsable(mc, chunkX, chunkZ)) {
                preloadDone = true;
            } else {
                double ground = coarseTerrainHeight(player, mc, bridge, feet);
                if (isNether(mc)) {
                    double column = netherSurfaceEstimate(player, mc, feet);
                    if (!Double.isNaN(column)) {
                        ground = column;
                    }
                }

                if (!Double.isNaN(ground) && player.getY() < ground + 12.0) {
                    player.setPos(player.getX(), ground + 12.0, player.getZ());
                    player.setDeltaMovement(0.0, 0.0, 0.0);
                    player.fallDistance = 0.0F;
                    preloadHoldTicks++;

                    if (preloadHoldTicks > 100) {
                        bridge.syncPlayer(player);
                        inhibitPackets = false;
                        preloadDone = true;
                        return;
                    }
                }

                if (preloadCooldown > 0) {
                    preloadCooldown--;
                } else {
                    preloadCooldown = 4;
                    if (!bridge.serverChunkReady(player, chunkX, chunkZ)) {
                        bridge.pregenerateChunk(player, chunkX, chunkZ);
                    } else {
                        preloadAttempts++;
                        bridge.pushChunk(player, chunkX, chunkZ);
                    }
                }
            }
        }
    }

    private static void resetPreload() {
        preloadChunkX = -2147483648;
        preloadChunkZ = -2147483648;
        preloadAttempts = 0;
        preloadCooldown = 0;
        preloadHoldTicks = 0;
        preloadDone = false;
    }

    private static boolean ritualEnabled() {
        return FxConfig.SPEC.isLoaded() && FxConfig.ENABLE_LANDING_RITUAL.get();
    }

    public static boolean probeInhibit() {
        return inhibitPackets;
    }

    public static boolean probeHoverLoadPending() {
        return hoverLoadPending;
    }

    public static boolean probeSurfaceTpPending() {
        return surfaceTpPending;
    }

    public static boolean probeFallbackLoad() {
        return fallbackLoad;
    }

    public static int probeTerrainGrace() {
        return terrainLoadGrace;
    }

    public static int probePostLandingPush() {
        return postLandingPushTicks;
    }

    public static boolean isLandingCountdownActive() {
        return postLandingCountdown > 0 && (inhibitPackets || landingHoldActive);
    }

    public static int getLandingCountdownSeconds() {
        return (postLandingCountdown + 19) / 20;
    }

    public static int surfaceTpWaitSeconds() {
        if (!surfaceTpPending) {
            return 0;
        }

        Minecraft mc = Minecraft.getInstance();
        return mc != null && mc.player != null ? Math.max(0, (mc.player.tickCount - surfaceTpStartTick) / 20) : 0;
    }

    public static boolean isTerrainLoading() {
        if (surfaceTpPending) {
            return true;
        }

        boolean loading = terrainLoadGrace > 0
                || hoverLoadPending
                || fallbackLoad
                || landingHoldActive
                || isLandingCountdownActive();
        if (!loading) {
            return false;
        }

        Minecraft mc = Minecraft.getInstance();
        return mc != null && mc.player != null && !terrainUnderFootReady(mc, mc.player.blockPosition());
    }

    public static boolean isTerrainLoadedJustNow() {
        return terrainLoadedTicks > 0;
    }

    public static boolean isLandingHoldActive() {
        return landingHoldActive;
    }

    private static void alignChunkCenter(Minecraft mc, LocalPlayer player) {
        if (mc != null && mc.level != null && player != null) {
            mc.level
                    .getChunkSource()
                    .updateViewCenter(
                            player.blockPosition().getX() >> 4,
                            player.blockPosition().getZ() >> 4);
        }
    }

    public static boolean isPushProbeTarget(int chunkX, int chunkZ) {
        return chunkX == pushProbeX && chunkZ == pushProbeZ;
    }

    private static void resetPrediction() {
        predictChunkX = -2147483648;
        predictChunkZ = -2147483648;
        predictCooldown = 0;
    }

    private static void keepLandingHold(LocalPlayer player, double ground) {
        double targetY = ground + 2.0;
        Minecraft mc = Minecraft.getInstance();
        if (isNether(mc)) {
            double roofFloor = netherRoofFloor(mc);
            if (player.getY() >= roofFloor - 2.0) {
                targetY = Math.max(targetY, roofFloor + 1.0);
            }
        }

        player.setPos(player.getX(), targetY, player.getZ());
        player.setDeltaMovement(0.0, 0.0, 0.0);
        player.fallDistance = 0.0F;
    }

    private static void ritualFlightMonitor(
            LocalPlayer player, Minecraft mc, ServerBridge bridge, BlockPos feet, boolean skipping) {
        if (!skipping && !surfaceTpPending) {
            Vec3 motion = player.getDeltaMovement();
            double descent = Math.max(0.0, -motion.y);
            int chunkX = feet.getX() >> 4;
            int chunkZ = feet.getZ() >> 4;
            double estimated = surfaceEstimate(player, mc, bridge, feet);
            double ground = estimated;
            if (Double.isNaN(ground)) {
                double lod = lodHeightAsync(feet.getX(), feet.getZ());
                if (!Double.isNaN(lod)) {
                    ground = lod;
                }
            }

            double requestGround = ground;
            boolean nearTerrain = nearTerrainContact(player, mc, bridge, feet);
            if (!skipping && nearTerrain && !Double.isNaN(requestGround)) {
                double tti = descent > 0.05
                        ? Math.max(0.0, Math.min(120.0, (player.getY() - requestGround) / descent))
                        : 0.0;
                int predictX = Mth.floor(player.getX() + motion.x * tti);
                int predictZ = Mth.floor(player.getZ() + motion.z * tti);
                if ((player.tickCount & 7) == 0) {
                    bridge.requestSurface(player, predictX, predictZ);
                }

                if (player.getY() < requestGround + 40.0 && (player.tickCount & 3) == 0) {
                    bridge.requestSurface(player, feet.getX(), feet.getZ());
                }
            }

            if (prelandEnabled() && !skipping && nearTerrain && !Double.isNaN(requestGround)) {
                double tti = descent > 0.05 ? (player.getY() - requestGround) / descent : 0.0;
                if (tti <= 200.0
                        && !clientChunkUsable(mc, chunkX, chunkZ)
                        && bridge.serverChunkReady(player, chunkX, chunkZ)) {
                    if (pushCooldown > 0) {
                        pushCooldown--;
                    } else {
                        pushCooldown = 10;
                        bridge.pushChunk(player, chunkX, chunkZ);
                        pushProbeX = chunkX;
                        pushProbeZ = chunkZ;
                        pushProbePending = true;
                    }
                }

                if (clientChunkUsable(mc, chunkX, chunkZ) && patchIndex < LANDING_PATCH.length) {
                    if (patchCooldown > 0) {
                        patchCooldown--;
                    } else {
                        int[] offset = LANDING_PATCH[patchIndex];
                        int patchX = chunkX + offset[0];
                        int patchZ = chunkZ + offset[1];
                        if (clientChunkUsable(mc, patchX, patchZ)) {
                            patchIndex++;
                        } else if (bridge.serverChunkReady(player, patchX, patchZ)) {
                            bridge.pushChunk(player, patchX, patchZ);
                            patchIndex++;
                            patchCooldown = 6;
                        }
                    }
                }
            }

            if (nearTerrain
                    && !Double.isNaN(ground)
                    && !clientChunkUsable(mc, chunkX, chunkZ)
                    && player.getY() < ground + 6.0) {
                boolean first = !landingHoldActive;
                landingHoldActive = true;
                landingHoldTicks = 0;
                fallbackLoad = true;
                keepLandingHold(player, ground);
                bridge.requestSurface(player, feet.getX(), feet.getZ());
                if (first) {
                    landingSurfaceChunkX = feet.getX() >> 4;
                    landingSurfaceChunkZ = feet.getZ() >> 4;
                    alignChunkCenter(mc, player);
                    viewCenterAlignTicks = 40;
                    bridge.syncPlayer(player);
                }
            }
        }
    }

    private static boolean landedForLoad(LocalPlayer player) {
        return player.onGround() || player.verticalCollisionBelow
                ? true
                : !player.isFallFlying() && !ElytraPhysics.isHovering(player);
    }

    private static boolean catchUpEnabled() {
        return FxConfig.SPEC.isLoaded() && FxConfig.CATCH_UP_WHEN_SLOW.get();
    }

    private static boolean prelandEnabled() {
        return FxConfig.SPEC.isLoaded() && FxConfig.PRELOAD_BEFORE_LANDING.get();
    }

    private static void preloadOneLandingChunk(LocalPlayer player, Minecraft mc, ServerBridge bridge, BlockPos feet) {
        int chunkX = feet.getX() >> 4;
        int chunkZ = feet.getZ() >> 4;
        if (chunkX != preloadChunkX || chunkZ != preloadChunkZ) {
            preloadChunkX = chunkX;
            preloadChunkZ = chunkZ;
            preloadCooldown = 0;
            preloadAttempts = 0;
            preloadDone = false;
            preloadBudget--;
        }

        if (clientChunkUsable(mc, chunkX, chunkZ)) {
            if (!preloadDone) {
                preloadDone = true;
            }
        } else if (preloadCooldown > 0) {
            preloadCooldown--;
        } else {
            preloadCooldown = 8;
            if (!bridge.serverChunkReady(player, chunkX, chunkZ)) {
                bridge.pregenerateChunk(player, chunkX, chunkZ);
            } else {
                if (preloadAttempts < 3) {
                    preloadAttempts++;
                    bridge.pushChunk(player, chunkX, chunkZ);
                }
            }
        }
    }

    private static void startTargetedPreload(LocalPlayer player) {
        Minecraft mc = Minecraft.getInstance();
        ServerBridge bridge = ServerBridge.current(mc);
        if (!preloadActive && !scanActive) {
            double maxDist = 256.0;
            Vec3 look = player.getViewVector(1.0F);
            Vec3 eye = player.getEyePosition();
            preloadMarkX = eye.x + look.x * 48.0;
            preloadMarkY = eye.y + look.y * 48.0;
            preloadMarkZ = eye.z + look.z * 48.0;
            preloadMarkValid = true;
            markerIdleTicks = 0;
            markerLastDistance = 0.0 / 0.0;
            HitResult hit = player.pick(maxDist, 0.0F, false);
            if (hit.getType() == Type.BLOCK) {
                BlockHitResult blockHit = (BlockHitResult) hit;
                finishAim(
                        player,
                        bridge,
                        blockHit.getBlockPos().getX() + 0.5,
                        blockHit.getBlockPos().getY() + 1.0,
                        blockHit.getBlockPos().getZ() + 0.5,
                        "pick");
            } else {
                scanActive = true;
                scanEyeX = eye.x;
                scanEyeY = eye.y;
                scanEyeZ = eye.z;
                scanDirX = look.x;
                scanDirY = look.y;
                scanDirZ = look.z;
                scanDistance = 8.0;
                scanCooldown = 0;
                markerIdleTicks = 0;
                markerLastDistance = 0.0 / 0.0;
            }
        } else {
            cancelTargeting(player);
        }
    }

    private static void finishAim(
            LocalPlayer player, ServerBridge bridge, double px, double py, double pz, String source) {
        int radius = FxConfig.SPEC.isLoaded() ? FxConfig.PRELOAD_PATCH_RADIUS.get() : 2;
        cancelTargeting(player);
        preloadRadius = radius;
        keyPreloadChunkX = Mth.floor(px) >> 4;
        keyPreloadChunkZ = Mth.floor(pz) >> 4;
        preloadTotal = (radius * 2 + 1) * (radius * 2 + 1);
        keyPreloadDone = 0;
        preloadTicks = 0;
        preloadActive = true;
        preloadGiveUp = false;
        preloadMarkX = px;
        preloadMarkY = py;
        preloadMarkZ = pz;
        preloadMarkValid = true;
        int distX = Math.abs(keyPreloadChunkX - (player.blockPosition().getX() >> 4));
        int distZ = Math.abs(keyPreloadChunkZ - (player.blockPosition().getZ() >> 4));
        bridge.widenClientCache(player, Math.min(40, Math.max(16, Math.max(distX, distZ) + radius + 4)));
    }

    private static void cancelTargeting(LocalPlayer player) {
        preloadActive = false;
        scanActive = false;
        preloadMarkValid = false;
        keyPreloadDoneFlash = 0;
        releasePreloadTickets(player);
        releaseScanTickets(player);
    }

    private static void releaseScanTickets(LocalPlayer player) {
        if (!SCAN_TICKETED.isEmpty()) {
            ServerBridge bridge = ServerBridge.current(Minecraft.getInstance());

            for (long key : SCAN_TICKETED) {
                bridge.unforceChunk(player, (int) (key >> 32), (int) key);
            }

            SCAN_TICKETED.clear();
        }
    }

    private static void refineStep(LocalPlayer player, ServerBridge bridge) {
        if (scanCooldown > 0) {
            scanCooldown--;
        } else if (refineIter >= 5) {
            refineActive = false;
            scanActive = false;
            releaseScanTickets(player);
            double d = (refineLo + refineHi) * 0.5;
            double rayY = scanEyeY + scanDirY * d;
            double x = scanEyeX + scanDirX * d;
            double z = scanEyeZ + scanDirZ * d;
            int bx = Mth.floor(x);
            int bz = Mth.floor(z);
            int surface = bridge.surface(player, bx, bz);
            if (surface == -2147483648) {
                surface = (int) Math.round(rayY);
            }

            finishAim(player, bridge, x, surface + 1.0, z, "scan");
        } else {
            double mid = (refineLo + refineHi) * 0.5;
            double rayY = scanEyeY + scanDirY * mid;
            double x = scanEyeX + scanDirX * mid;
            double z = scanEyeZ + scanDirZ * mid;
            int bx = Mth.floor(x);
            int bz = Mth.floor(z);
            int cx = bx >> 4;
            int cz = bz >> 4;
            if (!bridge.serverChunkReady(player, cx, cz)) {
                bridge.forceLoadChunk(player, cx, cz);
                SCAN_TICKETED.add((long) cx << 32 ^ cz & 4294967295L);
                scanCooldown = 1;
            } else {
                int surface = bridge.surface(player, bx, bz);
                if (surface != -2147483648 && rayY <= surface + 1.0) {
                    refineHi = mid;
                } else {
                    refineLo = mid;
                }

                refineIter++;
                scanCooldown = 1;
            }
        }
    }

    private static void scanStep(LocalPlayer player, Minecraft mc, ServerBridge bridge) {
        if (refineActive) {
            refineStep(player, bridge);
        } else if (scanCooldown > 0) {
            scanCooldown--;
        } else if (scanDistance > 512.0) {
            cancelTargeting(player);
        } else {
            double rayY = scanEyeY + scanDirY * scanDistance;
            double x = scanEyeX + scanDirX * scanDistance;
            double z = scanEyeZ + scanDirZ * scanDistance;
            preloadMarkX = x;
            preloadMarkY = rayY;
            preloadMarkZ = z;
            preloadMarkValid = true;
            int bx = Mth.floor(x);
            int bz = Mth.floor(z);
            int cx = bx >> 4;
            int cz = bz >> 4;
            if (!bridge.serverChunkReady(player, cx, cz)) {
                bridge.forceLoadChunk(player, cx, cz);
                SCAN_TICKETED.add((long) cx << 32 ^ cz & 4294967295L);
                scanCooldown = 2;
            } else {
                int surface = bridge.surface(player, bx, bz);
                if (surface != -2147483648 && rayY <= surface + 1.0) {
                    refineActive = true;
                    refineLo = Math.max(0.0, scanDistance - 8.0);
                    refineHi = scanDistance;
                    refineIter = 0;
                }

                scanDistance += 8.0;
                scanCooldown = 1;
            }
        }
    }

    private static void tickMarkerLifetime(LocalPlayer player) {
        if (!preloadMarkValid) {
            markerIdleTicks = 0;
            markerLastDistance = 0.0 / 0.0;
        } else {
            double dx = player.getX() - preloadMarkX;
            double dz = player.getZ() - preloadMarkZ;
            double distance = Math.sqrt(dx * dx + dz * dz);
            if (Double.isNaN(markerLastDistance)) {
                markerLastDistance = distance;
                markerIdleTicks = 0;
            } else {
                markerCheckTicks++;
                if (markerCheckTicks >= 10) {
                    markerCheckTicks = 0;
                    if (distance < markerLastDistance - 1.0) {
                        markerIdleTicks = 0;
                    } else {
                        markerIdleTicks += 10;
                    }

                    markerLastDistance = distance;
                }

                if (distance <= 24.0) {
                    cancelTargeting(player);
                } else {
                    if (markerIdleTicks >= 300) {
                        cancelTargeting(player);
                    }
                }
            }
        }
    }

    private static void tickTargetedPreload(LocalPlayer player, Minecraft mc, ServerBridge bridge) {
        if (scanActive) {
            scanStep(player, mc, bridge);
        } else {
            tickMarkerLifetime(player);
            if (keyPreloadDoneFlash > 0) {
                keyPreloadDoneFlash--;
            }

            if (preloadActive || keyPreloadDoneFlash > 0) {
                if (!preloadMarkValid) {
                    double surface = surfaceEstimate(
                            player, mc, bridge, BlockPos.containing(preloadMarkX, preloadMarkY, preloadMarkZ));
                    if (!Double.isNaN(surface)) {
                        preloadMarkY = surface + 0.2;
                        preloadMarkValid = true;
                    }
                }

                if (preloadActive) {
                    preloadTicks++;
                    int done = 0;
                    int maxActions = (preloadTicks & 1) == 0 ? 2 : 1;
                    int actions = 0;

                    for (int dz = -preloadRadius; dz <= preloadRadius; dz++) {
                        for (int dx = -preloadRadius; dx <= preloadRadius; dx++) {
                            int cx = keyPreloadChunkX + dx;
                            int cz = keyPreloadChunkZ + dz;
                            if (clientChunkUsable(mc, cx, cz)) {
                                done++;
                            } else if (actions < maxActions) {
                                long key = (long) cx << 32 ^ cz & 4294967295L;
                                if (!PRELOAD_TICKETED.contains(key)) {
                                    bridge.forceLoadChunk(player, cx, cz);
                                    PRELOAD_TICKETED.add(key);
                                    actions++;
                                } else if (bridge.serverChunkReady(player, cx, cz)) {
                                    bridge.pushChunk(player, cx, cz);
                                    actions++;
                                }
                            }
                        }
                    }

                    keyPreloadDone = done;
                    if (keyPreloadDone >= preloadTotal) {
                        preloadActive = false;
                        keyPreloadDoneFlash = 80;
                        releasePreloadTickets(player);
                    } else if (preloadTicks > 600) {
                        preloadActive = false;
                        releasePreloadTickets(player);
                    }
                }
            }
        }
    }

    private static void releasePreloadTickets(LocalPlayer player) {
        if (!PRELOAD_TICKETED.isEmpty()) {
            ServerBridge bridge = ServerBridge.current(Minecraft.getInstance());

            for (long key : PRELOAD_TICKETED) {
                int cx = (int) (key >> 32);
                int cz = (int) key;
                bridge.unforceChunk(player, cx, cz);
            }

            PRELOAD_TICKETED.clear();
        }
    }

    public static boolean isPreloadActive() {
        return preloadActive;
    }

    public static int getPreloadDone() {
        return keyPreloadDone;
    }

    public static int getPreloadTotal() {
        return preloadTotal;
    }

    public static boolean isPreloadReadyFlash() {
        return keyPreloadDoneFlash > 0;
    }

    public static boolean isPreloadMarkerVisible() {
        return preloadMarkValid;
    }

    public static boolean isScanActive() {
        return scanActive;
    }

    public static int getMarkerTimeoutSeconds() {
        return preloadMarkValid && !scanActive ? Math.max(0, (300 - markerIdleTicks) / 20) : -1;
    }

    public static double getPreloadMarkX() {
        return preloadMarkX;
    }

    public static double getPreloadMarkY() {
        return preloadMarkY;
    }

    public static double getPreloadMarkZ() {
        return preloadMarkZ;
    }

    public static int getPreloadRadiusChunks() {
        return preloadRadius;
    }

    public static boolean isPreloadMode() {
        return preloadMode;
    }

    public static boolean isPreloadGiveUp() {
        return preloadGiveUp;
    }

    public static boolean isLandingIntent() {
        return intentDescentTicks >= 10 && intentPullUpTicks < 8;
    }

    public static int getModeNoticeTicks() {
        return modeNoticeTicks;
    }

    public static boolean isModeNoticeOn() {
        return modeNoticeOn;
    }

    public static void onClientTick() {
        long tickStart = System.nanoTime();
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) {
            if (pauseStartedNs == 0L) {
                pauseStartedNs = tickStart;
            }

            serverTickClockValid = false;
        } else if (pauseStartedNs != 0L) {
            pauseStartedNs = 0L;
            pauseEndedNs = tickStart;
        }

        ServerBridge bridge = ServerBridge.current(mc);
        bridge.sample(mc);
        if (mc.level != null) {
            if (mc.level != lastLevel) {
                lastLevel = mc.level;
                viewDistanceApplied = false;
                levelAgeTicks = 0;
                lastPlayerListViewDistance = -1;
                groundViewResyncTicks = 0;
            }

            if (levelAgeTicks < 100000) {
                levelAgeTicks++;
            }
        }

        tickGroundViewRamp(mc, bridge);
        recoverFlightRenderDistance(mc);
        enforceFlightRenderDistance(mc);
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            resetState();
        } else if (player.isSpectator()) {
            resetState();
        } else if (!player.isPassenger() && player.getVehicle() == null) {
            ChunkHoleRepair.tick(mc, player, bridge);
            if (!FxConfig.SPEC.isLoaded()
                    || !FxConfig.chunkSkipEnabled(mc.level)
                    || !ElytraPhysics.wearingUnit(player)) {
                resetState();
            } else if (!mc.isPaused()) {
                lodHeightBudget = skipWanted ? 28 : 8;
                if ((player.tickCount & 19) == 0) {
                    DhCompat.primeLevelWrapper();
                }

                tickSurfaceTp(player, mc, bridge);
                maybeLoadForTerrainContact(player, mc, bridge);
                if (voidEscapeTicks > 0) {
                    if (!inSkipFlow()) {
                        voidEscapeTicks = 0;
                    } else {
                        voidEscapeTicks--;
                        if (voidEscapeTicks == 0) {
                            escapeVoidFloor(player, mc, bridge);
                        }
                    }
                }

                if (!player.isFallFlying()) {
                    skipWanted = false;
                    skipThisTick = false;
                    pressureTicks = 0;
                    exitBelowThresholdTicks = 0;
                    serverSkipHold = 0;
                    serverSlowTicks = 0;
                    clientSlowTicks = 0;
                }

                if (!inhibitPackets || !ElytraPhysics.isHoverActive()) {
                    hoverCatchUpRequested = false;
                }

                if (reengageCooldown > 0) {
                    reengageCooldown--;
                }

                if (chunkPressureGraceTicks > 0) {
                    chunkPressureGraceTicks--;
                }

                if (settleGrace > 0) {
                    settleGrace--;
                }

                if (gateWasInhibited && !inhibitPackets) {
                    alignChunkCenter(mc, player);
                    viewCenterAlignTicks = Math.max(viewCenterAlignTicks, 40);
                }

                gateWasInhibited = inhibitPackets;
                if (skipPhase == 2 && !peerHoverSettling && !inhibitPackets && !bridge.syncPending()) {
                    skipPhase = 0;
                }

                Vec3 motion = player.getDeltaMovement();
                double speed = motion.length();
                double horizontalSpeed = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
                boolean hoverAnchorHold = holdHoverAnchor(player, mc, bridge, horizontalSpeed);
                BlockPos feet = player.blockPosition();
                boolean clientChunk = mc.level.hasChunkAt(feet);
                boolean serverChunk = bridge.hasChunk(player, feet);
                if (clientChunk && serverChunk) {
                    boolean missing = false;
                } else {
                    boolean missing = true;
                }

                if (clientChunkUsable(mc, feet.getX() >> 4, feet.getZ() >> 4)) {
                    double remembered = clientColumnSurface(mc, feet);
                    if (!Double.isNaN(remembered) && remembered <= mc.level.getMaxY()) {
                        lastKnownGroundValid = true;
                        lastKnownGroundX = feet.getX() + 0.5;
                        lastKnownGroundY = remembered;
                        lastKnownGroundZ = feet.getZ() + 0.5;
                    }
                }

                boolean insideSolid = clientChunk && isStuckInSolid(player, mc);
                if (insideSolid && ElytraPhysics.wearingUnit(player)) {
                    solidStuckTicks++;
                    if (solidStuckTicks >= 20 && !surfaceTpPending) {
                        solidStuckTicks = 0;
                        surfaceTpCancelCooldown = 0;
                        beginSurfaceTp(player, mc, bridge);
                    }
                } else {
                    solidStuckTicks = 0;
                }

                if (skipWanted && insideSolid) {
                    burrowTicks++;
                } else {
                    burrowTicks = 0;
                }

                if (burrowTicks >= 10) {
                    burrowTicks = 0;
                    forceLanding = true;
                }

                boolean skipping = skipWanted;
                if (hoverAnchorHold) {
                    hoverLoadPending = true;
                    hoverLoadPendingTicks = 0;
                    terrainLoadGrace = 40;
                    gateHoldTicks = 0;
                } else if (inhibitPackets && !skipWanted && !surfaceTpPending && !rescuePending && !landingHoldActive) {
                    boolean terrainLoad = wantsTerrainLoad(mc, player);
                    boolean flightEnded = !player.isFallFlying();
                    boolean staleFlight = player.isFallFlying() && gateHoldTicks >= 20;
                    boolean safety = ++gateHoldTicks > 600;
                    boolean skipExitHandoff = wasSkipping && !skipping;
                    if (terrainLoad || flightEnded || staleFlight || safety || skipExitHandoff) {
                        gateHoldTicks = 0;
                        boolean canSync = prepareSafeReanchor(player, mc, bridge);
                        if (!canSync) {
                            restoreViewAfterFlightReopen = false;
                        } else {
                            inhibitPackets = false;
                            skipPhase = 2;
                            restoreViewAfterFlightReopen =
                                    (staleFlight || skipExitHandoff) && !terrainLoad && !flightEnded;
                            alignChunkCenter(mc, player);
                            viewCenterAlignTicks = 40;
                            LOG.debug(
                                    "chunk center aligned to {},{} for gate reopen",
                                    player.blockPosition().getX() >> 4,
                                    player.blockPosition().getZ() >> 4);
                            bridge.syncPlayer(player);
                            if (ElytraPhysics.isHoverActive()) {
                                hoverLoadPending = true;
                                hoverLoadPendingTicks = 0;
                                terrainLoadGrace = 40;
                                if (!bridge.local()) {
                                    peerHoverSettling = true;
                                    peerHoverSettleTicks = 0;
                                }
                            }

                            groundViewResyncTicks = 20;
                            catchUpCooldown = 400;
                        }
                    }
                } else {
                    gateHoldTicks = 0;
                }

                if (skipping && !wasSkipping) {
                    flightShrinkStartedMs = System.currentTimeMillis();
                    flightShrinkAbandoned = false;
                    settledY = 0.0 / 0.0;
                    settleGrace = 0;
                    inhibitPackets = true;
                    onSkipEntry();
                    bridge.cancelPendingSync();
                    handoffViewWaitTicks = 0;
                    anchorViewGraceActive = false;
                    peerHoverSettling = false;
                    peerHoverSettleTicks = 0;
                    hostHoverAnchorTicks = 0;
                    skipPhase = 1;
                    exitBelowThresholdTicks = 0;
                    chunkPressureGraceTicks = 0;
                    restoreViewAfterFlightReopen = false;
                    viewCenterAlignTicks = 0;
                    groundViewResyncTicks = 0;
                    landingSyncDelay = 0;
                    landingHoldActive = false;
                    resetPreload();
                    preloadBudget = 3;
                    patchIndex = 0;
                    patchCooldown = 0;
                    landingApproachSynced = false;
                    if (forcedChunkX != -2147483648) {
                        forcedChunkX = -2147483648;
                        forcedChunkZ = -2147483648;
                    }

                    if (ritualEnabled()) {
                        if (testShrinkServerViewDistance() && canShrinkFlightView()) {
                            applyViewDistance(bridge, 2);
                        }
                    }

                    LOG.debug(
                            "chunk skip on at {} blocks/tick horizontal (total {}, threshold {}, terrainMissing {}, unhealthy {}, "
                                    + "serverTickMs={}, serverAgeMs={}, clientTickMs={}, clientRd={}, tracking={}, switches clientShrink={} "
                                    + "serverShrink={} dhOverdraw={} directRd={})",
                            new Object[] {
                                String.format("%.1f", horizontalSpeed),
                                String.format("%.1f", speed),
                                String.format("%.1f", threshold),
                                terrainMissing(player, bridge),
                                serverUnhealthy(bridge),
                                lastServerTickMs,
                                lastServerAgeMs,
                                lastClientTickMs,
                                mc.options.renderDistance().get(),
                                bridge.trackingViewDistance(),
                                testShrinkClientRd(),
                                testShrinkServerViewDistance(),
                                testWriteDhOverdraw(),
                                testBypassRenderDistanceRebuild()
                            });
                    fallbackLoad = false;
                }

                if (!skipping && wasSkipping) {
                    forceLanding = false;
                    LOG.debug(
                            "chunk skip off at {} blocks/tick horizontal (total {}), threshold {}, clientRd={}, tracking={}",
                            new Object[] {
                                String.format("%.1f", horizontalSpeed),
                                String.format("%.1f", speed),
                                String.format("%.1f", threshold),
                                mc.options.renderDistance().get(),
                                bridge.trackingViewDistance()
                            });
                    reengageCooldown = 20;
                    chunkPressureGraceTicks = EXIT_CHUNK_GRACE_TICKS;
                    exitBelowThresholdTicks = 0;
                }

                wasSkipping = skipping;
                if (peerHoverSettling) {
                    peerHoverSettleTicks++;
                    double settleSpeed = player.getDeltaMovement().length();
                    boolean stillHover = ElytraPhysics.isHoverActive() && !skipping && skipPhase == 2;
                    boolean settled = !stillHover || settleSpeed <= 0.08 || peerHoverSettleTicks >= 80;
                    if (settled) {
                        peerHoverSettling = false;
                        bridge.syncPlayer(player);
                    }
                }

                if (inhibitPackets) {
                    if (serverSettled()) {
                        if (shrinkSettleTicks < 200) {
                            shrinkSettleTicks++;
                        }
                    } else {
                        shrinkSettleTicks = 0;
                    }
                } else {
                    shrinkSettleTicks = 0;
                }

                if (inhibitPackets
                        && ritualEnabled()
                        && testShrinkServerViewDistance()
                        && shrinkSettleTicks >= 40
                        && appliedViewDistance != 2
                        && !flightShrinkAbandoned) {
                    int desiredFlightRd = FxConfig.SPEC.isLoaded() ? FxConfig.FLIGHT_RENDER_DISTANCE.get() : 2;
                    if (flightShrinkTooLate()
                            && (Integer) mc.options.renderDistance().get() != desiredFlightRd) {
                        abandonFlightShrink("server");
                    } else {
                        applyViewDistance(bridge, 2);
                    }
                }

                boolean hovering = ElytraPhysics.isHoverActive();
                if (inSkipFlow()
                        && inhibitPackets
                        && !skipping
                        && !landingHoldActive
                        && !surfaceTpPending
                        && !hoverAnchorHold
                        && catchUpEnabled()
                        && (catchUpCooldown <= 0 || hovering)
                        && hovering) {
                    alignChunkCenter(mc, player);
                    viewCenterAlignTicks = 40;
                    bridge.syncPlayer(player);
                    catchUpCooldown = 400;
                    inhibitPackets = false;
                    hoverCatchUpRequested = false;
                    groundViewResyncTicks = 20;
                    fallbackLoad = false;
                    hoverLoadPending = true;
                    hoverLoadPendingTicks = 0;
                    terrainLoadGrace = 40;
                }

                if (catchUpCooldown > 0) {
                    catchUpCooldown--;
                }

                if (bridge.local()) {
                    int playerListRd = bridge.viewDistance();
                    if (playerListRd >= 2 && playerListRd != lastPlayerListViewDistance) {
                        boolean settingChanged = lastPlayerListViewDistance >= 2;
                        lastPlayerListViewDistance = playerListRd;
                        if (!inhibitPackets) {
                            if (settingChanged) {
                                // The server already uses the new setting, so only the tracked value has to follow.
                                reapplyViewDistance(bridge, playerListRd);
                            }

                            groundViewResyncTicks = 5;
                        }
                    }

                    if (!inhibitPackets
                            && groundViewResyncTicks > 0
                            && !bridge.syncPending()
                            && (wantsTerrainLoad(mc, player) || restoreViewAfterFlightReopen)) {
                        groundViewResyncTicks--;
                        if (groundViewResyncTicks == 0) {
                            restoreGroundView(bridge);
                        }
                    }
                }

                if (restoreViewAfterFlightReopen
                        && !inhibitPackets
                        && savedRenderDistance < 0
                        && (!bridge.local() || groundViewResyncTicks == 0)
                        && !bridge.syncPending()
                        && skipPhase == 0) {
                    restoreViewAfterFlightReopen = false;
                }

                if (modeNoticeTicks > 0) {
                    modeNoticeTicks--;
                }

                if (terrainLoadedTicks > 0) {
                    terrainLoadedTicks--;
                }

                if (hoverLoadPending) {
                    BlockPos hoverFeet = player.blockPosition();
                    if (terrainUnderFootReady(mc, hoverFeet)) {
                        hoverLoadPending = false;
                    } else if (player.isFallFlying()
                            && !landingHoldActive
                            && !surfaceTpPending
                            && player.getDeltaMovement().horizontalDistance() > 4.0) {
                        hoverLoadPending = false;
                    } else if (++hoverLoadPendingTicks > 1200) {
                        hoverLoadPending = false;
                        hoverLoadPendingTicks = 0;
                    }
                }

                if (terrainLoadGrace > 0) {
                    terrainLoadGrace--;
                }

                if (postLandingCountdown > 0 && !inhibitPackets && !landingHoldActive) {
                    postLandingCountdown = 0;
                }

                int clientChunks = Math.max(2, mc.options.getEffectiveRenderDistance());
                int coveredChunks = Math.max(2, bridge.trackingViewDistance());
                int lodStartChunks = Math.max(2, coveredChunks - 1);
                float overdraw =
                        inhibitPackets ? 0.0F : Math.max(0.05F, Math.min(1.0F, (float) lodStartChunks / clientChunks));
                if (testWriteDhOverdraw()) {
                    DhTuning.setOverdraw(overdraw);
                    DhTuning.setDitherFade(false);
                } else {
                    DhTuning.restoreOverdraw();
                    DhTuning.restoreDitherFade();
                }

                if (!player.isFallFlying()) {
                    rescuePending = false;
                } else if (postLandingCountdown > 0) {
                    postLandingCountdown = 0;
                }

                if (landingHoldActive && !inhibitPackets) {
                    boolean clientReady = clientChunkUsable(mc, feet.getX() >> 4, feet.getZ() >> 4);
                    boolean groundKnown = !Double.isNaN(surfaceEstimate(player, mc, bridge, feet))
                            || bridge.landingSurface() != -2147483648;
                    if (clientReady && (groundKnown || landingHoldTicks > 100)) {
                        landingHoldActive = false;
                        landingHoldTicks = 0;
                        terrainLoadedTicks = 40;
                    }
                }

                if (inhibitPackets && !surfaceTpPending) {
                    boolean ritualLanded = landingHoldActive || landedForLoad(player);
                    if (ritualEnabled()) {
                        if (ritualLanded) {
                            int seconds = FxConfig.SPEC.isLoaded() ? FxConfig.LANDING_RITUAL_SECONDS.get() : 0;
                            if (postLandingCountdown == 0 && seconds > 0) {
                                postLandingCountdown = seconds * 20;
                            }

                            if (postLandingCountdown > 0) {
                                postLandingCountdown--;
                            }

                            if (postLandingCountdown <= 0) {
                                if (!landingAnchorStarted) {
                                    landingAnchorStarted = true;
                                    landingAnchorTicks = 0;
                                    double knownGround = surfaceEstimate(player, mc, bridge, feet);
                                    if (!Double.isNaN(knownGround) && player.getY() < knownGround - 2.0) {
                                        double liftMargin =
                                                FxConfig.SPEC.isLoaded() ? FxConfig.SAFE_LANDING_MARGIN.get() : 1.0;
                                        player.setPos(player.getX(), knownGround + liftMargin, player.getZ());
                                        player.setDeltaMovement(Vec3.ZERO);
                                        player.fallDistance = 0.0F;
                                    }

                                    landingSurfaceChunkX =
                                            player.blockPosition().getX() >> 4;
                                    landingSurfaceChunkZ =
                                            player.blockPosition().getZ() >> 4;
                                    bridge.syncPlayer(player);
                                }

                                landingAnchorTicks++;
                                if (bridge.syncApplied()) {
                                    landingAnchorStarted = false;
                                    startPostLandingLoad(player, bridge);
                                } else if (landingAnchorTicks > 1200) {
                                    landingAnchorStarted = false;
                                    startPostLandingLoad(player, bridge);
                                } else if (landingAnchorTicks % 100 == 0) {
                                    bridge.syncPlayer(player);
                                }
                            }
                        } else {
                            postLandingCountdown = 0;
                            landingAnchorStarted = false;
                        }
                    } else if (landedForLoad(player)) {
                        landingSyncDelay++;
                        if (landingSyncDelay >= 40) {
                            bridge.syncPlayer(player);
                            inhibitPackets = false;
                            landingSyncDelay = 0;
                        }
                    }
                } else {
                    landingSyncDelay = 0;
                    if (postLandingCountdown > 0) {
                        postLandingCountdown = 0;
                    }
                }

                if (!inSkipFlow()) {
                    roofFloorGrace = 0;
                } else if (isNether(mc)) {
                    double roofFloor = netherRoofFloor(mc);
                    if (player.getY() >= roofFloor + 2.0) {
                        roofFloorGrace = 240;
                    } else if (roofFloorGrace > 0) {
                        roofFloorGrace--;
                    }

                    if (roofFloorGrace > 0 && player.getY() < roofFloor - 1.5 && player.getDeltaMovement().y < -4.0) {
                        double from = player.getY();
                        player.setPos(player.getX(), roofFloor + 1.2, player.getZ());
                        player.setDeltaMovement(0.0, 0.0, 0.0);
                        player.fallDistance = 0.0F;
                        ElytraPhysics.endFlight(player, "roof floor");
                        roofFloorGrace = 0;
                        catchUpCooldown = 0;
                        fallbackLoad = false;
                        if (ElytraPhysics.hoverAvailable() && !player.isSpectator()) {
                            ElytraPhysics.requestHover();
                        }

                        LOG.debug(
                                "chunk skip: caught the aircraft on the nether roof floor from y={}",
                                String.format("%.1f", from));
                        return;
                    }
                }

                double floor = mc.level.getMinY();
                if (inSkipFlow()) {
                    boolean atVoidLine = VoidLimits.voidFall(player, mc);
                    boolean preFloor = atVoidLine
                            && !player.onGround()
                            && (!isNether(mc) || !player.isInLava())
                            && (player.getDeltaMovement().y < -0.3 || !player.isFallFlying());
                    if (preFloor && !surfaceTpPending) {
                        beginSurfaceTp(player, mc, bridge, player.getX(), player.getZ(), 1);
                    }

                    boolean voidSeated = voidHold || atVoidLine;
                    voidStuckTicks = voidSeated ? voidStuckTicks + 1 : 0;
                    if (voidSeated) {
                        beginSurfaceTp(player, mc, bridge, 1);
                    }

                    if (voidStuckTicks >= 60 && !surfaceTpPending && !bridge.canSurfaceRescue()) {
                        voidEscapeTicks = Math.max(voidEscapeTicks, 40);
                    }

                    if (voidHold || atVoidLine) {
                        rescuePending = true;
                        rescue(player, mc, bridge);
                    }

                    if (!surfaceTpPending && player.getY() < floor) {
                        rescuePending = true;
                        if (rescueCooldown <= 0) {
                            rescue(player, mc, bridge);
                        }

                        if (player.getY() < floor) {
                            player.setPos(player.getX(), floor, player.getZ());
                            player.setDeltaMovement(0.0, 0.0, 0.0);
                            player.fallDistance = 0.0F;
                            voidEscapeTicks = Math.max(voidEscapeTicks, 40);
                            if (!voidHold) {
                                voidHold = true;
                                inhibitPackets = false;
                                groundViewResyncTicks = 20;
                                fallbackLoad = true;
                                hoverLoadPending = true;
                                hoverLoadPendingTicks = 0;
                                terrainLoadGrace = 40;
                                ElytraPhysics.endFlight(player, "void floor");
                                if (ElytraPhysics.hoverAvailable() && !player.isSpectator()) {
                                    ElytraPhysics.requestHover();
                                    LOG.debug("chunk skip: caught the aircraft on the void floor in hover");
                                }

                                LOG.debug(
                                        "chunk skip: holding the aircraft above the void at y={}",
                                        String.format("%.1f", floor));
                            }
                        }

                        return;
                    }

                    if (player.getY() > floor + 4.0) {
                        voidHold = false;
                    }
                } else {
                    voidStuckTicks = 0;
                }

                boolean settledRecently =
                        settleGrace > 0 && Double.isFinite(settledY) && player.getY() >= settledY - 2.0;
                boolean fallFlying = player.isFallFlying();
                boolean inFluid = player.isInWater() || player.isInLava();
                boolean ascending = motion.y > 0.3;
                boolean stuckInGround = insideSolid && !fallFlying || player.getY() <= floor + 0.01;
                boolean realClientChunk = clientChunkUsable(mc, feet.getX() >> 4, feet.getZ() >> 4);
                boolean terrainUntrusted = skipWanted || !realClientChunk;
                double belowGroundY = clientColumnSurface(mc, feet);
                boolean belowGround = terrainUntrusted && !Double.isNaN(belowGroundY) && player.getY() < belowGroundY;
                if (!inhibitPackets || !landingHoldActive && terrainLoadGrace <= 0) {
                    if (!inhibitPackets && viewCenterAlignTicks > 0) {
                        viewCenterAlignTicks--;
                        mc.level.getChunkSource().updateViewCenter(feet.getX() >> 4, feet.getZ() >> 4);
                    }
                } else {
                    mc.level.getChunkSource().updateViewCenter(feet.getX() >> 4, feet.getZ() >> 4);
                    viewCenterAlignTicks = 0;
                }

                if (landingHoldActive) {
                    double holdGround = landingGround(player, mc, bridge);
                    if (Double.isNaN(holdGround)) {
                        landingHoldActive = false;
                        landingHoldTicks = 0;
                        postLandingCountdown = 0;
                        landingAnchorStarted = false;
                        inhibitPackets = false;
                        fallbackLoad = false;
                    } else {
                        keepLandingHold(player, holdGround);
                        landingHoldTicks++;
                        if (landingHoldTicks > 400) {
                            landingHoldActive = false;
                            landingHoldTicks = 0;
                            postLandingCountdown = 0;
                            landingAnchorStarted = false;
                            inhibitPackets = false;
                            LOG.info("chunk skip: gave up the landing hold after {} s (no terrain arrived)", 20);
                        } else if ((player.tickCount & 9) == 0) {
                            bridge.requestSurface(player, feet.getX(), feet.getZ());
                        }
                    }
                } else if (fallFlying) {
                    if (inSkipFlow()) {
                        if (ritualEnabled()) {
                            ritualFlightMonitor(player, mc, bridge, feet, skipping);
                        } else if (!skipping && nearTerrainContact(player, mc, bridge, feet)) {
                            preloadLandingChunks(player, mc, bridge, feet);
                        }
                    }
                } else if (!fallFlying) {
                    resetPreload();
                    resetPrediction();
                }

                if (pushProbePending && pushProbeX != -2147483648) {
                    pushProbePending = false;
                }

                if (postLandingPushTicks > 0) {
                    postLandingPushTicks--;
                    if (landingPushCooldown > 0) {
                        landingPushCooldown--;
                    } else {
                        int pcx = feet.getX() >> 4;
                        int pcz = feet.getZ() >> 4;
                        boolean pushed = false;
                        if (clientChunkUsable(mc, pcx, pcz)) {
                            for (int[] offset : LANDING_PATCH) {
                                int nx = pcx + offset[0];
                                int nz = pcz + offset[1];
                                if (!clientChunkUsable(mc, nx, nz) && bridge.serverChunkReady(player, nx, nz)) {
                                    bridge.pushChunk(player, nx, nz);
                                    pushed = true;
                                    break;
                                }
                            }
                        } else if (bridge.serverChunkReady(player, pcx, pcz)) {
                            bridge.pushChunk(player, pcx, pcz);
                            pushed = true;
                        }

                        if (pushed) {
                            landingPushCooldown = 20;
                        }
                    }
                }

                boolean landing = inSkipFlow() && (stuckInGround || fallFlying && !inFluid && belowGround);
                if (!landing) {
                    rescuePending = false;
                } else if (!settledRecently) {
                    rescuePending = true;
                }

                if (rescuePending) {
                    if ((fallFlying || stuckInGround) && !inFluid) {
                        try {
                            rescue(player, mc, bridge);
                        } catch (RuntimeException error) {
                            rescuePending = false;
                            LOG.warn("chunk skip rescue failed: {}", error.toString());
                        }
                    } else {
                        rescuePending = false;
                    }
                }

                if (!viewDistanceApplied && bridge.local()) {
                    applyViewDistance(bridge, configuredViewDistance(bridge));
                    viewDistanceApplied = true;
                }

                enforceGroundRenderDistance(mc);
                long tickMs = (System.nanoTime() - tickStart) / 1000000L;
                lastClientTickMs = tickMs;
                if (tickMs >= 40L) {
                    LOG.debug("slow client tick {} ms (skip={} inhibit={} clientRd={} tracking={})", new Object[] {
                        tickMs,
                        skipWanted,
                        inhibitPackets,
                        mc.options.renderDistance().get(),
                        bridge.trackingViewDistance()
                    });
                }
            }
        } else {
            resetState();
        }
    }

    public static void onServerTick(MinecraftServer server) {
        try {
            ServerBridge.current(Minecraft.getInstance()).serverTick();
        } catch (RuntimeException error) {
            LOG.debug("server tick bridge failed: {}", error.toString());
        }

        long now = System.nanoTime();
        if (pauseStartedNs != 0L) {
            lastServerTickEndNs = now;
            lastServerTickMs = 0L;
            serverTickClockValid = false;
        } else if (lastServerTickEndNs != 0L && lastServerTickEndNs < pauseEndedNs) {
            lastServerTickEndNs = now;
            lastServerTickMs = 0L;
            serverTickClockValid = false;
            pauseEndedNs = 0L;
        } else {
            if (lastServerTickEndNs != 0L) {
                long ms = (now - lastServerTickEndNs) / 1000000L;
                lastServerTickMs = Math.min(ms, 5000L);
                if (ms >= 60L && now - lastSlowServerLogNs > 3000000000L) {
                    lastSlowServerLogNs = now;
                    LOG.debug(
                            "slow server tick {} ms (skip={} inhibit={} tracking={})",
                            new Object[] {ms, skipWanted, inhibitPackets, appliedViewDistance});
                }
            } else {
                lastServerTickMs = 0L;
            }

            serverTickClockValid = true;
            lastServerTickEndNs = now;
        }
    }

    private static int effectiveServerViewDistance() {
        if (!distantHorizonsLoaded()) {
            return 12;
        }

        int configured = FxConfig.SPEC.isLoaded() ? FxConfig.SERVER_VIEW_DISTANCE.get() : 6;
        return Math.max(2, configured);
    }

    private static int configuredViewDistance(ServerBridge bridge) {
        int configured = effectiveServerViewDistance();
        return Math.min(configured, Math.max(2, bridge.viewDistance()));
    }

    private static int playerOwnRenderDistance() {
        if (savedRenderDistance > 0) {
            return savedRenderDistance;
        }

        if (playerRenderDistance > 0) {
            return playerRenderDistance;
        }

        Minecraft mc = Minecraft.getInstance();
        return mc.options != null ? (Integer) mc.options.renderDistance().get() : -1;
    }

    private static int groundViewDistance() {
        int own = playerOwnRenderDistance();
        return own > 0 ? Math.max(2, Math.min(32, own)) : effectiveServerViewDistance();
    }

    private static boolean carriesPlayer(LocalPlayer player, ServerBridge bridge) {
        if (player == null) {
            return false;
        }

        for (Entity passenger : player.getPassengers()) {
            if (passenger instanceof Player) {
                return true;
            }
        }

        if (bridge != null && bridge.carriesPlayer(player)) {
            return true;
        }

        if (CARRY_ON_MANAGER == null) {
            return false;
        }

        try {
            Class<?> typeClass = Class.forName("tschipp.carryon.common.carry.CarryOnData$CarryType");
            Object data =
                    CARRY_ON_MANAGER.getMethod("getCarryData", Player.class).invoke(null, player);
            if (data != null) {
                Object playerType = typeClass.getField("PLAYER").get(null);
                Object carrying =
                        data.getClass().getMethod("isCarrying", typeClass).invoke(data, playerType);
                return Boolean.TRUE.equals(carrying);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            LOG.trace("carry-data reflection probe failed: {}", error.toString());
        }

        return false;
    }

    private static boolean otherPlayersOnline(ServerBridge bridge, LocalPlayer player) {
        return bridge != null && bridge.local() && bridge.hasOtherPlayers(player);
    }

    private static void applyViewDistance(ServerBridge bridge, int target) {
        if (bridge.local()) {
            int clamped = Math.max(2, target);
            LocalPlayer player = Minecraft.getInstance().player;
            if (otherPlayersOnline(bridge, player)) {
                appliedViewDistance = clamped;
                if (inhibitPackets && clamped == 2 && player != null) {
                    if (bridge.setPilotViewDistance(player, clamped)) {
                        pilotViewActive = true;
                    }
                }
            } else if (clamped != appliedViewDistance) {
                appliedViewDistance = clamped;
                bridge.setViewDistance(clamped);
            }
        }
    }

    private static void reapplyViewDistance(ServerBridge bridge, int target) {
        if (bridge.local()) {
            int clamped = Math.max(2, target);
            appliedViewDistance = clamped;
            LocalPlayer player = Minecraft.getInstance().player;
            if (otherPlayersOnline(bridge, player)) {
                if (!bridge.syncPending()) {
                    if (pilotViewActive && player != null) {
                        bridge.clearPilotViewDistance(player);
                        pilotViewActive = false;
                        appliedViewDistance = Math.max(2, bridge.viewDistance());
                    }
                }
            } else {
                bridge.setViewDistance(clamped);
            }
        }
    }

    private static void restoreGroundView(ServerBridge bridge) {
        int target = groundViewDistance();
        if (!otherPlayersOnline(bridge, Minecraft.getInstance().player) && bridge.trackingViewDistance() < target) {
            GROUND_VIEW_RAMP.start(bridge.viewDistance());
        } else {
            GROUND_VIEW_RAMP.cancel();
            reapplyViewDistance(bridge, target);
        }
    }

    /** Covers flights that end without a landing, such as a death or losing the drive. */
    private static void restoreAbandonedFlightView() {
        Minecraft mc = Minecraft.getInstance();
        ServerBridge bridge = ServerBridge.current(mc);
        if (mc.level != null
                && bridge.local()
                && appliedViewDistance > 0
                && appliedViewDistance < groundViewDistance()) {
            restoreGroundView(bridge);
        }
    }

    /** Runs outside the flight state checks so a ramp still completes after the drive is taken off. */
    private static void tickGroundViewRamp(Minecraft mc, ServerBridge bridge) {
        if (!GROUND_VIEW_RAMP.active()) {
            return;
        }

        if (mc.level == null
                || mc.player == null
                || !bridge.local()
                || otherPlayersOnline(bridge, mc.player)
                || GROUND_VIEW_RAMP.outdated(bridge.viewDistance())) {
            GROUND_VIEW_RAMP.cancel();
            return;
        }

        if (mc.isPaused() || inhibitPackets || groundViewResyncTicks > 0 || bridge.syncPending()) {
            return;
        }

        int current = bridge.trackingViewDistance();
        int target = groundViewDistance();
        if (current >= target) {
            GROUND_VIEW_RAMP.cancel();
        } else if (GROUND_VIEW_RAMP.stepDue(mc.level.getChunkSource(), mc.player.chunkPosition(), current)) {
            int next = Math.min(target, current + GroundViewRamp.STEP_CHUNKS);
            LOG.debug("ground view distance {} -> {} (target {})", current, next, target);
            reapplyViewDistance(bridge, next);
        }
    }

    private static boolean canShrinkFlightView() {
        return levelAgeTicks < 1200 ? false : shrinkSettleTicks >= 10;
    }

    private static boolean canShrinkClientFlightView() {
        return shrinkSettleTicks < 10 ? false : levelAgeTicks >= 1200 || appliedViewDistance == 2;
    }

    private static boolean serverSettled() {
        ServerBridge bridge = ServerBridge.current(Minecraft.getInstance());
        long peerAge = bridge.observedServerTickAgeMs();
        if (peerAge < 0L) {
            if (!serverTickClockValid) {
                return false;
            } else {
                return lastServerTickMs > 120L ? false : (System.nanoTime() - lastServerTickEndNs) / 1000000L <= 150L;
            }
        } else {
            long peerTick = bridge.observedServerTickMs();
            return peerAge <= 150L && (peerTick < 0L || peerTick <= 120L);
        }
    }

    private static void startPostLandingLoad(LocalPlayer player, ServerBridge bridge) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            mc.level.getChunkSource().updateViewCenter(player.getBlockX() >> 4, player.getBlockZ() >> 4);
        }

        preloadActive = false;
        preloadMarkValid = false;
        releasePreloadTickets(player);
        bridge.alignPlayer(player);
        int landing = isNether(mc) ? -2147483648 : bridge.landingSurface();
        if (landing != -2147483648 && mc.level != null && landing > mc.level.getMinY()) {
            double margin = FxConfig.SPEC.isLoaded() ? FxConfig.SAFE_LANDING_MARGIN.get() : 1.0;
            double target = landing + margin;
            if (player.getY() < target) {
                player.setPos(player.getX(), target, player.getZ());
                player.setDeltaMovement(Vec3.ZERO);
                player.fallDistance = 0.0F;
                bridge.syncPlayer(player);
            }
        }

        groundViewResyncTicks = appliedViewDistance == 2 ? 40 : 0;
        inhibitPackets = false;
        terrainLoadGrace = 40;
        postLandingPushTicks = 60;
        landingPushCooldown = 0;
        fallbackLoad = true;
        hoverLoadPending = true;
        hoverLoadPendingTicks = 0;
        if (forcedChunkX != -2147483648) {
            bridge.unforceChunk(player, forcedChunkX, forcedChunkZ);
            forcedChunkX = -2147483648;
            forcedChunkZ = -2147483648;
        }
    }

    private static void escapeVoidFloor(LocalPlayer player, Minecraft mc, ServerBridge bridge) {
        if (surfaceTpPending) {
            voidEscapeTicks = Math.max(voidEscapeTicks, 40);
        } else if (beginSurfaceTp(player, mc, bridge, 1)) {
            voidEscapeTicks = 0;
        } else {
            if (ElytraPhysics.hoverAvailable() && !player.isSpectator()) {
                ElytraPhysics.requestHover();
            }

            voidHold = true;
            voidStuckTicks = 0;
            rescueAttempts = 0;
            rescuePending = false;
            inhibitPackets = false;
            groundViewResyncTicks = 20;
            fallbackLoad = false;
            voidEscapeTicks = Math.max(voidEscapeTicks, 40);
            LOG.debug(
                    "chunk skip: no surface rescue on this server, hovering the aircraft above the void at y={} (fly out manually)",
                    String.format("%.1f", player.getY()));
        }
    }

    private static int clientHeightAt(Minecraft mc, int blockX, int blockZ, double floor) {
        return mc.level != null && mc.level.hasChunk(blockX >> 4, blockZ >> 4)
                ? mc.level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, blockX, blockZ)
                : (int) floor;
    }

    private static double[] nearestClientGround(LocalPlayer player, Minecraft mc, double floor) {
        BlockPos feet = player.blockPosition();
        int centreX = feet.getX() >> 4;
        int centreZ = feet.getZ() >> 4;

        for (int r = 1; r <= 8; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == r
                            && clientChunkUsable(mc, centreX + dx, centreZ + dz)) {
                        int blockX = (centreX + dx << 4) + 8;
                        int blockZ = (centreZ + dz << 4) + 8;
                        int height = mc.level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, blockX, blockZ);
                        if (height > floor + 1.0) {
                            return new double[] {blockX + 0.5, height + 2.0, blockZ + 0.5};
                        }
                    }
                }
            }
        }

        return null;
    }

    private static boolean prepareSafeReanchor(LocalPlayer player, Minecraft mc, ServerBridge bridge) {
        BlockPos feet = player.blockPosition();
        boolean hasClientChunk = mc.level != null && mc.level.hasChunkAt(feet);
        boolean stuck = hasClientChunk && isStuckInSolid(player, mc);
        boolean airborne = !player.onGround();
        if (hasClientChunk || airborne) {
            double ground = surfaceEstimate(player, mc, bridge, feet);
            if (Double.isNaN(ground)) {
                ground = coarseTerrainHeight(player, mc, bridge, feet);
            }

            if (!Double.isNaN(ground) && (stuck || airborne) && player.getY() < ground + 2.5) {
                double margin = FxConfig.SPEC.isLoaded() ? FxConfig.SAFE_LANDING_MARGIN.get() : 1.0;
                double to = ground + Math.max(1.0, margin) + 1.0;
                player.setPos(player.getX(), Math.max(player.getY(), to), player.getZ());
                player.setDeltaMovement(Vec3.ZERO);
                player.fallDistance = 0.0F;
                feet = player.blockPosition();
                stuck = mc.level.hasChunkAt(feet) && isStuckInSolid(player, mc);
            }
        }

        if (stuck) {
            surfaceTpCancelCooldown = 0;
            if (beginSurfaceTp(player, mc, bridge)) {
                return false;
            }
        }

        return true;
    }

    private static boolean beginSurfaceTp(LocalPlayer player, Minecraft mc, ServerBridge bridge) {
        return beginSurfaceTp(player, mc, bridge, player.getX(), player.getZ(), 0);
    }

    private static boolean beginSurfaceTp(LocalPlayer player, Minecraft mc, ServerBridge bridge, int reason) {
        return beginSurfaceTp(player, mc, bridge, player.getX(), player.getZ(), reason);
    }

    private static boolean beginSurfaceTp(
            LocalPlayer player, Minecraft mc, ServerBridge bridge, double targetX, double targetZ) {
        return beginSurfaceTp(player, mc, bridge, targetX, targetZ, 0);
    }

    private static boolean beginSurfaceTp(
            LocalPlayer player, Minecraft mc, ServerBridge bridge, double targetX, double targetZ, int reason) {
        if (surfaceTpPending) {
            return true;
        }

        if (player != null && mc != null && bridge != null && (surfaceTpCancelCooldown <= 0 || reason == 1)) {
            if (reason == 1) {
                surfaceTpCancelCooldown = 0;
            }

            surfaceTpPending = true;
            surfaceTpAcked = false;
            surfaceTpAckTick = 0;
            surfaceTpNoLiftTicks = 0;

            try {
                SurfaceRescue.takeSurfaceTeleportLanded();
                SurfaceRescue.takeSurfaceTeleportFailed();
            } catch (RuntimeException error) {
                LOG.debug("could not clear the pending surface teleport results", error);
            }

            peerHoverSettling = false;
            peerHoverSettleTicks = 0;
            hostHoverAnchorTicks = 0;
            skipPhase = 3;
            surfaceTpStartTick = player.tickCount;
            surfaceTpLastRetick = player.tickCount;
            surfaceTpStartX = player.getX();
            surfaceTpStartY = player.getY();
            surfaceTpStartZ = player.getZ();
            surfaceTpTargetX = targetX;
            surfaceTpTargetZ = targetZ;
            surfaceTpReason = reason;
            ElytraPhysics.endFlight(player, "surface rescue");
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0.0F;
            inhibitPackets = true;
            landingHoldActive = false;
            landingHoldTicks = 0;
            postLandingCountdown = 0;
            landingAnchorStarted = false;
            voidHold = false;
            voidStuckTicks = 0;
            voidEscapeTicks = 0;
            rescuePending = false;
            fallbackLoad = true;
            hoverLoadPending = true;
            hoverLoadPendingTicks = 0;
            terrainLoadGrace = 40;
            groundViewResyncTicks = 0;
            bridge.cancelPendingSync();
            handoffViewWaitTicks = 0;
            bridge.beginSurfaceRescue(player, targetX, player.getY(), targetZ, reason);
            return true;
        } else {
            return false;
        }
    }

    private static void maybePrewarmSurfaceTarget(LocalPlayer player, Minecraft mc, ServerBridge bridge) {
        if (!surfaceTpPending && bridge.local() && ElytraPhysics.wearingUnit(player)) {
            Vec3 motion = player.getDeltaMovement();
            double hspeed = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
            boolean hovering = ElytraPhysics.isHoverActive();
            boolean slowDescent = hspeed < 4.0 && motion.y < -0.2;
            if (!hovering && !slowDescent) {
                prewarmSurfaceTicks = 0;
            } else if (!hovering && !inSkipFlow()) {
                prewarmSurfaceTicks = 0;
            } else if (++prewarmSurfaceTicks >= 10) {
                prewarmSurfaceTicks = 0;
                BlockPos feet = player.blockPosition();
                if (!terrainUnderFootReady(mc, feet)) {
                    bridge.prewarmSurfaceRescue(player, player.getX(), player.getZ());
                }
            }
        } else {
            prewarmSurfaceTicks = 0;
        }
    }

    private static void tickSurfaceTp(LocalPlayer player, Minecraft mc, ServerBridge bridge) {
        if (surfaceTpCancelCooldown > 0) {
            surfaceTpCancelCooldown--;
        }

        if (!surfaceTpPending) {
            maybePrewarmSurfaceTarget(player, mc, bridge);
        } else {
            boolean acked = SurfaceRescue.takeSurfaceTeleportLanded();
            boolean failed = SurfaceRescue.takeSurfaceTeleportFailed();
            if (failed) {
                cancelSurfaceTp(player);
            } else {
                double dist = player.position().distanceTo(new Vec3(surfaceTpStartX, surfaceTpStartY, surfaceTpStartZ));
                if (acked) {
                    surfaceTpAcked = true;
                    surfaceTpAckTick = player.tickCount;
                }

                boolean arrived;
                if (bridge.local()) {
                    arrived = surfaceTpAcked
                            && (dist > 0.5 || surfaceTpReason != 1 && player.tickCount - surfaceTpAckTick >= 2);
                } else {
                    boolean atTargetColumn = Math.abs(player.getX() - (surfaceTpTargetX + 0.5)) <= 2.0
                            && Math.abs(player.getZ() - (surfaceTpTargetZ + 0.5)) <= 2.0;
                    arrived = dist > 0.5
                            && atTargetColumn
                            && player.getDeltaMovement().lengthSqr() < 0.01;
                }

                if (acked && dist <= 0.5 && surfaceTpReason == 1) {
                    surfaceTpNoLiftTicks++;
                    surfaceTpLastRetick = Math.min(surfaceTpLastRetick, player.tickCount - 36);
                } else if (arrived) {
                    surfaceTpAcked = false;
                    surfaceTpNoLiftTicks = 0;
                    finishSurfaceTp(player);
                    return;
                }

                if (surfaceTpReason == 1 || surfaceTpReason == 0) {
                    int elapsedTicks = player.tickCount - surfaceTpStartTick;
                    if (elapsedTicks > 0 && elapsedTicks % 200 == 0 && surfaceTpPreRetick != elapsedTicks) {
                        surfaceTpPreRetick = elapsedTicks;
                        LOG.debug(
                                "surface tp: still waiting after {}s for column {} {}",
                                new Object[] {elapsedTicks / 20, surfaceTpTargetX, surfaceTpTargetZ});
                    }
                }

                if (player.tickCount - surfaceTpLastRetick >= 40) {
                    surfaceTpLastRetick = player.tickCount;
                    bridge.beginSurfaceRescue(
                            player, surfaceTpTargetX, surfaceTpStartY, surfaceTpTargetZ, surfaceTpReason);
                }

                player.setPos(surfaceTpStartX, surfaceTpStartY, surfaceTpStartZ);
                player.setDeltaMovement(Vec3.ZERO);
                player.fallDistance = 0.0F;
                fallbackLoad = true;
                hoverLoadPending = true;
                hoverLoadPendingTicks = 0;
                terrainLoadGrace = 40;
            }
        }
    }

    private static void finishSurfaceTp(LocalPlayer player) {
        surfaceTpPending = false;
        surfaceTpNoLiftTicks = 0;
        surfaceTpFallbackUsed = false;
        skipPhase = 0;
        solidStuckTicks = 0;
        surfaceTpCancelCooldown = 100;
        forceLanding = false;
        voidHold = false;
        voidStuckTicks = 0;
        voidEscapeTicks = 0;
        rescuePending = false;
        rescueAttempts = 0;
        rescueCooldown = 0;
        landingHoldActive = false;
        landingHoldTicks = 0;
        postLandingCountdown = 0;
        landingAnchorStarted = false;
        inhibitPackets = false;
        fallbackLoad = false;
        hoverLoadPending = true;
        hoverLoadPendingTicks = 0;
        terrainLoadGrace = 40;
        settleGrace = 40;
        settledY = player.getY();
        groundViewResyncTicks = 20;
        LOG.debug("chunk skip: surface tp done at y={}", String.format("%.1f", player.getY()));
    }

    private static void cancelSurfaceTp(LocalPlayer player) {
        surfaceTpPending = false;
        surfaceTpNoLiftTicks = 0;
        surfaceTpFallbackUsed = false;
        skipPhase = 0;
        surfaceTpCancelCooldown = 200;
        forceLanding = false;
        fallbackLoad = false;
        inhibitPackets = true;
        hoverLoadPending = true;
        hoverLoadPendingTicks = 0;
        terrainLoadGrace = 40;
        if (ElytraPhysics.hoverAvailable() && !player.isSpectator()) {
            ElytraPhysics.requestHover();
        }
    }

    private static void rescue(LocalPlayer player, Minecraft mc, ServerBridge bridge) {
        if (player != null
                && !player.isInWater()
                && !player.isInLava()
                && (!ElytraPhysics.isHovering(player) || isAtVoidFloor(player, mc))) {
            if (!player.isFallFlying() && !isStuckInSolid(player, mc) && !isAtVoidFloor(player, mc)) {
                rescuePending = false;
            } else {
                BlockPos rescueFeet = player.blockPosition();
                boolean rescueClientChunk = clientChunkUsable(mc, rescueFeet.getX() >> 4, rescueFeet.getZ() >> 4);
                if (!skipWanted && rescueClientChunk && !isStuckInSolid(player, mc) && !isAtVoidFloor(player, mc)) {
                    rescuePending = false;
                } else if (!surfaceTpPending) {
                    int rescueReason = isAtVoidFloor(player, mc) ? 1 : 0;
                    if (!isStuckInSolid(player, mc) && !isAtVoidFloor(player, mc)
                            || !beginSurfaceTp(player, mc, bridge, rescueReason)) {
                        if (rescueCooldown > 0) {
                            rescueCooldown--;
                        } else {
                            rescueCooldown = 5;
                            rescueAttempts++;
                            player.fallDistance = 0.0F;
                            BlockPos feet = player.blockPosition();
                            boolean serverChunk = bridge.hasChunk(player, feet);
                            boolean clientChunk = clientChunkUsable(mc, feet.getX() >> 4, feet.getZ() >> 4);
                            if (!serverChunk || !clientChunk) {
                                bridge.syncPlayer(player);
                            }

                            if (!serverChunk) {
                                bridge.requestChunk(player, feet);
                            }

                            boolean impatient = rescueAttempts > 60;
                            if (!serverChunk || !clientChunk && !impatient) {
                                if (rescueAttempts == 1 || rescueAttempts % 10 == 0) {
                                    LOG.debug(
                                            "chunk skip rescue: waiting for chunk {} {} (attempt {}, server {}, client {})",
                                            new Object[] {
                                                feet.getX() >> 4,
                                                feet.getZ() >> 4,
                                                rescueAttempts,
                                                serverChunk,
                                                clientChunk
                                            });
                                }
                            } else {
                                double estimate = surfaceEstimate(player, mc, bridge, feet);
                                if (Double.isNaN(estimate)
                                        && !isNether(mc)
                                        && bridge.landingSurface() != -2147483648
                                        && feet.getX() >> 4 == landingSurfaceChunkX
                                        && feet.getZ() >> 4 == landingSurfaceChunkZ) {
                                    estimate = bridge.landingSurface();
                                }

                                if (Double.isNaN(estimate)) {
                                    if (isStuckInSolid(player, mc)) {
                                        BlockState state = player.level().getBlockState(feet);
                                        VoxelShape shape = state.getCollisionShape(player.level(), feet);
                                        double top = feet.getY() + (shape.isEmpty() ? 1.0 : shape.max(Axis.Y));
                                        player.setPos(player.getX(), top + 0.15, player.getZ());
                                        player.setDeltaMovement(Vec3.ZERO);
                                        player.fallDistance = 0.0F;
                                        bridge.syncPlayer(player);
                                    }
                                } else {
                                    double surface = estimate;
                                    double margin = FxConfig.SPEC.isLoaded() ? FxConfig.SAFE_LANDING_MARGIN.get() : 1.0;
                                    double target = Math.max(surface + margin, mc.level.getMinY() + 1.0);
                                    boolean safeTarget = safeTeleportSpot(mc, player.getX(), target, player.getZ());
                                    boolean lifted = false;
                                    if (player.getY() < target && safeTarget) {
                                        lifted = true;
                                        player.setPos(player.getX(), target, player.getZ());
                                        player.setDeltaMovement(Vec3.ZERO);
                                        player.fallDistance = 0.0F;
                                        bridge.syncPlayer(player);
                                        LOG.debug(
                                                "chunk skip rescue: lifted onto the surface at y={} after {} attempts",
                                                String.format("%.1f", target),
                                                rescueAttempts);
                                    }

                                    settledY = player.getY();
                                    settleGrace = 40;
                                    rescuePending = false;
                                    forceLanding = false;
                                    if (lifted) {
                                        ElytraPhysics.endFlight(player, "landing rescue");
                                    }

                                    inhibitPackets = false;
                                }
                            }
                        }
                    }
                }
            }
        } else {
            rescuePending = false;
        }
    }

    private static void persistFlightRenderDistance(int value) {
        try {
            Files.writeString(RENDER_DISTANCE_FILE, Integer.toString(value));
        } catch (IOException error) {
            LOG.warn("could not write the render distance backup", error);
        }
    }

    private static void clearFlightRenderDistanceBackup() {
        try {
            Files.deleteIfExists(RENDER_DISTANCE_FILE);
        } catch (IOException error) {
            LOG.warn("could not delete the render distance backup", error);
        }
    }

    private static void syncRenderDistanceBackup(Minecraft mc) {
        if (FxConfig.SPEC.isLoaded() && mc.options != null) {
            int flightRd = FxConfig.FLIGHT_RENDER_DISTANCE.get();
            int current = playerRenderDistance > 0
                    ? playerRenderDistance
                    : (Integer) mc.options.renderDistance().get();
            if (current > flightRd) {
                try {
                    if (Files.exists(RENDER_DISTANCE_FILE)
                            && Integer.parseInt(Files.readString(RENDER_DISTANCE_FILE)
                                            .trim())
                                    == current) {
                        return;
                    }

                    Files.writeString(RENDER_DISTANCE_FILE, Integer.toString(current));
                } catch (IOException | RuntimeException error) {
                    LOG.warn("could not write the render distance backup", error);
                }
            }
        }
    }

    public static void onLevelUnload(Level level) {
        if (level.isClientSide()) {
            Minecraft mc = Minecraft.getInstance();
            if (savedRenderDistance >= 0 && mc.options != null) {
                int restored = savedRenderDistance;
                setClientRenderDistance(mc, restored, "collect (unload)");
                savedRenderDistance = -1;
                persistFlightRenderDistance(restored);
            }

            DhTuning.restoreAll();
        }
    }

    private static boolean flightShrinkTooLate() {
        return flightShrinkStartedMs > 0L && System.currentTimeMillis() - flightShrinkStartedMs > 3000L;
    }

    private static void abandonFlightShrink(String where) {
        if (!flightShrinkAbandoned) {
            flightShrinkAbandoned = true;
        }
    }

    private static void enforceFlightRenderDistance(Minecraft mc) {
        if (FxConfig.SPEC.isLoaded() && mc.options != null) {
            ServerBridge viewBridge = ServerBridge.current(mc);
            if (anchorViewGraceActive && !viewBridge.syncPending()) {
                anchorViewGraceActive = false;
                groundViewResyncTicks = Math.max(groundViewResyncTicks, 20);
            }

            boolean shared = otherPlayersOnline(viewBridge, mc.player);
            if (!shared) {
                sharedFlightView = false;
            }

            if (pilotViewActive && !shared && mc.player != null) {
                viewBridge.clearPilotViewDistance(mc.player);
                pilotViewActive = false;
                appliedViewDistance = -1;
            }

            if (shared) {
                viewBridge.clearViewDistanceOverride();
                if (savedRenderDistance >= 0 && !sharedFlightView) {
                    PilotChunkRadius.setSuppressIntegratedViewSync(false);
                    int restored = savedRenderDistance;
                    savedRenderDistance = -1;
                    playerRenderDistance = restored;
                    setClientRenderDistance(mc, restored, "restore for shared server");
                    persistFlightRenderDistance(restored);
                    return;
                }

                boolean sharedFlight =
                        inhibitPackets || savedRenderDistance >= 0 || pilotViewActive || anchorViewGraceActive;
                PilotChunkRadius.setSuppressIntegratedViewSync(sharedFlight);
                if (inhibitPackets && mc.player != null && !pilotViewActive) {
                    applyViewDistance(viewBridge, 2);
                }
            } else {
                PilotChunkRadius.setSuppressIntegratedViewSync(anchorViewGraceActive);
            }

            if (inhibitPackets) {
                inhibitStableOnTicks++;
                inhibitStableOffTicks = 0;
            } else {
                inhibitStableOffTicks++;
                inhibitStableOnTicks = 0;
            }

            if (!testShrinkClientRd()) {
                if (savedRenderDistance >= 0) {
                    int restored = savedRenderDistance;
                    setClientRenderDistance(mc, restored, "bisect restore");
                    savedRenderDistance = -1;
                    sharedFlightView = false;
                    persistFlightRenderDistance(restored);
                }
            } else {
                if (!inhibitPackets && savedRenderDistance < 0) {
                    syncRenderDistanceBackup(mc);
                }

                if (!distantHorizonsLoaded()) {
                    if (savedRenderDistance >= 0) {
                        int restored = savedRenderDistance;
                        setClientRenderDistance(mc, restored, "restore (no DH)");
                        savedRenderDistance = -1;
                        sharedFlightView = false;
                        persistFlightRenderDistance(restored);
                    }
                } else {
                    int flightRd = FxConfig.FLIGHT_RENDER_DISTANCE.get();
                    if (inhibitPackets && !surfaceTpPending) {
                        if (savedRenderDistance < 0) {
                            int playerRd = (Integer) mc.options.renderDistance().get();
                            if (playerRd <= flightRd) {
                                return;
                            }

                            savedRenderDistance = playerRd;
                            playerRenderDistance = playerRd;
                            sharedFlightView = shared;
                            persistFlightRenderDistance(playerRd);
                        }

                        if (!canShrinkClientFlightView()) {
                            return;
                        }

                        if (inhibitStableOnTicks < 20 && !surfaceTpPending) {
                            return;
                        }

                        if (flightShrinkAbandoned
                                || (Integer) mc.options.renderDistance().get() == flightRd) {
                            return;
                        }

                        if (flightShrinkTooLate()) {
                            abandonFlightShrink("client");
                            return;
                        }

                        if ((Integer) mc.options.renderDistance().get() != flightRd) {
                            setClientRenderDistance(mc, flightRd, "shrink for flight");
                        }
                    } else if (savedRenderDistance >= 0
                            && !surfaceTpPending
                            && (wantsTerrainLoad(mc, mc.player) || restoreViewAfterFlightReopen)) {
                        ServerBridge restoreBridge = ServerBridge.current(mc);
                        if (restoreBridge.syncPending()) {
                            if (handoffViewWaitTicks < 20) {
                                handoffViewWaitTicks++;
                                return;
                            }

                            anchorViewGraceActive = true;
                            PilotChunkRadius.setSuppressIntegratedViewSync(true);
                            handoffViewWaitTicks = 0;
                        } else {
                            handoffViewWaitTicks = 0;
                        }

                        int playerValue = savedRenderDistance;
                        playerRenderDistance = playerValue;
                        int target = playerValue;
                        setClientRenderDistance(mc, target, "restore after flight");
                        savedRenderDistance = -1;
                        sharedFlightView = false;
                        persistFlightRenderDistance(playerValue);
                    }
                }
            }
        }
    }

    private static void enforceGroundRenderDistance(Minecraft mc) {
        if (mc != null && mc.options != null && !inhibitPackets && savedRenderDistance < 0 && !anchorViewGraceActive) {
            if (distantHorizonsLoaded()) {
                ServerBridge bridge = ServerBridge.current(mc);
                if (bridge != null) {
                    reapplyViewDistance(bridge, groundViewDistance());
                }
            }
        }
    }

    private static boolean distantHorizonsLoaded() {
        return FabricLoader.getInstance().isModLoaded("distanthorizons");
    }

    private static void recoverFlightRenderDistance(Minecraft mc) {
        if (!renderDistanceRecovered && mc.options != null) {
            renderDistanceRecovered = true;

            try {
                if (!Files.exists(RENDER_DISTANCE_FILE)) {
                    return;
                }

                int value =
                        Integer.parseInt(Files.readString(RENDER_DISTANCE_FILE).trim());
                int flightRd = FxConfig.SPEC.isLoaded() ? FxConfig.FLIGHT_RENDER_DISTANCE.get() : 2;
                if (value <= flightRd) {
                    Files.deleteIfExists(RENDER_DISTANCE_FILE);
                    return;
                }

                if ((Integer) mc.options.renderDistance().get() <= flightRd) {
                    setClientRenderDistance(mc, value, "recover after unclean exit");
                }
            } catch (IOException | RuntimeException error) {
                LOG.warn("could not recover the render distance backup", error);
            }
        }
    }

    public static void onLoggingOut() {
        Minecraft mc = Minecraft.getInstance();
        if (savedRenderDistance >= 0 && mc.options != null) {
            int restored = savedRenderDistance;
            setClientRenderDistance(mc, restored, "collect (logout)");
            savedRenderDistance = -1;
            persistFlightRenderDistance(restored);
        }

        if (pilotViewActive) {
            ServerBridge.current(mc).clearPilotViewDistance(mc.player);
            pilotViewActive = false;
        }

        PilotChunkRadius.setSuppressIntegratedViewSync(false);
        sharedFlightView = false;
        DhTuning.restoreAll();
    }

    public static boolean probeInhibitPackets() {
        return inhibitPackets;
    }

    public static boolean isPositionStale() {
        return inhibitPackets;
    }

    private static void resetState() {
        skipWanted = false;
        serverSkipHold = 0;
        serverSlowTicks = 0;
        clientSlowTicks = 0;
        landingPushCooldown = 0;
        if (savedRenderDistance >= 0) {
            int restored = savedRenderDistance;
            Minecraft mc = Minecraft.getInstance();
            if (mc.options != null) {
                setClientRenderDistance(mc, restored, "reset state");
            }

            savedRenderDistance = -1;
            persistFlightRenderDistance(restored);
        }

        if (playerRenderDistance > 0) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.options != null && (Integer) mc.options.renderDistance().get() != playerRenderDistance) {
                setClientRenderDistance(mc, playerRenderDistance, "ground clamp released");
            }

            persistFlightRenderDistance(playerRenderDistance);
            playerRenderDistance = -1;
        }

        DhTuning.restoreOverdraw();
        DhTuning.restoreDitherFade();
        restoreAbandonedFlightView();
        appliedViewDistance = -1;
        catchUpCooldown = 0;
        hoverCatchUpRequested = false;
        surfaceTpPending = false;
        solidStuckTicks = 0;
        clearLowSpeedHold();
        flightShrinkStartedMs = 0L;
        flightShrinkAbandoned = false;
        surfaceTpStartTick = 0;
        surfaceTpLastRetick = 0;
        surfaceTpCancelCooldown = 0;
        surfaceTpAcked = false;
        inhibitStableOnTicks = 0;
        inhibitStableOffTicks = 0;
        preloadMarkValid = false;
        intentDescentTicks = 0;
        intentPullUpTicks = 0;
        intentCommitted = false;
        intentLastVy = 0.0;
        preloadActive = false;
        PRELOAD_TICKETED.clear();
        skipOnTicks = 0;
        skipOffTicks = 0;
        pressureTicks = 0;
        handoffViewWaitTicks = 0;
        anchorViewGraceActive = false;
        peerHoverSettling = false;
        peerHoverSettleTicks = 0;
        hostHoverAnchorTicks = 0;
        skipPhase = 0;
        surfaceTpNoLiftTicks = 0;
        surfaceTpFallbackUsed = false;
        lastKnownGroundValid = false;
        skipThisTick = false;
        wasSkipping = false;
        rescuePending = false;
        rescueCooldown = 0;
        rescueAttempts = 0;
        voidHold = false;
        voidStuckTicks = 0;
        voidEscapeTicks = 0;
        roofFloorGrace = 0;
        settledY = 0.0 / 0.0;
        settleGrace = 0;
        if (pilotViewActive) {
            ServerBridge.current(Minecraft.getInstance()).clearPilotViewDistance(Minecraft.getInstance().player);
            pilotViewActive = false;
        }

        PilotChunkRadius.setSuppressIntegratedViewSync(false);
        sharedFlightView = false;
        inhibitPackets = false;
        restoreViewAfterFlightReopen = false;
        viewCenterAlignTicks = 0;
        gateWasInhibited = false;
        burrowTicks = 0;
        forceLanding = false;
        reengageCooldown = 0;
        exitBelowThresholdTicks = 0;
        chunkPressureGraceTicks = 0;
        landingSyncDelay = 0;
        landingHoldActive = false;
        landingHoldTicks = 0;
        postLandingCountdown = 0;
        landingAnchorStarted = false;
        landingAnchorTicks = 0;
        groundViewResyncTicks = 0;
        shrinkSettleTicks = 0;
        terrainLoadGrace = 0;
        fallbackLoad = false;
        resetPreload();
        resetPrediction();
        landingSurfaceChunkX = -2147483648;
        landingSurfaceChunkZ = -2147483648;
    }

    private static boolean wantsTerrainLoad(Minecraft mc, LocalPlayer player) {
        if (fallbackLoad || hoverLoadPending || terrainLoadGrace > 0 || landingHoldActive) {
            return true;
        } else {
            return player != null && player.onGround() ? true : ElytraPhysics.isHoverActive();
        }
    }

    private static boolean hasPlayerPassengerDeep(Entity root) {
        if (root == null) {
            return false;
        }

        for (Entity passenger : root.getPassengers()) {
            if (passenger instanceof Player || hasPlayerPassengerDeep(passenger)) {
                return true;
            }
        }

        return false;
    }

    private static Class<?> findCarryOnManager() {
        try {
            return Class.forName(
                    "tschipp.carryon.common.carry.CarryOnDataManager", false, ChunkSkip.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError e) {
            // Expected when the optional mod is not installed.
            return null;
        }
    }

    private static boolean isCarryOnCarryingAnything(LocalPlayer player) {
        if (CARRY_ON_MANAGER == null) {
            return false;
        }

        try {
            Object data =
                    CARRY_ON_MANAGER.getMethod("getCarryData", Player.class).invoke(null, player);
            if (data != null) {
                return Boolean.TRUE.equals(
                        data.getClass().getMethod("isCarrying").invoke(data));
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            LOG.trace("carry on state unavailable: {}", error.toString());
        }

        return false;
    }

    public static boolean shouldSuppressMovement() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.player != null) {
            ServerBridge bridge = ServerBridge.current(mc);
            LocalPlayer player = mc.player;
            boolean suppress;
            if (!bridge.canReanchor()) {
                suppress = false;
            } else if (!inhibitPackets && !peerHoverSettling && !bridge.syncPending()) {
                suppress = skipWanted && player != null && player.isFallFlying();
            } else {
                suppress = true;
            }

            bridge.setBodyProtected(player, suppress && !ElytraPhysics.isHoverActive() && !surfaceTpPending);
            boolean carryingPlayer = hasPlayerPassengerDeep(player);
            if (!carryingPlayer) {
                try {
                    carryingPlayer = bridge.carriesPlayer(player);
                } catch (RuntimeException error) {
                    LOG.trace("carry check failed: {}", error.toString());
                }
            }

            boolean hasAnyPassenger = !player.getPassengers().isEmpty();
            boolean carryOnHolding = isCarryOnCarryingAnything(player);
            boolean carryFlightState = (carryingPlayer || hasAnyPassenger || carryOnHolding)
                    && (skipWanted
                            || inhibitPackets
                            || surfaceTpPending
                            || ElytraPhysics.isHoverActive()
                            || hoverCatchUpRequested);
            bridge.setBodyDamageProtected(player, carryFlightState);
            return suppress;
        } else {
            return false;
        }
    }

    public static void onHoverEntered(LocalPlayer player) {
        if (inSkipFlow()) {
            hoverCatchUpRequested = true;
        }

        if (player != null) {
            ServerBridge bridge = ServerBridge.current(Minecraft.getInstance());
            if (bridge != null) {
                bridge.setBodyProtected(player, false);
            }
        }
    }

    private static boolean inSkipFlow() {
        return skipWanted
                || skipThisTick
                || inhibitPackets
                || surfaceTpPending
                || rescuePending
                || landingHoldActive
                || voidHold;
    }

    public static boolean isSkipping() {
        return skipWanted || skipThisTick || rescuePending;
    }

    public static boolean isSurfaceTpPending() {
        return surfaceTpPending;
    }

    public static boolean isFallbackLoading() {
        return fallbackLoad && (landingHoldActive || terrainLoadGrace > 0 || postLandingPushTicks > 0);
    }

    public static boolean isRescuePending() {
        return rescuePending;
    }

    public static double threshold() {
        return threshold;
    }
}
