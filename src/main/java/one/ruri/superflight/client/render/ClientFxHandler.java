package one.ruri.superflight.client.render;

import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.ModSounds;
import one.ruri.superflight.api.SuperflightApi;
import one.ruri.superflight.client.audio.WindLoopSound;
import one.ruri.superflight.client.flight.DabrBoost;
import one.ruri.superflight.client.flight.ElytraPhysics;
import one.ruri.superflight.client.flight.FlightState;
import one.ruri.superflight.client.flight.RealisticFlight;
import one.ruri.superflight.client.flight.SurvivalGate;
import one.ruri.superflight.client.world.ClientNetwork;
import one.ruri.superflight.config.ConfigSpec;
import one.ruri.superflight.network.ContrailNetwork;
import org.slf4j.Logger;

public class ClientFxHandler {
    private static boolean apiFlyingLast;
    private static int apiStageLast;
    private static int decelVapourDelay = -1;
    private static int decelVapourStep = -1;
    private static int lastStage;
    private static int transonicDelay = -1;
    private static int transonicStep = -1;
    private static final Logger LOG = ModLog.forClass(ClientFxHandler.class);
    private static final Random CLOUD_RANDOM = new Random();
    private static WindLoopSound flameRoar;
    private static volatile float fovMultiplier = 1.0F;
    private static volatile float fovMultiplierPrev = 1.0F;
    private static volatile float shakeAmplitude = 0.0F;
    private static final int OD_FOV_TICKS = 100;
    private static final double OD_FOV_PEAK = 2.1;
    private static final float OD_BUZZ_MULT = 2.2F;
    private static boolean wasBurningFov;
    private static float odFovFrom = 1.0F;
    private static volatile float shakePunch = 0.0F;
    private static volatile float odReleaseShake = 0.0F;
    private static int odReleaseShakeTicks;
    private static final int OD_RELEASE_SHAKE_TICKS = 60;
    private static final float OD_RELEASE_SHAKE_HIGH = 2.4F;
    private static final float OD_RELEASE_SHAKE_LOW = 0.45F;
    private static volatile float crossingPunch = 0.0F;
    private static volatile float shakeSpeed = 1.0F;
    private static volatile float intensityNow = 0.0F;
    private static volatile boolean overStartNow = false;
    private static volatile long boomTick = -1L;
    private static int fovReleaseTick = -1;
    private static float fovSpeed;
    private static float fovReleaseFrom;
    private static int lastStageForFov;
    private static int fovGraceTicks;
    private static WindLoopSound windSound;
    private static int windPitchVersion = -1;
    private static int windDelayTicks = 0;
    private static int lastTier = -1;
    private static int crossingSuppressTicks;
    private static double lastSpeed;
    private static boolean machArmed = true;
    private static long lastMachBoomTick = -9223372036854775808L;
    private static long lastPreFlashTick = -9223372036854775808L;
    private static final float IGNITION_CROSSING_GUARD = 0.5F;
    private static final double MACH_ONE = 17.15;
    private static final double FAST_WIND_RELEASE = 15.5;
    private static boolean fastWind;
    private static final int BURNOUT_FADE_TICKS = 100;
    private static int burnoutFadeTicks;

    public static float getChargeProgress() {
        FlightState flight = FlightState.current();
        if (!flight.overdrive().charging()) {
            return 0.0F;
        }

        int total = FlightState.Overdrive.COUNTDOWN_TICKS;
        int left = flight.overdrive().countdownTicksLeft();
        return Math.max(0.0F, Math.min(1.0F, 1.0F - (float) left / total));
    }

    public static float getFovMultiplier() {
        return fovMultiplier;
    }

    public static float getFovMultiplierPrev() {
        return fovMultiplierPrev;
    }

    public static float getShakeAmplitude() {
        return shakeAmplitude;
    }

    public static float getShakePunch() {
        return shakePunch;
    }

