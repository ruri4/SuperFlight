package one.ruri.superflight.client.render;

import net.minecraft.client.Minecraft;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.flight.FlightState;
import one.ruri.superflight.client.flight.StageSpeeds;

/** Computes camera shake amplitude, buzz, crossing punch, and overdrive release shake. */
public final class FlightShake {
    private static volatile float shakeAmplitude = 0.0F;
    private static final float OD_BUZZ_MULT = 2.2F;
    static volatile float shakePunch = 0.0F;
    private static volatile float odReleaseShake = 0.0F;
    static int odReleaseShakeTicks;
    private static final int OD_RELEASE_SHAKE_TICKS = 60;
    private static final float OD_RELEASE_SHAKE_HIGH = 2.4F;
    private static final float OD_RELEASE_SHAKE_LOW = 0.45F;
    static volatile float crossingPunch = 0.0F;
    private static volatile float shakeSpeed = 1.0F;

    private FlightShake() {}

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
        return FxConfig.SPEC.isLoaded() && FxSettings.cfgBool(FxConfig.OD_SHAKE, false);
    }

    public static float getCrossingPunch() {
        return crossingPunch;
    }

    public static float getShakeSpeed() {
        return shakeSpeed;
    }

    private static double buzzAtSpeed(double speed) {
        double start = FxSettings.cfgDouble(FxConfig.START_SPEED, 5.0);
        double pushTop = StageSpeeds.getStageCeiling(1);
        double maxTop = Math.max(pushTop + 0.05, StageSpeeds.getStageCeiling(2));
        double overTop = Math.max(maxTop + 0.05, StageSpeeds.getStageCeiling(3));
        if (speed <= start || pushTop <= start + 0.05) {
            return 0.0;
        } else if (speed < pushTop) {
            return FxSettings.lerp(
                    0.0, FxSettings.cfgDouble(FxConfig.PUSH_BUZZ_DEG, 0.5), (speed - start) / (pushTop - start));
        } else if (speed < maxTop) {
            return FxSettings.lerp(
                    FxSettings.cfgDouble(FxConfig.PUSH_BUZZ_DEG, 0.5),
                    FxSettings.cfgDouble(FxConfig.MAX_BUZZ_DEG, 0.83),
                    (speed - pushTop) / (maxTop - pushTop));
        } else {
            return speed < overTop
                    ? FxSettings.lerp(
                            FxSettings.cfgDouble(FxConfig.MAX_BUZZ_DEG, 0.83),
                            FxSettings.cfgDouble(FxConfig.OVERDRIVE_BUZZ_DEG, 1.6),
                            (speed - maxTop) / (overTop - maxTop))
                    : FxSettings.cfgDouble(FxConfig.OVERDRIVE_BUZZ_DEG, 1.6);
        }
    }

    private static double stageBuzzDegrees(int stage) {
        if (stage >= 3) {
            return FxSettings.cfgDouble(FxConfig.OVERDRIVE_BUZZ_DEG, 1.6);
        } else {
            return stage >= 2
                    ? FxSettings.cfgDouble(FxConfig.MAX_BUZZ_DEG, 0.83)
                    : FxSettings.cfgDouble(FxConfig.PUSH_BUZZ_DEG, 0.5);
        }
    }

    private static double stageBuzzFrequency(int stage) {
        if (stage >= 3) {
            return FxSettings.cfgDouble(FxConfig.OVERDRIVE_BUZZ_FREQ, 2.22);
        } else {
            return stage >= 2
                    ? FxSettings.cfgDouble(FxConfig.MAX_BUZZ_FREQ, 1.7)
                    : FxSettings.cfgDouble(FxConfig.PUSH_BUZZ_FREQ, 1.7);
        }
    }

    static void updateShake(boolean active, boolean overStart, float intensity, int stage, double speed) {
        float target = 0.0F;
        if (active && overStart && FxSettings.cfgBool(FxConfig.ENABLE_SHAKE, true)) {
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
}
