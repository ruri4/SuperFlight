package one.ruri.superflight.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.api.SuperflightApi;
import one.ruri.superflight.client.flight.attitude.RealisticFlight;
import one.ruri.superflight.client.flight.elytra.ElytraFlightControl;
import one.ruri.superflight.client.flight.elytra.ElytraPhysics;
import one.ruri.superflight.client.flight.state.FlightState;
import one.ruri.superflight.client.render.meteor.RawShockwaveRenderer;
import one.ruri.superflight.config.client.GeneralSettings;
import one.ruri.superflight.config.client.SpeedSettings;
import org.slf4j.Logger;

public class ClientFxHandler {
    private static boolean apiFlyingLast;
    private static int apiStageLast;
    private static int lastStage;
    private static final Logger LOG = ModLog.forClass(ClientFxHandler.class);
    private static volatile float intensityNow = 0.0F;
    private static volatile boolean overStartNow = false;
    private static int lastStageForFov;
    private static int lastTier = -1;

    public static float getChargeProgress() {
        FlightState flight = FlightState.current();
        if (!flight.overdrive().charging()) {
            return 0.0F;
        }

        int total = FlightState.Overdrive.COUNTDOWN_TICKS;
        int left = flight.overdrive().countdownTicksLeft();
        return Math.max(0.0F, Math.min(1.0F, 1.0F - (float) left / total));
    }

    public static float getIntensity() {
        return intensityNow;
    }

    public static boolean isOverStart() {
        return overStartNow;
    }

    private static void tickApiBridge(LocalPlayer player, int stage) {
        boolean flying = player != null && RealisticFlight.isRealisticFlying(player);
        if (flying != apiFlyingLast) {
            apiFlyingLast = flying;
            if (player != null) {
                if (flying) {
                    SuperflightApi.notifyFlightStart(player);
                } else {
                    SuperflightApi.notifyFlightStop(player);
                }
            }
        }

        if (stage != apiStageLast) {
            apiStageLast = stage;
            if (player != null) {
                SuperflightApi.notifyStageChange(player, stage);
            }
        }
    }

    public static void onClientTick() {
        FlightState flight = FlightState.current();
        if (Minecraft.getInstance().player != null) {
            LocalPlayer tickPlayer = Minecraft.getInstance().player;
            int nowStage = flight.stage();
            if (lastStage == 3 && nowStage != 3 && MachCrossing.decelVapourDelay < 0) {
                MachCrossing.decelVapourDelay = 10;
                MachCrossing.decelVapourStep = 0;
            }

            lastStage = nowStage;
            MachCrossing.tickTransonic(Minecraft.getInstance(), tickPlayer);
            MachCrossing.tickDecelVapour(tickPlayer);
        }

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        int stage = flight.stage();
        tickApiBridge(player, stage);
        MachCrossing.tickCountdownClouds(mc, player);
        FlightWind.updateFlameRoar(mc);
        boolean active = player != null && mc.level != null && player.isFallFlying() && !mc.isPaused() && stage != 0;
        boolean fovActive = player != null
                && mc.level != null
                && !mc.isPaused()
                && ElytraPhysics.wearingUnit(player)
                && ElytraFlightControl.flyingForEffects(player);
        double speed = 0.0;
        if (active && player != null) {
            Vec3 motion = player.getDeltaMovement();
            speed = motion.length();
        }

        double fovActualSpeed = 0.0;
        if (fovActive && player != null) {
            fovActualSpeed = player.getDeltaMovement().length();
        }

        boolean fovFrozen = mc.isPaused();
        if (fovActive) {
            FlightFov.fovGraceTicks = 10;
        } else if (FlightFov.fovGraceTicks > 0) {
            FlightFov.fovGraceTicks--;
        }

        double start = active ? StageRamp.start(stage) : 0.0;
        double full = active ? Math.max(start + 0.05, StageRamp.full(stage)) : 0.0;
        double span = full - start;
        float intensity = active && span > 0.0 ? (float) StageRamp.clamp01((speed - start) / span) : 0.0F;
        boolean overStart = active && speed >= start;
        boolean windy = active && speed >= SpeedSettings.START_SPEED.get();
        intensityNow = overStart ? intensity : 0.0F;
        overStartNow = overStart;
        int tier = !active ? 0 : (stage >= 2 ? 3 : (overStart ? 2 : 1));
        if (tier != lastTier && GeneralSettings.ENABLE_DEBUG.get()) {
            LOG.debug(
                    "tier {} stage {} speed={} intensity={}",
                    new Object[] {tier, stage, String.format("%.3f", speed), String.format("%.2f", intensity)});
            lastTier = tier;
        }

        if (lastStageForFov == 3 && stage != 3) {
            FlightFov.fovReleaseFrom = FlightFov.fovMultiplier;
            FlightFov.fovReleaseTick = 0;
        }

        lastStageForFov = stage;
        if (fovFrozen || !fovActive && FlightFov.fovGraceTicks > 0) {
            FlightFov.fovMultiplierPrev = FlightFov.fovMultiplier;
        } else {
            FlightFov.updateFov(fovActive, overStart, intensity, stage, fovActualSpeed);
        }

        FlightShake.updateShake(active, windy, intensity, stage, speed);
        FlightWind.updateSound(mc, windy, stage, speed);
        if (!RawShockwaveRenderer.available()) {
            RawShockwaveRenderer.warmUp();
        }

        MachCrossing.detectMachCrossing(mc, player);
    }
}
