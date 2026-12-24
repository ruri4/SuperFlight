package one.ruri.superflight.engine.flight;

/** Temporary speed ceiling that slides down to the lower stage after a downshift. */
public final class DownshiftEnvelope {
    public static final double NONE = -1.0;

    private DownshiftEnvelope() {}

    public static double start(double speed, double target) {
        return speed > target + Airframe.SPEED_EPSILON ? speed : NONE;
    }

    public static double next(double envelope, double speed, double target, double deceleration) {
        double current = envelope > 0.0 ? envelope : start(speed, target);
        if (current <= 0.0) {
            return NONE;
        }

        double lowered = Math.max(target, current - deceleration);
        if (speed < lowered) {
            lowered = Math.max(target, speed);
        }

        return lowered <= target + Airframe.SPEED_EPSILON ? NONE : lowered;
    }
}
