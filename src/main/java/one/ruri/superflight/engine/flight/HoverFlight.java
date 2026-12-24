package one.ruri.superflight.engine.flight;

/** Hover movement, steered by yaw only. */
public final class HoverFlight {
    private static final double WATER_SPEED = 0.5555555555555556;
    private static final double LAVA_SPEED = 0.4166666666666667;
    private static final double INERTIA = 0.18;
    private static final double VERTICAL_BRAKE = 0.35;
    private static final double VERTICAL_REST = 0.005;
    private static final double REST_SPEED_SQUARED = 1.0E-6;

    private HoverFlight() {}

    /** Each axis is -1, 0 or 1. Strafe is positive to the left. */
    public record Keys(double forward, double strafe, double vertical) {}

    public static double speed(double base, double sprintMultiplier, boolean sprinting, boolean water, boolean lava) {
        double speed = sprinting && !water && !lava ? base * sprintMultiplier : base;
        speed = water ? Math.min(speed, WATER_SPEED) : speed;
        return lava ? Math.min(speed, LAVA_SPEED) : speed;
    }

    public static Vector advance(Vector current, Keys keys, double yaw, double speed) {
        Vector target = target(keys, yaw, speed);
        double vertical =
                keys.vertical() == 0.0 ? coastVertical(current.y(), speed) : approach(current.y(), target.y());
        Vector next = new Vector(approach(current.x(), target.x()), vertical, approach(current.z(), target.z()));
        if (current.length() <= speed && next.lengthSquared() > speed * speed) {
            next = next.normalized().scale(speed);
        }

        return next.lengthSquared() < REST_SPEED_SQUARED ? Vector.ZERO : next;
    }

    private static Vector target(Keys keys, double yaw, double speed) {
        double radians = Math.toRadians(yaw);
        double sin = Math.sin(radians);
        double cos = Math.cos(radians);
        Vector target = new Vector(
                (keys.strafe() * cos - keys.forward() * sin) * speed,
                keys.vertical() * speed,
                (keys.forward() * cos + keys.strafe() * sin) * speed);
        return target.lengthSquared() > speed * speed ? target.normalized().scale(speed) : target;
    }

    private static double approach(double current, double target) {
        return current + INERTIA * (target - current);
    }

    /** Capped at hover speed so entering hover from a steep dive still stops short. */
    private static double coastVertical(double current, double speed) {
        double next = Math.clamp(current, -speed, speed) * (1.0 - VERTICAL_BRAKE);
        return Math.abs(next) < VERTICAL_REST ? 0.0 : next;
    }
}
