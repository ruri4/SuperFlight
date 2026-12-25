package one.ruri.superflight.client.flight.boost;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.flight.FlightTuning;
import one.ruri.superflight.client.flight.route.BorderDash;
import one.ruri.superflight.config.client.Stage3Settings;
import one.ruri.superflight.engine.flight.Airframe;

/** Computes per-stage speed limits, ceilings, accelerations, and hard speed clamping. */
public final class StageSpeeds {
    private StageSpeeds() {}

    public static double mach1Speed() {
        return Airframe.MACH_ONE;
    }

    public static double overdriveArmSpeed() {
        double ratio = Stage3Settings.OVERDRIVE_ARM_RATIO.get();
        return getStageCeiling(2) * ratio;
    }

    /** Speed nothing may exceed, OVERDRIVE included. Infinite when the limit is off. */
    public static double absoluteSpeedLimit() {
        return FlightTuning.airframe().absoluteLimit();
    }

    public static double effectiveStageLimit(int currentStage) {
        return FlightTuning.airframe().limit(currentStage);
    }

    public static double effectiveHardLimit(double stageCap) {
        return Math.min(absoluteSpeedLimit(), stageCap);
    }

    static void clampAbsoluteSpeed(LocalPlayer player) {
        if (player != null && player.isFallFlying()) {
            Vec3 motion = player.getDeltaMovement();
            double speed = motion.length();
            if (!Double.isFinite(speed)) {
                player.setDeltaMovement(Vec3.ZERO);
            } else if (DabrBoost.stage == 3) {
                double odCap = stage3Cap();
                if (odCap > 0.0 && speed > odCap && speed > 0.05) {
                    player.setDeltaMovement(motion.scale(odCap / speed));
                }
            } else {
                double limit = CoastDrag.isActive(speed)
                        ? absoluteSpeedLimit()
                        : effectiveHardLimit(DownshiftCeiling.activeEnvelopeCeiling(DabrBoost.stage));
                if (speed > limit && speed > 0.05) {
                    player.setDeltaMovement(motion.scale(limit / speed));
                }
            }
        }
    }

    public static double cruiseAccel() {
        return FlightTuning.airframe().cruiseAcceleration();
    }

    public static double cruiseMax() {
        return FlightTuning.airframe().ceiling(DabrBoost.OFF);
    }

    private static double stageMin(int s) {
        return FlightTuning.airframe().minimumSpeed(s);
    }

    public static double gearFade(int s, double speed) {
        return FlightTuning.airframe().gearFade(s, speed);
    }

    public static boolean belowGearMinimum(double speed) {
        return (DabrBoost.stage == 1 || DabrBoost.stage == 2) && speed < stageMin(DabrBoost.stage);
    }

    public static double getStageCeiling(int s) {
        return FlightTuning.airframe().stageCeiling(s);
    }

    public static double thrustAccelPerTickSq(int s) {
        return FlightTuning.airframe().acceleration(s);
    }

    /** OVERDRIVE speed cap with the absolute limit applied, 0 when neither is set. A border dash only has the absolute limit. */
    public static double stage3Cap() {
        return FlightTuning.airframe().overdriveCap(BorderDash.isActive());
    }

    static double stageMax(int s) {
        return FlightTuning.airframe().topSpeed(s);
    }

    public static double overdriveAccelPerTick() {
        double dash = BorderDash.accelOverride();
        if (dash > 0.0) {
            return dash;
        }

        return Airframe.perTick(Stage3Settings.STAGE3_ACCEL_KMH_PER_SEC.get())
                * FlightTuning.airframe().accelMultiplier();
    }
}