    public static float getOverdriveBuzz() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || FlightState.current().stage() != 3) {
            return 0.0F;
        } else {
            return !odShakeEnabled() ? 0.0F : 0.055F;
        }
    }

    public static float getOdReleaseShake() {
        return odReleaseShake;
    }

    public static boolean odShakeEnabled() {
        return FxConfig.SPEC.isLoaded() && cfgBool(FxConfig.OD_SHAKE, false);
    }

    public static float getCrossingPunch() {
        return crossingPunch;
    }

    public static float getShakeSpeed() {
        return shakeSpeed;
    }

    public static float getIntensity() {
        return intensityNow;
    }

    public static boolean isOverStart() {
        return overStartNow;
    }

    public static float getSecondsSinceBoom() {
        if (boomTick < 0L) {
            return -1.0F;
        }

        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? -1.0F : (float) (mc.level.getGameTime() - boomTick) / 20.0F;
    }

    public static void triggerBoom(int stage) {
        doBoom(stage);
    }

    public static void triggerBoostBoom() {
        doBoom(2);
    }

    static void startBurnoutFade() {
        burnoutFadeTicks = BURNOUT_FADE_TICKS;
    }

    static void cancelBurnoutFade() {
        burnoutFadeTicks = 0;
    }

    /** 0 right after an OVERDRIVE burnout, 1 once the fade is over. */
    static float burnoutFadeProgress() {
        return 1.0F - (float) burnoutFadeTicks / BURNOUT_FADE_TICKS;
    }

    private static boolean tickBurnoutFade() {
        if (burnoutFadeTicks > 0) {
            burnoutFadeTicks--;
        }

        return burnoutFadeTicks > 0;
    }

    public static void suppressMachCrossing(int ticks) {
        crossingSuppressTicks = Math.max(crossingSuppressTicks, ticks);
    }

    public static void adoptWindLoop(WindLoopSound loop) {
        windSound = loop;
    }

    private static float crossingBoomGain() {
        return (float) cfgDouble(FxConfig.CROSSING_BOOM_VOLUME, 1.0) * (float) cfgDouble(FxConfig.MASTER_VOLUME, 1.0);
    }

    private static void doBoom(int stage) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null) {
            if (stage < 3) {
                if (stage == 2) {
                    RawMeteorRenderer.triggerVapour(0.85F, 0.22F, 1.0F);
                }

                if (cfgBool(FxConfig.ENABLE_SONIC_BOOM, true) && cfgBool(FxConfig.ENABLE_SOUND, true)) {
                    float master = (float) cfgDouble(FxConfig.MASTER_VOLUME, 1.0);
                    if (stage >= 3) {
                        playBoom(
                                ModSounds.BOOM_STAGE3,
                                (float) cfgDouble(FxConfig.STAGE3_BOOM_VOLUME, 8.0) * master,
                                0.85F);
                    } else if (stage >= 2) {
                        playBoom(
                                ModSounds.BOOM_STAGE2,
                                (float) cfgDouble(FxConfig.BOOM_VOLUME_STAGE2, 6.0)
                                        * master
                                        * (float) cfgDouble(FxConfig.BOOST_BOOM_VOLUME, 1.0),
                                1.0F);
                        sendObserverCue(2);
                    } else {
                        playBoom(
                                ModSounds.BOOM_STAGE1,
                                (float) cfgDouble(FxConfig.BOOM_VOLUME_STAGE1, 2.0)
                                        * master
                                        * (float) cfgDouble(FxConfig.BOOST_BOOM_VOLUME, 1.0),
                                1.0F);
                        sendObserverCue(1);
                    }
                }

                boomTick = mc.level == null ? -1L : mc.level.getGameTime();
                if (stage >= 3) {
                    shakePunch = odShakeEnabled() ? (float) cfgDouble(FxConfig.PUNCH_STAGE3, 12.0) : 0.0F;
                } else if (stage >= 2) {
                    shakePunch = (float) cfgDouble(FxConfig.PUNCH_STAGE2, 5.0);
                } else {
                    shakePunch = (float) cfgDouble(FxConfig.PUNCH_STAGE1, 2.5);
                }

                if (stage == 1) {
                    RawMeteorRenderer.triggerVapour(0.75F, 0.2F, 0.75F);
                }

                if (stage >= 2) {
                    if (windSound != null) {
                        windSound.fadeOutQuick();
                        windSound = null;
                    }

                    windDelayTicks = stage >= 3
                            ? cfgInt(FxConfig.STAGE3_WIND_DELAY, 45)
                            : cfgInt(FxConfig.STAGE2_WIND_DELAY, 40);
                }
            }
        }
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
            if (lastStage == 3 && nowStage != 3 && decelVapourDelay < 0) {
                decelVapourDelay = 10;
                decelVapourStep = 0;
            }

            lastStage = nowStage;
            tickTransonic(Minecraft.getInstance(), tickPlayer);
            tickDecelVapour(tickPlayer);
        }

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        int stage = flight.stage();
        tickApiBridge(player, stage);
        tickCountdownClouds(mc, player);
        updateFlameRoar(mc);
        boolean active = player != null && mc.level != null && player.isFallFlying() && !mc.isPaused() && stage != 0;
        boolean fovActive = player != null
                && mc.level != null
                && !mc.isPaused()
                && ElytraPhysics.wearingUnit(player)
                && ElytraPhysics.flyingForEffects(player);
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
            fovGraceTicks = 10;
        } else if (fovGraceTicks > 0) {
            fovGraceTicks--;
        }

        double start = active ? stageStart(stage) : 0.0;
        double full = active ? Math.max(start + 0.05, stageFull(stage)) : 0.0;
        double span = full - start;
        float intensity = active && span > 0.0 ? (float) clamp01((speed - start) / span) : 0.0F;
        boolean overStart = active && speed >= start;
        boolean windy = active && speed >= cfgDouble(FxConfig.START_SPEED, 5.0);
        intensityNow = overStart ? intensity : 0.0F;
        overStartNow = overStart;
        int tier = !active ? 0 : (stage >= 2 ? 3 : (overStart ? 2 : 1));
        if (tier != lastTier && cfgBool(FxConfig.ENABLE_DEBUG, false)) {
            LOG.debug(
                    "tier {} stage {} speed={} intensity={}",
                    new Object[] {tier, stage, String.format("%.3f", speed), String.format("%.2f", intensity)});
            lastTier = tier;
        }

        if (lastStageForFov == 3 && stage != 3) {
            fovReleaseFrom = fovMultiplier;
            fovReleaseTick = 0;
        }

        lastStageForFov = stage;
        if (fovFrozen || !fovActive && fovGraceTicks > 0) {
            fovMultiplierPrev = fovMultiplier;
        } else {
            updateFov(fovActive, overStart, intensity, stage, fovActualSpeed);
        }

        updateShake(active, windy, intensity, stage, speed);
        updateSound(mc, windy, stage, speed);
        if (!RawShockwaveRenderer.available()) {
            RawShockwaveRenderer.warmUp();
        }

        detectMachCrossing(mc, player);
    }

    public static void onStage3Ignition() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null) {
            double bonus = odShakeEnabled() ? cfgDouble(FxConfig.BOOM_SHAKE_BONUS, 5.0) : 0.0;
            shakePunch = (float) (bonus * 2.4);
            odReleaseShakeTicks = 60;
            boomTick = mc.level == null ? -1L : mc.level.getGameTime();
        }
    }

    private static void detectMachCrossing(Minecraft mc, LocalPlayer player) {
        if (player != null && mc.level != null && player.isFallFlying()) {
            double speed = player.getDeltaMovement().length();
            double previous = lastSpeed;
            lastSpeed = speed;
            int stage = FlightState.current().stage();
            boolean inScope = stage == 1 || stage == 2;
            if (!SurvivalGate.supersonicAllowed()) {
                machArmed = true;
            } else {
                double machOne = 17.15;
                double releaseBelow = 15.5;
                if (speed < 15.5) {
                    machArmed = true;
                }

                long now = mc.level.getGameTime();
                if (crossingSuppressTicks > 0) {
                    crossingSuppressTicks--;
                    machArmed = false;
                    lastMachBoomTick = now;
                } else {
                    double machPre = 16.978499999999997;
                    if (inScope && machArmed && previous < 16.978499999999997 && speed >= 16.978499999999997) {
                        float sinceIgnition = getSecondsSinceBoom();
                        boolean quiet = sinceIgnition < 0.0F || sinceIgnition >= 0.5F;
                        boolean ready = lastPreFlashTick == -9223372036854775808L || now - lastPreFlashTick >= 60L;
                        if (quiet && ready) {
                            lastPreFlashTick = now;
                            machArmed = false;
                            lastMachBoomTick = now;
                            transonicStep = 1;
                            transonicDelay = 1;
                            RawMeteorRenderer.triggerVapour(0.4F, 0.15F, 0.52F);
                            crossingPunch =
                                    Math.max(crossingPunch, (float) (cfgDouble(FxConfig.PUNCH_CROSSING, 2.25) * 0.25));
                            LOG.debug("mach 0.99 pre-flash at {}", String.format("%.2f", speed));
                        }
                    }

                    if (inScope && machArmed && !(previous >= 17.15) && !(speed < 17.15)) {
                        float sinceBoom = getSecondsSinceBoom();
                        if (!(sinceBoom >= 0.0F) || !(sinceBoom < 0.5F)) {
                            if (lastMachBoomTick == -9223372036854775808L || now - lastMachBoomTick >= 60L) {
                                machArmed = false;
                                lastMachBoomTick = now;
                                Vec3 look = player.getLookAngle();
                                Vec3 origin =
                                        player.position().add(0.0, 0.35, 0.0).add(look.scale(2.5));
                                RawMeteorRenderer.triggerVapour(1.0F, 0.22F, 1.0F);
                                if (cfgBool(FxConfig.ENABLE_SOUND, true)) {
                                    playBoom(
                                            ModSounds.BOOM_CROSSING,
                                            (float) cfgDouble(FxConfig.BOOM_VOLUME_CROSSING, 2.2) * crossingBoomGain(),
                                            1.0F);
                                }

                                sendObserverCue(3);
                                crossingPunch =
                                        Math.max(crossingPunch, (float) cfgDouble(FxConfig.PUNCH_CROSSING, 2.25));
                                LOG.debug("cruise mach 1 crossing - boom cloud + camera hit");
                            }
                        }
                    }
                }
            }
        } else {
            machArmed = true;
        }
    }

    private static void tickTransonic(Minecraft mc, LocalPlayer player) {
        if (transonicDelay >= 0) {
            if (transonicDelay > 0) {
                transonicDelay--;
            } else if (transonicStep == 1) {
                RawMeteorRenderer.triggerVapour(0.4F, 0.15F, 0.52F);
                shakePunch = Math.max(shakePunch, (float) (cfgDouble(FxConfig.PUNCH_CROSSING, 2.25) * 0.25));
                transonicStep = 2;
                transonicDelay = 2;
            } else {
                RawMeteorRenderer.triggerVapour(1.0F, 0.22F, 1.0F);
                playBoom(ModSounds.BOOM_CROSSING, (float) cfgDouble(FxConfig.BOOM_VOLUME_CROSSING, 2.2), 1.0F);
                sendObserverCue(3);
                crossingPunch = Math.max(crossingPunch, (float) cfgDouble(FxConfig.PUNCH_CROSSING, 2.25));
                transonicStep = -1;
                transonicDelay = -1;
                LOG.debug("transonic sequence finished");
            }
        }
    }

    private static void tickDecelVapour(LocalPlayer player) {
        if (decelVapourDelay >= 0) {
            if (decelVapourDelay == 0) {
                float sizeMul = (float) cfgDouble(FxConfig.DECEL_CLOUD_SIZE, 1.0);
                float volMul = (float) cfgDouble(FxConfig.DECEL_CLOUD_VOLUME, 1.0);
                float base = (float) cfgDouble(FxConfig.BOOM_VOLUME_CROSSING, 2.2);
                if (decelVapourStep == 0) {
                    RawMeteorRenderer.triggerVapour(0.55F, 0.45F, 0.5F * sizeMul);
                    playBoom(ModSounds.BOOM_CROSSING, base * 0.3F * volMul, 0.78F);
                    decelVapourStep = 1;
                    decelVapourDelay = 2;
                } else {
                    RawMeteorRenderer.triggerVapour(0.4F, 0.35F, 0.3F * sizeMul);
                    playBoom(ModSounds.BOOM_CROSSING, base * 0.2F * volMul, 0.64F);
                    decelVapourDelay = -1;
                    decelVapourStep = -1;
                }
            } else {
                decelVapourDelay--;
            }
        }
    }

    private static void tickCountdownClouds(Minecraft mc, LocalPlayer player) {
        FlightState flight = FlightState.current();
        if (player != null && mc.level != null) {
            if (flight.overdrive().charging()) {
                if (flight.overdrive().countdownTicksLeft() <= 20) {
                    if (cfgBool(FxConfig.ENABLE_VAPOUR, true)) {
                        if (!(CLOUD_RANDOM.nextFloat() > 0.45F)) {
                            float size = 0.14F + CLOUD_RANDOM.nextFloat() * 0.2F;
                            RawMeteorRenderer.triggerVapourAround(0.55F, 0.26F, size, 1.7);
                        }
                    }
                }
            }
        }
    }

    private static void updateFlameRoar(Minecraft mc) {
        float ramp = RawMeteorRenderer.getStage3Ramp();
        boolean want = ramp > 0.02F && cfgBool(FxConfig.ENABLE_SOUND, true);
        if (!want) {
            if (flameRoar != null) {
                flameRoar.fadeOut();
                if (flameRoar.isStopped()) {
                    flameRoar = null;
                }
            }
        } else {
            if (flameRoar == null) {
                flameRoar = new WindLoopSound(ModSounds.FLAME_ROAR);
                EffectEditMode.playSound(mc.getSoundManager(), flameRoar);
                LOG.debug("flame roar started");
            }

            float roarGain =
                    (float) (cfgDouble(FxConfig.MASTER_VOLUME, 1.0) * cfgDouble(FxConfig.WIND_OD_VOLUME_MULT, 1.0));
            flameRoar.setTarget(0.3F * ramp * roarGain, 1.0F);
        }
    }

    private static double fovAtSpeed(double speed) {
        double start = cfgDouble(FxConfig.START_SPEED, 5.0);
        double pushTop = DabrBoost.getStageCeiling(1);
        double maxTop = Math.max(pushTop + 0.05, DabrBoost.getStageCeiling(2));
        double overTop = Math.max(maxTop + 0.05, DabrBoost.getStageCeiling(3));
        if (speed <= start || pushTop <= start + 0.05) {
            return 1.0;
        } else if (speed < pushTop) {
            return lerp(1.0, cfgDouble(FxConfig.PUSH_FOV, 1.45), (speed - start) / (pushTop - start));
        } else if (speed < maxTop) {
            return lerp(
                    cfgDouble(FxConfig.PUSH_FOV, 1.45),
                    cfgDouble(FxConfig.MAX_FOV, 1.75),
                    (speed - pushTop) / (maxTop - pushTop));
        } else {
            return speed < overTop
                    ? lerp(
                            cfgDouble(FxConfig.MAX_FOV, 1.75),
                            cfgDouble(FxConfig.OVERDRIVE_FOV, 2.42),
                            (speed - maxTop) / (overTop - maxTop))
                    : cfgDouble(FxConfig.OVERDRIVE_FOV, 2.42);
        }
    }

    private static double buzzAtSpeed(double speed) {
        double start = cfgDouble(FxConfig.START_SPEED, 5.0);
        double pushTop = DabrBoost.getStageCeiling(1);
        double maxTop = Math.max(pushTop + 0.05, DabrBoost.getStageCeiling(2));
        double overTop = Math.max(maxTop + 0.05, DabrBoost.getStageCeiling(3));
        if (speed <= start || pushTop <= start + 0.05) {
            return 0.0;
        } else if (speed < pushTop) {
            return lerp(0.0, cfgDouble(FxConfig.PUSH_BUZZ_DEG, 0.5), (speed - start) / (pushTop - start));
        } else if (speed < maxTop) {
            return lerp(
                    cfgDouble(FxConfig.PUSH_BUZZ_DEG, 0.5),
                    cfgDouble(FxConfig.MAX_BUZZ_DEG, 0.83),
                    (speed - pushTop) / (maxTop - pushTop));
        } else {
            return speed < overTop
                    ? lerp(
                            cfgDouble(FxConfig.MAX_BUZZ_DEG, 0.83),
                            cfgDouble(FxConfig.OVERDRIVE_BUZZ_DEG, 1.6),
                            (speed - maxTop) / (overTop - maxTop))
                    : cfgDouble(FxConfig.OVERDRIVE_BUZZ_DEG, 1.6);
        }
    }

    private static double lerp(double a, double b, double t) {
        double clamped = Math.max(0.0, Math.min(1.0, t));
        return a + (b - a) * clamped;
    }

    private static double stageFraction(int stage, double speed) {
        double start = stageStart(stage);
        double full = Math.max(start + 0.05, DabrBoost.getStageCeiling(stage));
        return clamp01((Math.min(speed, full) - start) / (full - start));
    }

    private static double stageFov(int stage) {
        if (stage >= 3) {
            return cfgDouble(FxConfig.OVERDRIVE_FOV, 2.42);
        } else {
            return stage >= 2 ? cfgDouble(FxConfig.MAX_FOV, 1.75) : cfgDouble(FxConfig.PUSH_FOV, 1.45);
        }
    }

    private static double stageBuzzDegrees(int stage) {
        if (stage >= 3) {
            return cfgDouble(FxConfig.OVERDRIVE_BUZZ_DEG, 1.6);
        } else {
            return stage >= 2 ? cfgDouble(FxConfig.MAX_BUZZ_DEG, 0.83) : cfgDouble(FxConfig.PUSH_BUZZ_DEG, 0.5);
        }
    }

    private static double stageBuzzFrequency(int stage) {
        if (stage >= 3) {
            return cfgDouble(FxConfig.OVERDRIVE_BUZZ_FREQ, 2.22);
        } else {
            return stage >= 2 ? cfgDouble(FxConfig.MAX_BUZZ_FREQ, 1.7) : cfgDouble(FxConfig.PUSH_BUZZ_FREQ, 1.7);
        }
    }

    private static void updateFov(boolean active, boolean overStart, float intensity, int stage, double speed) {
        FlightState flight = FlightState.current();
        fovMultiplierPrev = fovMultiplier;
        if (active) {
            fovSpeed = fovSpeed + (float) (speed - fovSpeed) * 0.35F;
        } else {
            fovSpeed = fovSpeed + (0.0F - fovSpeed) * 0.35F;
        }

        double fovSpeedValue = fovSpeed;
        float target = 1.0F;
        if (active && cfgBool(FxConfig.ENABLE_FOV, true)) {
            target = (float) fovAtSpeed(fovSpeedValue);
        }

        if (flight.overdrive().charging()) {
            int totalTicks = FlightState.Overdrive.COUNTDOWN_TICKS;
            float charge = 1.0F - Math.min(1.0F, (float) flight.overdrive().countdownTicksLeft() / totalTicks);
            target *= 1.0F - (float) cfgDouble(FxConfig.CHARGE_FOV_PULL, 0.45) * charge;
        }

        if (flight.overdrive().burning()) {
            int burn = Math.max(0, flight.overdrive().burnTicks());
            if (!wasBurningFov) {
                wasBurningFov = true;
                odFovFrom = fovMultiplier;
            }

            float progress = Math.min(1.0F, burn / 100.0F);
            float curve = progress;
            float peak = (float) Math.min(2.1, cfgDouble(FxConfig.OVERDRIVE_FOV, 2.1));
            target = odFovFrom + (peak - odFovFrom) * curve;
            fovMultiplierPrev = fovMultiplier;
            fovMultiplier = target;
            fovReleaseTick = -1;
        } else if (tickBurnoutFade()) {
            wasBurningFov = false;
            float p = burnoutFadeProgress();
            float peak = (float) Math.min(2.1, cfgDouble(FxConfig.OVERDRIVE_FOV, 2.1));
            float bonus = (float) cfgDouble(FxConfig.BURNOUT_FOV_BONUS, 0.06);
            target = peak + (target - peak) * (p * p) + bonus * (float) Math.sin(3.141592653589793 * p);
            fovMultiplierPrev = fovMultiplier;
            fovMultiplier = target;
            fovReleaseTick = -1;
        } else {
            if (wasBurningFov) {
                wasBurningFov = false;
            }

            int releaseTicks = cfgInt(FxConfig.FOV_RELEASE_TICKS, 24);
            if (fovReleaseTick >= 0) {
                if (releaseTicks <= 0) {
                    fovMultiplier = target;
                    fovReleaseTick = -1;
                } else {
                    fovReleaseTick++;
                    float t = Math.min(1.0F, (float) fovReleaseTick / releaseTicks);
                    float a = 1.0F - (1.0F - t) * (1.0F - t);
                    fovMultiplier = fovReleaseFrom + (target - fovReleaseFrom) * a;
                    if (a >= 1.0F) {
                        fovReleaseTick = -1;
                    }
                }
            } else {
                fovMultiplier = fovMultiplier + (target - fovMultiplier) * 0.22F;
                if (cfgBool(FxConfig.ENABLE_DEBUG, false)
                        && Minecraft.getInstance().level != null
                        && Minecraft.getInstance().level.getGameTime() % 20L == 0L) {
                    LOG.debug("fov: active={} stage={} speed={} target={} mult={}", new Object[] {
                        active,
                        stage,
                        String.format("%.2f", speed),
                        String.format("%.3f", target),
                        String.format("%.3f", fovMultiplier)
                    });
                }
            }
        }
    }

    private static void updateShake(boolean active, boolean overStart, float intensity, int stage, double speed) {
        float target = 0.0F;
        if (active && overStart && cfgBool(FxConfig.ENABLE_SHAKE, true)) {
            target = (float) buzzAtSpeed(speed);
            if (stage >= 3) {
                target = odShakeEnabled() ? target * 2.2F : 0.0F;
            }
        }

        target += shakePunch;
        shakePunch *= 0.86F;
        if (shakePunch < 0.01F) {
            shakePunch = 0.0F;
        }

        if (odReleaseShakeTicks > 0) {
            odReleaseShakeTicks--;
            float settle = odReleaseShakeTicks / 60.0F;
            float eased = (float) Math.sqrt(1.0F - settle);
            odReleaseShake = 2.4F + -1.95F * eased;
        } else if (stage >= 3) {
            odReleaseShake = 0.45F;
        } else {
            odReleaseShake = 0.0F;
        }

        crossingPunch *= 0.72F;
        if (crossingPunch < 0.01F) {
            crossingPunch = 0.0F;
        }

        shakeAmplitude = shakeAmplitude + (target - shakeAmplitude) * 0.35F;
        float wanted = (float) stageBuzzFrequency(stage);
        shakeSpeed = shakeSpeed + (wanted - shakeSpeed) * 0.3F;
    }

    private static void updateSound(Minecraft mc, boolean windy, int stage, double speed) {
        if (stage >= 3) {
            windDelayTicks = 0;
            if (windSound != null) {
                windSound.fadeOutQuick();
                windSound = null;
            }
        } else if (windDelayTicks > 0) {
            windDelayTicks--;
            if (windSound != null) {
                windSound.fadeOutQuick();
                windSound = null;
            }
        } else {
            if (windy && cfgBool(FxConfig.ENABLE_SOUND, true)) {
                int tier = windTier(speed);
                float intensity = (float) stageFraction(tier, speed);
                float minVolume = (float) cfgDouble(FxConfig.WIND_MIN_VOLUME, 0.75);
                float maxVolume = (float) cfgDouble(FxConfig.WIND_MAX_VOLUME, 1.8);
                float volume = minVolume + (maxVolume - minVolume) * intensity;
                volume *= (float) cfgDouble(FxConfig.MASTER_VOLUME, 1.0);
                float pitch = 0.95F + 0.25F * intensity;
                if (tier >= 2) {
                    volume *= 0.7F
                            * (float) cfgDouble(FxConfig.STAGE2_WIND_VOLUME, 0.75)
                            * (float) cfgDouble(FxConfig.WIND_MAX_VOLUME_MULT, 1.0);
                    pitch += (float) cfgDouble(FxConfig.STAGE2_WIND_PITCH, 0.35);
                    double mach = speed / DabrBoost.mach1Speed();
                    double topMach = Math.max(1.05, DabrBoost.getStageCeiling(2) / DabrBoost.mach1Speed());
                    double ramp = clamp01((mach - 1.0) / (topMach - 1.0));
                    ramp = ramp * ramp * (3.0 - 2.0 * ramp);
                    volume *= (float) (1.0 + cfgDouble(FxConfig.STAGE2_WIND_CURVE, 1.0) * ramp);
                } else {
                    volume *= (float) cfgDouble(FxConfig.WIND_PUSH_VOLUME, 1.0);
                }

                SoundEvent desired = tier >= 2 ? ModSounds.WIND_STAGE2 : ModSounds.WIND_STAGE1;
                if (windSound != null && !windSound.matches(desired)) {
                    windSound.fadeOut();
                    windSound = null;
                }

                if (windSound == null) {
                    windSound = new WindLoopSound(desired);
                    mc.getSoundManager().play(windSound);
                    LOG.debug("wind loop started (stage {}, event {})", stage, desired.location());
                }

                windSound.setTarget(volume, pitch);
            } else if (windSound != null) {
                windSound.fadeOut();
                if (windSound.isStopped()) {
                    windSound = null;
                }
            }
        }
    }

    // Separate enter and release speeds keep the loops from flickering around Mach 1.
    private static int windTier(double speed) {
        fastWind = speed >= (fastWind ? FAST_WIND_RELEASE : MACH_ONE);
        return fastWind ? 2 : 1;
    }

    public static void playCooldownReady() {
        playBoom(
                ModSounds.COOLDOWN_READY,
                (float) cfgDouble(FxConfig.VOLUME_COOLDOWN, 0.95) * (float) cfgDouble(FxConfig.COOLDOWN_VOLUME, 1.0),
                1.0F);
    }

    private static void sendSonicBoomToOthers(LocalPlayer player, double speed) {
        Minecraft mc = Minecraft.getInstance();
        if (player != null
                && mc.getConnection() != null
                && mc.getConnection().getOnlinePlayers().size() > 1) {
            if (cfgBool(FxConfig.ENABLE_SOUND, true)) {
                try {
                    ClientNetwork.sendToServer(new ContrailNetwork.C2SSonicBoom(
                            player.getX(), player.getY() + 0.35, player.getZ(), (float) speed));
                } catch (RuntimeException error) {
                    LOG.debug("sonic boom broadcast failed: {}", error.toString());
                }
            }
        }
    }

    private static void sendObserverCue(int kind) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null
                && mc.getConnection() != null
                && mc.getConnection().getOnlinePlayers().size() > 1) {
            if (cfgBool(FxConfig.ENABLE_SOUND, true)) {
                try {
                    ClientNetwork.sendToServer(new ContrailNetwork.C2SAudioCue(
                            kind, mc.player.getX(), mc.player.getY() + 0.35, mc.player.getZ()));
                } catch (RuntimeException error) {
                    LOG.debug("observer cue broadcast failed: {}", error.toString());
                }
            }
        }
    }

    private static void playBoom(SoundEvent event, float volume, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            if (cfgBool(FxConfig.ENABLE_SOUND, true)) {
                SimpleSoundInstance instance = new SimpleSoundInstance(
                        event.location(),
                        SoundSource.PLAYERS,
                        volume,
                        pitch,
                        RandomSource.create(),
                        false,
                        0,
                        Attenuation.NONE,
                        0.0,
                        0.0,
                        0.0,
                        true);
                mc.getSoundManager().play(instance);
            }
        }
    }

    private static double stageStart(int stage) {
        return stage >= 2 ? cfgDouble(FxConfig.STAGE2_MIN, 10.0) : cfgDouble(FxConfig.START_SPEED, 5.0);
    }

    private static double stageFull(int stage) {
        return DabrBoost.getStageCeiling(stage);
    }

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    private static boolean cfgBool(ConfigSpec.BooleanValue value, boolean fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get() : fallback;
    }

    private static double cfgDouble(ConfigSpec.DoubleValue value, double fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get() : fallback;
    }

    private static int cfgInt(ConfigSpec.IntValue value, int fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get() : fallback;
    }
}
