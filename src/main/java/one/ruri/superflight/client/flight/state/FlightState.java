package one.ruri.superflight.client.flight.state;

/** Read-only view of the flight for HUD, rendering, camera and audio. Safe to read from any thread. */
public record FlightState(
        int stage,
        double throttle,
        boolean hovering,
        int ignitePulseTicks,
        Overdrive overdrive,
        Refusal refusal,
        SpeedHold speedHold,
        Course autopilot,
        Dash borderDash,
        Tank tank) {
    private static final FlightState IDLE = new FlightState(
            0,
            0.0,
            false,
            0,
            new Overdrive(Overdrive.OFF, 0, 0, 0, false),
            new Refusal(0, 0),
            new SpeedHold(false, 0.0, 0),
            new Course(false, 0.0, false),
            new Dash(false, 0.0, 0.0, -1.0),
            new Tank(100.0, false, 0.0, 0.0, 0.0, 0.0, false, false));

    private static volatile FlightState current = IDLE;

    public static FlightState current() {
        return current;
    }

    static void publish(FlightState state) {
        current = state;
    }

    public boolean overdriveBurning() {
        return stage == 3 && overdrive.burning();
    }

    /** {@code phaseTicks} counts up from the start of the current phase, {@code ticksLeft} down to the end of OVERDRIVE. */
    public record Overdrive(int phase, int phaseTicks, int ticksLeft, int cooldownTicks, boolean available) {
        public static final int OFF = 0;
        public static final int CHARGING = 1;
        public static final int BURNING = 2;
        public static final int COUNTDOWN_TICKS = 60;

        public boolean charging() {
            return phase == CHARGING;
        }

        public boolean burning() {
            return phase == BURNING;
        }

        public int countdownTicksLeft() {
            return charging() ? Math.max(0, COUNTDOWN_TICKS - phaseTicks) : 0;
        }

        /** -1 while not burning. */
        public int burnTicks() {
            return burning() ? phaseTicks : -1;
        }
    }

    /** The last refused stage change, shown for as long as {@code pulseTicks} is above 0. */
    public record Refusal(int reason, int pulseTicks) {}

    public record SpeedHold(boolean locked, double kmh, int ignitePulseTicks) {}

    public record Course(boolean active, double targetAltitude, boolean inputWarning) {}

    /** {@code etaSeconds} is -1 when there is no estimate. */
    public record Dash(boolean active, double progress, double remainingBlocks, double etaSeconds) {}

    public record Tank(
            double percent,
            boolean empty,
            double remainingSeconds,
            double refuelSeconds,
            double distanceKm,
            double heatPercent,
            boolean heatWarn,
            boolean heatCritical) {
        public String percentText() {
            if (percent <= 0.0) {
                return "0%";
            }

            return percent < 1.0 ? "<1%" : String.format("%.0f%%", percent);
        }

        public String timeText() {
            long minutes = (long) (remainingSeconds / 60.0);
            return minutes >= 60L ? String.format("%dh%02dm", minutes / 60L, minutes % 60L) : minutes + "m";
        }

        public String distanceText() {
            return distanceKm < 10.0 ? String.format("%.1fkm", distanceKm) : Math.round(distanceKm) + "km";
        }

        public String heatText() {
            return String.format("%.0f%%", heatPercent);
        }
    }
}
