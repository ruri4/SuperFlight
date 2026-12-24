package one.ruri.superflight.engine.flight;

/** Throttle lever, speed hold and autopilot course hold. */
public final class FlightHold {
    private static final double THROTTLE_RISE = 1.0 / 7.0;
    private static final double THROTTLE_FALL = 1.0 / 12.0;
    private static final double OVERSHOOT_DECAY = 0.25;
    private static final double ALTITUDE_GAIN = 0.14;
    private static final double CLIMB_DAMPING = 0.5;
    private static final double MAX_CLIMB = 1.4;

    private FlightHold() {}

    public static double throttle(double value, boolean up, double nudge) {
        double moved = up ? Math.min(1.0, value + THROTTLE_RISE) : Math.max(0.0, value - THROTTLE_FALL);
        return nudge == 0.0 ? moved : Math.max(0.0, Math.min(1.0, moved + nudge));
    }

    /** OVERDRIVE closes the lever five times faster than letting go. */
    public static double throttleDuringOverdrive(double value) {
        return Math.max(0.0, value - THROTTLE_FALL * 5.0);
    }

    public static double speed(double speed, double target, double acceleration, double gearFade) {
        return speed < target
                ? Math.min(target, speed + acceleration * gearFade)
                : Math.max(target, speed - acceleration * OVERSHOOT_DECAY);
    }

    /** Keeps the horizontal speed on the given yaw and climbs or sinks towards the target altitude. */
    public static Vector course(Vector velocity, double yaw, double altitudeError) {
        double horizontal = velocity.horizontalLength();
        Vector heading = Vector.heading(yaw);
        double climb = ALTITUDE_GAIN * altitudeError - CLIMB_DAMPING * velocity.y();
        return new Vector(
                heading.x() * horizontal, Math.max(-MAX_CLIMB, Math.min(MAX_CLIMB, climb)), heading.z() * horizontal);
    }
}
