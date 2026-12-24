package one.ruri.superflight.engine.flight;

/** Distance and acceleration for a dash to the world border. */
public final class BorderRun {
    public static final double STOP_MARGIN = 2000.0;
    public static final double LENGTH_MARGIN = 1.45;
    private static final double MIN_DISTANCE = 4000.0;
    private static final double PARALLEL = 1.0E-6;

    private BorderRun() {}

    public record Bounds(double minX, double maxX, double minZ, double maxZ) {}

    /** Blocks to the border along a yaw. */
    public static double distance(double x, double z, double yaw, Bounds bounds) {
        Vector heading = Vector.heading(yaw);
        return Math.min(
                axisDistance(x, heading.x(), bounds.minX(), bounds.maxX()),
                axisDistance(z, heading.z(), bounds.minZ(), bounds.maxZ()));
    }

    private static double axisDistance(double position, double direction, double min, double max) {
        if (direction > PARALLEL) {
            return (max - position) / direction;
        }

        return direction < -PARALLEL ? (min - position) / direction : Double.MAX_VALUE;
    }

    public static boolean longEnough(double distance) {
        return Double.isFinite(distance) && !(distance < MIN_DISTANCE);
    }

    /** Blocks per second squared needed to cover the run in time, 0 or less when the current speed is enough. */
    public static double acceleration(double length, double speedPerSecond, double seconds) {
        return 2.0 * (length * LENGTH_MARGIN - speedPerSecond * seconds) / (seconds * seconds);
    }
}
