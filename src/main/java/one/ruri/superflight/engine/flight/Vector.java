package one.ruri.superflight.engine.flight;

/** Matches the operation order and rounding of the game's own vector, so results stay identical. */
public record Vector(double x, double y, double z) {
    public static final Vector ZERO = new Vector(0.0, 0.0, 0.0);
    private static final double NORMALIZE_MIN_LENGTH = 1.0E-5F;

    /** Horizontal unit vector for a yaw in degrees. */
    public static Vector heading(double yaw) {
        double radians = Math.toRadians(yaw);
        return new Vector(-Math.sin(radians), 0.0, Math.cos(radians));
    }

    public double lengthSquared() {
        return x * x + y * y + z * z;
    }

    public double length() {
        return Math.sqrt(lengthSquared());
    }

    public double horizontalLength() {
        return Math.sqrt(x * x + z * z);
    }

    public Vector plus(double dx, double dy, double dz) {
        return new Vector(x + dx, y + dy, z + dz);
    }

    public Vector plus(Vector other) {
        return plus(other.x, other.y, other.z);
    }

    public Vector scale(double factor) {
        return new Vector(x * factor, y * factor, z * factor);
    }

    public Vector towards(Vector target, double fraction) {
        return plus(target.plus(-x, -y, -z).scale(fraction));
    }

    public Vector normalized() {
        double length = length();
        return length < NORMALIZE_MIN_LENGTH ? ZERO : new Vector(x / length, y / length, z / length);
    }
}
