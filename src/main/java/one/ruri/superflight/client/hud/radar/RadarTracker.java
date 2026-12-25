package one.ruri.superflight.client.hud.radar;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.flight.state.FlightState;
import one.ruri.superflight.client.render.remote.RemoteFxCollector;
import one.ruri.superflight.client.render.remote.RemotePilots;
import one.ruri.superflight.config.client.RadarSettings;

public final class RadarTracker {
    public static final int GRID_RADIUS = 13;
    private static final int MIN_STEP = 16;
    private static final int MAX_STEP = 512;
    private static final float BASE_RANGE = 280.0F;
    private static final List<Blip> BLIPS = new ArrayList<>();
    private static final List<RemotePilots.RemoteFxState> REMOTE_FX = new ArrayList<>();
    private static final Set<UUID> SEEN_IDS = new HashSet<>();
    private static Level lastLevel;
    private static float displayRange = BASE_RANGE;
    private static boolean rangeInitialized;
    private static int cellStep = 32;
    private static boolean terrainSupported;

    private RadarTracker() {}

    public record Blip(double x, double y, double z, double vx, double vz, int stage, boolean flying, boolean remote) {}

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (!RadarSettings.ENABLE_RADAR.get() || mc.level == null || mc.player == null) {
            if (mc.level == null || mc.player == null) reset();
            return;
        }
        RadarTerrainCache.tickCounter++;
        if (mc.level != lastLevel) {
            lastLevel = mc.level;
            RadarTerrainCache.clearCache();
            RadarTerrainCache.scanRing = 0;
            RadarTerrainCache.scanIndex = 0;
        }
        terrainSupported = !mc.level.dimensionType().hasCeiling();
        updateRange(mc);
        if (RadarSettings.RADAR_TERRAIN.get() && terrainSupported) {
            RadarTerrainCache.sampleTerrain(mc, cellStep);
        }
        updateBlips(mc);
    }

    public static void reset() {
        RadarTerrainCache.clearCache();
        BLIPS.clear();
        REMOTE_FX.clear();
        SEEN_IDS.clear();
        lastLevel = null;
        displayRange = BASE_RANGE;
        rangeInitialized = false;
        cellStep = 32;
        terrainSupported = false;
        RadarTerrainCache.scanRing = 0;
        RadarTerrainCache.scanIndex = 0;
        RadarTerrainCache.tickCounter = 0L;
    }

    public static float displayRange() {
        return displayRange;
    }

    public static int cellStep() {
        return cellStep;
    }

    public static boolean terrainSupported() {
        return terrainSupported;
    }

    public static List<Blip> blips() {
        return BLIPS;
    }

    private static void updateRange(Minecraft mc) {
        double speed = mc.player.getDeltaMovement().length();
        int stage = FlightState.current().stage();
        double base;
        if (stage >= 3 || speed >= 60.0) {
            base = 3200.0;
        } else if (stage == 2 || speed >= 20.0) {
            base = lerpClamped(1200.0, 2600.0, speed, 17.0, 60.0);
        } else if (stage == 1 || speed >= 3.0) {
            base = lerpClamped(520.0, 1200.0, speed, 3.0, 17.0);
        } else {
            base = 280.0;
        }
        double target = Math.max(120.0, Math.min(6000.0, base * RadarSettings.RADAR_RANGE_SCALE.get()));
        if (!rangeInitialized) {
            displayRange = (float) target;
            rangeInitialized = true;
        } else {
            displayRange += (float) ((target - displayRange) * 0.12);
        }
        cellStep = chooseStep(displayRange);
    }

    private static double lerpClamped(double from, double to, double value, double min, double max) {
        double t = (value - min) / (max - min);
        if (t < 0.0) t = 0.0;
        if (t > 1.0) t = 1.0;
        return from + (to - from) * t;
    }

    private static int chooseStep(float range) {
        for (int step = MIN_STEP; step <= MAX_STEP; step <<= 1) {
            if ((double) step * (GRID_RADIUS - 1) >= range) return step;
        }
        return MAX_STEP;
    }

    private static void updateBlips(Minecraft mc) {
        BLIPS.clear();
        SEEN_IDS.clear();
        if (!RadarSettings.RADAR_BLIPS.get()) return;
        RemoteFxCollector.collectRemoteFx(REMOTE_FX, 0.05F);
        for (int i = 0; i < REMOTE_FX.size(); i++) {
            RemotePilots.RemoteFxState state = REMOTE_FX.get(i);
            if (state.playerId != null && state.playerId.equals(mc.player.getUUID())) continue;
            if (state.playerId != null) SEEN_IDS.add(state.playerId);
            BLIPS.add(new Blip(
                    state.x,
                    state.y,
                    state.z,
                    state.velX,
                    state.velZ,
                    state.stage,
                    (state.flags & 1) != 0 || state.speed > 4.0,
                    true));
        }
        for (AbstractClientPlayer other : mc.level.players()) {
            if (other == mc.player || other.isSpectator() || other.isRemoved() || SEEN_IDS.contains(other.getUUID())) {
                continue;
            }
            Vec3 velocity = other.getDeltaMovement();
            BLIPS.add(new Blip(
                    other.getX(),
                    other.getY(),
                    other.getZ(),
                    velocity.x * 20.0,
                    velocity.z * 20.0,
                    0,
                    other.isFallFlying(),
                    false));
        }
    }
}
