package one.ruri.superflight.client.flight;

import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.FxConfig;

/** Drag and braking above the normal top speed, where air density falls off with altitude. */
public final class CoastDrag {
    private static final double SPEED_EPSILON = 1.0E-4;

    private CoastDrag() {}

    /** Top speed without OVERDRIVE. Coasting ends here and the regular gear limits take over. */
    public static double normalTopSpeed() {
        int gear = Math.min(DabrBoost.getStage(), DabrBoost.STAGE2);
        return Math.max(DabrBoost.effectiveStageLimit(gear), DabrBoost.effectiveStageLimit(DabrBoost.STAGE2));
    }

    public static boolean isActive(double speed) {
        return !DabrBoost.isOverdriveBurning() && speed > normalTopSpeed() + SPEED_EPSILON;
    }

    /** Speed after one tick of drag, never pulled below the normal top speed and never above the absolute limit. */
    public static double slowedSpeed(LocalPlayer player, double speed) {
        double top = normalTopSpeed();
        if (speed <= top) {
            return speed;
        }

        double multiplier = FxConfig.SPEC.isLoaded() ? FxConfig.COAST_DRAG_MULTIPLIER.get() : 1.0;
        double drag = DabrBoost.dragCoefficient() * multiplier * airDensity(player);
        // Dividing solves v' = -k*v^2 exactly, so one tick cannot overshoot at extreme speed.
        return Math.min(DabrBoost.absoluteSpeedLimit(), Math.max(top, speed / (1.0 + drag * speed)));
    }

    public static boolean isBraking() {
        return FlightBinds.throttleDown() && Throttle.atZero();
    }

    public static double brakedSpeed(double speed) {
        double decay = FxConfig.SPEC.isLoaded() ? FxConfig.MANEUVER_BRAKE_DECAY.get() : 0.985;
        double linear = FxConfig.SPEC.isLoaded() ? FxConfig.MANEUVER_BRAKE_LINEAR.get() : 0.01;
        double speedBrake = Math.min(0.06, Math.max(0.0, speed) * 0.002);
        return Math.max(0.0, speed * (decay - speedBrake) - linear);
    }

    // 1.0 is sea level air.
    private static double airDensity(LocalPlayer player) {
        if (!FxConfig.SPEC.isLoaded()) {
            return 1.0;
        }

        double thinning = FxConfig.AIR_THINNING_BLOCKS.get();
        if (thinning <= 0.0) {
            return 1.0;
        }

        double height = player.getY() - player.level().getSeaLevel() - FxConfig.AIR_THINNING_START.get();
        return Math.max(FxConfig.AIR_MIN_DENSITY.get(), Math.exp(-Math.max(0.0, height) / thinning));
    }
}
