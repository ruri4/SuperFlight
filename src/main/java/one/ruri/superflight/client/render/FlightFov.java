package one.ruri.superflight.client.render;

import net.minecraft.client.Minecraft;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.flight.FlightState;
import one.ruri.superflight.client.flight.StageSpeeds;
import org.slf4j.Logger;

/** Tracks flight FOV multiplier, overdrive release, and burnout fade state. */
public final class FlightFov {
    private static final Logger LOG = ModLog.forClass(FlightFov.class);
    static volatile float fovMultiplier = 1.0F;
    static volatile float fovMultiplierPrev = 1.0F;
    private static final int OD_FOV_TICKS = 100;
    private static final double OD_FOV_PEAK = 2.1;
    private static boolean wasBurningFov;
    private static float odFovFrom = 1.0F;
    static int fovReleaseTick = -1;
    private static float fovSpeed;
    static float fovReleaseFrom;
    static int fovGraceTicks;
    private static final int BURNOUT_FADE_TICKS = 100;
    private static int burnoutFadeTicks;

    private FlightFov() {}

    public static float getFovMultiplier() {
        return fovMultiplier;
    }

    public static float getFovMultiplierPrev() {
        return fovMultiplierPrev;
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

    private static double fovAtSpeed(double speed) {
        double start = FxSettings.cfgDouble(FxConfig.START_SPEED, 5.0);
        double pushTop = StageSpeeds.getStageCeiling(1);
        double maxTop = Math.max(pushTop + 0.05, StageSpeeds.getStageCeiling(2));
        double overTop = Math.max(maxTop + 0.05, StageSpeeds.getStageCeiling(3));
        if (speed <= start || pushTop <= start + 0.05) {
            return 1.0;
        } else if (speed < pushTop) {
            return FxSettings.lerp(
                    1.0, FxSettings.cfgDouble(FxConfig.PUSH_FOV, 1.45), (speed - start) / (pushTop - start));
        } else if (speed < maxTop) {
            return FxSettings.lerp(
                    FxSettings.cfgDouble(FxConfig.PUSH_FOV, 1.45),
                    FxSettings.cfgDouble(FxConfig.MAX_FOV, 1.75),
                    (speed - pushTop) / (maxTop - pushTop));
        } else {
            return speed < overTop
                    ? FxSettings.lerp(
                            FxSettings.cfgDouble(FxConfig.MAX_FOV, 1.75),
                            FxSettings.cfgDouble(FxConfig.OVERDRIVE_FOV, 2.42),
                            (speed - maxTop) / (overTop - maxTop))
                    : FxSettings.cfgDouble(FxConfig.OVERDRIVE_FOV, 2.42);
        }
    }

    private static double stageFov(int stage) {
        if (stage >= 3) {
            return FxSettings.cfgDouble(FxConfig.OVERDRIVE_FOV, 2.42);
        } else {
            return stage >= 2
                    ? FxSettings.cfgDouble(FxConfig.MAX_FOV, 1.75)
                    : FxSettings.cfgDouble(FxConfig.PUSH_FOV, 1.45);
        }
    }

    static void updateFov(boolean active, boolean overStart, float intensity, int stage, double speed) {
        FlightState flight = FlightState.current();
        fovMultiplierPrev = fovMultiplier;
        if (active) {
            fovSpeed = fovSpeed + (float) (speed - fovSpeed) * 0.35F;
        } else {
            fovSpeed = fovSpeed + (0.0F - fovSpeed) * 0.35F;
        }

        double fovSpeedValue = fovSpeed;
        float target = 1.0F;
        if (active && FxSettings.cfgBool(FxConfig.ENABLE_FOV, true)) {
            target = (float) fovAtSpeed(fovSpeedValue);
        }

        if (flight.overdrive().charging()) {
            int totalTicks = FlightState.Overdrive.COUNTDOWN_TICKS;
            float charge = 1.0F - Math.min(1.0F, (float) flight.overdrive().countdownTicksLeft() / totalTicks);
            target *= 1.0F - (float) FxSettings.cfgDouble(FxConfig.CHARGE_FOV_PULL, 0.45) * charge;
        }

        if (flight.overdrive().burning()) {
            int burn = Math.max(0, flight.overdrive().burnTicks());
            if (!wasBurningFov) {
                wasBurningFov = true;
                odFovFrom = fovMultiplier;
            }

            float progress = Math.min(1.0F, burn / 100.0F);
            float curve = progress;
            float peak = (float) Math.min(2.1, FxSettings.cfgDouble(FxConfig.OVERDRIVE_FOV, 2.1));
            target = odFovFrom + (peak - odFovFrom) * curve;
            fovMultiplierPrev = fovMultiplier;
            fovMultiplier = target;
            fovReleaseTick = -1;
        } else if (tickBurnoutFade()) {
            wasBurningFov = false;
            float p = burnoutFadeProgress();
            float peak = (float) Math.min(2.1, FxSettings.cfgDouble(FxConfig.OVERDRIVE_FOV, 2.1));
            float bonus = (float) FxSettings.cfgDouble(FxConfig.BURNOUT_FOV_BONUS, 0.06);
            target = peak + (target - peak) * (p * p) + bonus * (float) Math.sin(3.141592653589793 * p);
            fovMultiplierPrev = fovMultiplier;
            fovMultiplier = target;
            fovReleaseTick = -1;
        } else {
            if (wasBurningFov) {
                wasBurningFov = false;
            }

            int releaseTicks = FxSettings.cfgInt(FxConfig.FOV_RELEASE_TICKS, 24);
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
                if (FxSettings.cfgBool(FxConfig.ENABLE_DEBUG, false)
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
}
