package one.ruri.superflight.engine.flight;

/** Turns raw pitch and roll input into stick deflection and body rates. */
public final class StickResponse {
    private StickResponse() {}

    public record Shape(
            float rollDeadzone,
            float pitchDeadzone,
            float sensitivity,
            float rollSensitivity,
            float curve,
            float crossBand,
            float crossMute,
            boolean axisExclusive) {}

    public record Deflection(float roll, float pitch) {}

    public static Deflection target(float roll, float pitch, Shape shape) {
        float rollTravel = deadzone(roll, shape.rollDeadzone()) * shape.sensitivity() * shape.rollSensitivity();
        float pitchTravel = deadzone(pitch, shape.pitchDeadzone()) * shape.sensitivity();
        Deflection target = muteWeakerAxis(
                new Deflection(curve(rollTravel, shape.curve()), curve(pitchTravel, shape.curve())), shape);
        if (!shape.axisExclusive()) {
            return target;
        }

        return Math.abs(target.roll()) >= Math.abs(target.pitch())
                ? new Deflection(target.roll(), 0.0F)
                : new Deflection(0.0F, target.pitch());
    }

    /** Moves faster away from the centre than back to it. */
    public static float follow(float current, float target, float attack, float release) {
        return current + (target - current) * (Math.abs(target) > Math.abs(current) ? attack : release);
    }

    /** Body rate after one tick. Damping only applies on an axis without input. */
    public static float rate(float current, float target, float response, float damping) {
        float next = current + (target - current) * response;
        return target == 0.0F ? next * damping : next;
    }

    private static Deflection muteWeakerAxis(Deflection target, Shape shape) {
        float roll = Math.abs(target.roll());
        float sum = roll + Math.abs(target.pitch());
        float band = shape.crossBand();
        if (!(sum > 1.0E-4F && band > 1.0E-4F)) {
            return target;
        }

        float share = roll / sum;
        float high = 0.5F + band;
        float low = 0.5F - band;
        if (share > high) {
            return new Deflection(target.roll(), target.pitch() * mute((share - high) / band, shape.crossMute()));
        }

        return share < low
                ? new Deflection(target.roll() * mute((low - share) / band, shape.crossMute()), target.pitch())
                : target;
    }

    private static float mute(float fade, float strength) {
        return 1.0F - Math.min(1.0F, fade) * strength;
    }

    private static float deadzone(float value, float threshold) {
        float magnitude = Math.abs(value);
        return magnitude <= threshold ? 0.0F : Math.signum(value) * (magnitude - threshold);
    }

    private static float curve(float value, float exponent) {
        float magnitude = Math.min(1.0F, Math.abs(value));
        return Math.signum(value) * (float) Math.pow(magnitude, exponent);
    }
}
