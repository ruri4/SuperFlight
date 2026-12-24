package one.ruri.superflight.engine.flight;

/** Drag and braking above the normal top speed, where air density falls off with altitude. */
public final class AirDrag {
    private AirDrag() {}

    /** Density relative to sea level. A thinning height of 0 keeps sea level air everywhere. */
    public static double density(double aboveSeaLevel, double thinningStart, double thinningBlocks, double minimum) {
        if (thinningBlocks <= 0.0) {
            return 1.0;
        }

        double height = aboveSeaLevel - thinningStart;
        return Math.max(minimum, Math.exp(-Math.max(0.0, height) / thinningBlocks));
    }

    /** Speed after one tick of drag, never below the normal top speed and never above the absolute limit. */
    public static double slowed(Airframe airframe, int stage, double speed, double multiplier, double density) {
        double top = airframe.normalTop(stage);
        if (speed <= top) {
            return speed;
        }

        double drag = airframe.dragCoefficient() * multiplier * density;
        // Dividing solves v' = -k*v^2 exactly, so one tick cannot overshoot at extreme speed.
        return Math.min(airframe.absoluteLimit(), Math.max(top, speed / (1.0 + drag * speed)));
    }

    public static double braked(double speed, double decay, double linear) {
        double speedBrake = Math.min(0.06, Math.max(0.0, speed) * 0.002);
        return Math.max(0.0, speed * (decay - speedBrake) - linear);
    }
}
