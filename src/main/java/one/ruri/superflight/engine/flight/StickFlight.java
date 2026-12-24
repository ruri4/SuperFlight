package one.ruri.superflight.engine.flight;

/** One tick of powered flight along the nose of the aircraft. */
public final class StickFlight {
    private static final double METRES_PER_SECOND_TO_TICK = 0.0025;
    private static final double MIN_STEER_SPEED = 0.05;
    private static final double MIN_DRAG_SPEED = 1.0E-4;
    private static final double BRAKE_STEER_SCALE = 0.7;

    private StickFlight() {}

    public record Engine(
            int stage,
            double throttle,
            boolean running,
            boolean countingDown,
            boolean burning,
            double overdriveAcceleration,
            double overdriveCap) {}

    /** The envelope is a {@link DownshiftEnvelope} value. Drag is held back while {@code dragDelayed}. */
    public record Controls(boolean braking, boolean dragDelayed, double envelope) {}

    public record Handling(double velocityAlign, double brakeDecay, double brakeLinear, double coastMultiplier) {}

    /** Gravity in metres per second squared, density relative to sea level. */
    public record Surroundings(double gravity, double density) {}

    /** {@code powered} is set when thrust worked against drag, {@code stopped} when the brakes ended the flight. */
    public record Step(Vector velocity, double thrust, boolean powered, boolean stopped) {}

    public static boolean coasting(Airframe airframe, int stage, boolean burning, double speed) {
        return !burning && speed > airframe.normalTop(stage) + Airframe.SPEED_EPSILON;
    }

    public static Step advance(
            Vector velocity,
            Vector forward,
            Airframe airframe,
            Engine engine,
            Controls controls,
            Handling handling,
            Surroundings surroundings) {
        int stage = engine.stage();
        double speed = velocity.length();
        double ceiling = airframe.ceiling(stage);
        boolean aboveCeiling = stage != Airframe.OVERDRIVE && speed > ceiling + Airframe.SPEED_EPSILON;
        boolean coasting = coasting(airframe, stage, engine.burning(), speed);
        double thrust = aboveCeiling || coasting ? 0.0 : thrust(airframe, engine, speed);
        Vector steered;
        if (controls.braking()) {
            double braked = AirDrag.braked(speed, handling.brakeDecay(), handling.brakeLinear());
            if (braked < MIN_STEER_SPEED) {
                return new Step(Vector.ZERO, thrust, false, true);
            }

            steered = align(velocity.scale(braked / speed), forward, handling.velocityAlign() * BRAKE_STEER_SCALE);
        } else {
            steered = align(push(velocity, forward, engine, thrust, surroundings), forward, handling.velocityAlign());
        }

        if (engine.burning()) {
            double cap = engine.overdriveCap();
            return new Step(cap > 0.0 ? limit(steered, cap) : steered, thrust, false, false);
        }

        double next = steered.length();
        boolean enveloped = !coasting && controls.envelope() > 0.0 && next > ceiling;
        boolean dragged = next > MIN_DRAG_SPEED && !coasting && !enveloped;
        if (coasting && next > MIN_DRAG_SPEED) {
            double slowed = AirDrag.slowed(airframe, stage, next, handling.coastMultiplier(), surroundings.density());
            steered = steered.scale(slowed / next);
        } else if (enveloped) {
            double envelope = Math.max(controls.envelope(), ceiling);
            steered = next > envelope ? steered.scale(envelope / next) : steered;
        } else if (dragged) {
            boolean held = thrust <= 0.0 && !aboveCeiling && controls.dragDelayed();
            double drag = airframe.stageDrag(stage, thrust > 0.0) * next;
            steered = steered.scale(held ? 1.0 : Math.max(0.0, 1.0 - drag));
        }

        if (stage != Airframe.OVERDRIVE && !coasting) {
            steered = limit(steered, Math.min(airframe.absoluteLimit(), Math.max(controls.envelope(), ceiling)));
        }

        return new Step(steered, thrust, dragged && thrust > 0.0, false);
    }

    private static double thrust(Airframe airframe, Engine engine, double speed) {
        if (!engine.running()) {
            return 0.0;
        }

        int stage = engine.stage();
        return stage == Airframe.CRUISE || engine.countingDown()
                ? airframe.cruiseAcceleration() * engine.throttle()
                : airframe.acceleration(stage) * airframe.gearFade(stage, speed) * engine.throttle();
    }

    private static Vector push(
            Vector velocity, Vector forward, Engine engine, double thrust, Surroundings surroundings) {
        double acceleration = engine.burning() ? engine.overdriveAcceleration() : thrust;
        double gravity = engine.burning() ? 0.0 : -(surroundings.gravity() * METRES_PER_SECOND_TO_TICK);
        return velocity.plus(forward.scale(acceleration)).plus(0.0, gravity, 0.0);
    }

    private static Vector align(Vector velocity, Vector forward, double fraction) {
        double speed = velocity.length();
        return speed > MIN_STEER_SPEED ? velocity.towards(forward.scale(speed), fraction) : velocity;
    }

    private static Vector limit(Vector velocity, double cap) {
        double speed = velocity.length();
        return speed > cap && speed > MIN_STEER_SPEED ? velocity.scale(cap / speed) : velocity;
    }
}
