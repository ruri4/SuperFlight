package one.ruri.superflight.engine.flight;

/** Thrust, drag and speed limits per stage. Speeds are blocks per tick, a speed limit of 0 means none. */
public record Airframe(
        double mass,
        double dragArea,
        double accelMultiplier,
        Thrust thrust,
        Gears gears,
        double speedLimit,
        boolean supersonicAllowed) {
    public static final int CRUISE = 0;
    public static final int PUSH = 1;
    public static final int MAX = 2;
    public static final int OVERDRIVE = 3;
    public static final double MACH_ONE = 17.15;
    public static final double SPEED_EPSILON = 1.0E-4;
    private static final double SUBSONIC_CEILING = 16.9785;
    private static final double PUSH_DEFAULT_TOP = 17.5;
    private static final double PUSH_KICK = 6.9444;
    private static final double MAX_KICK = 18.865;
    private static final double OVERDRIVE_KICK = 35.15749999999999;
    private static final double HALF_AIR_DENSITY = 0.6125;
    private static final double SECONDS_PER_TICK_SQUARED = 0.0025;
    private static final double FADE_FLOOR_OF_PUSH = 0.7;

    /** Stage thrust in newtons, cruise as a direct acceleration. */
    public record Thrust(double cruiseAcceleration, double push, double max, double overdrive) {
        double of(int stage) {
            return switch (stage) {
                case OVERDRIVE -> overdrive;
                case MAX -> max;
                default -> push;
            };
        }
    }

    /** A top speed of 0 is derived from thrust and drag. */
    public record Gears(
            double cruiseTop,
            double pushMin,
            double maxMin,
            double overdriveMin,
            double pushTop,
            double maxTop,
            double overdriveTop) {}

    /** Converts an acceleration in km/h per second to blocks per tick squared. */
    public static double perTick(double kmhPerSecond) {
        return kmhPerSecond / 20.0 / 72.0;
    }

    public double dragCoefficient() {
        return HALF_AIR_DENSITY * dragArea / mass;
    }

    public double cruiseAcceleration() {
        return thrust.cruiseAcceleration() * accelMultiplier;
    }

    public double acceleration(int stage) {
        return baseAcceleration(stage) * accelMultiplier;
    }

    private double baseAcceleration(int stage) {
        return thrust.of(stage) / mass * SECONDS_PER_TICK_SQUARED;
    }

    public double minimumSpeed(int stage) {
        return switch (stage) {
            case OVERDRIVE -> gears.overdriveMin();
            case MAX -> gears.maxMin();
            default -> gears.pushMin();
        };
    }

    public double topSpeed(int stage) {
        double drag = dragCoefficient();
        double derived = drag < 1.0E-9 ? 60.0 : Math.sqrt(baseAcceleration(stage) / drag);
        return switch (stage) {
            case PUSH -> gears.pushTop() > 0.0 ? gears.pushTop() : Math.min(derived, PUSH_DEFAULT_TOP);
            case MAX -> gears.maxTop() > 0.0 ? gears.maxTop() : derived;
            // Effects scale to this value, so a high cap must not weaken them.
            case OVERDRIVE -> gears.overdriveTop() > 0.0 ? Math.min(gears.overdriveTop(), derived) : derived;
            default -> derived;
        };
    }

    /** Top speed of a powered stage, held below Mach 1 while supersonic flight is locked. */
    public double stageCeiling(int stage) {
        double top = topSpeed(stage);
        return stage == PUSH && !supersonicAllowed ? Math.min(top, SUBSONIC_CEILING) : top;
    }

    public double ceiling(int stage) {
        return stage == CRUISE ? gears.cruiseTop() : stageCeiling(stage);
    }

    public double absoluteLimit() {
        return speedLimit > 0.0 ? speedLimit : Double.POSITIVE_INFINITY;
    }

    public double limit(int stage) {
        return Math.min(absoluteLimit(), ceiling(stage));
    }

    /** Top speed without OVERDRIVE. Faster than this, only drag slows the flight. */
    public double normalTop(int stage) {
        return Math.max(limit(Math.min(stage, MAX)), limit(MAX));
    }

    /** OVERDRIVE speed cap, 0 when there is none. A border dash only has the absolute limit. */
    public double overdriveCap(boolean dashing) {
        double configured = dashing ? 0.0 : gears.overdriveTop();
        double cap = Math.min(configured > 0.0 ? configured : Double.POSITIVE_INFINITY, absoluteLimit());
        return Double.isFinite(cap) ? cap : 0.0;
    }

    /** Thrust fraction left when MAX flies below its minimum speed. */
    public double gearFade(int stage, double speed) {
        double minimum = minimumSpeed(MAX);
        if (stage != MAX || minimum <= 0.0 || speed >= minimum) {
            return 1.0;
        }

        // The floor is relative to PUSH thrust so PUSH always accelerates harder at low speed.
        double floor = Math.min(1.0, FADE_FLOOR_OF_PUSH * thrust.of(PUSH) / thrust.of(MAX));
        return Math.max(floor, Math.pow(speed / minimum, 4.0));
    }

    /** Drag is lowered under thrust when it would stop a stage short of its ceiling. */
    public double stageDrag(int stage, boolean thrusting) {
        double base = dragCoefficient();
        if (!thrusting || stage == CRUISE || stage == OVERDRIVE) {
            return base;
        }

        double ceiling = stageCeiling(stage);
        return ceiling <= 0.1 ? base : Math.min(base, acceleration(stage) / (ceiling * ceiling));
    }

    /** Speed right after a stage ignites. */
    public double kickSpeed(int stage, double speed) {
        double kick = switch (stage) {
            case OVERDRIVE -> OVERDRIVE_KICK;
            case MAX -> MAX_KICK;
            default -> PUSH_KICK;
        };
        return Math.max(speed, Math.min(topSpeed(stage), kick));
    }
}
