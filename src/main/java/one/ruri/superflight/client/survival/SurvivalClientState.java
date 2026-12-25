package one.ruri.superflight.client.survival;

import one.ruri.superflight.survival.network.SurvivalStateMessage;

public final class SurvivalClientState {
    private static boolean available;
    private static boolean survivalActive;
    private static boolean offline;
    private static boolean creative;
    private static boolean hasCore;
    private static int mk = 1;
    private static int heatLevel;
    private static int coolLevel;
    private static int fuelLevel;
    private static int recoveryLevel;
    private static double mileageKm;
    private static double fuel;
    private static double heat;
    private static double tank;
    private static double cap;
    private static long flightTicks;
    private static double distanceKm;
    private static double maxSpeedKmh;
    private static double maxAltitude;
    private static double fuelCharged;
    private static long firstFlightDay = -1L;
    private static long maxSessionTicks;
    private static double fuelBurned;
    private static long[] stageTicks = new long[6];
    private static long[] counters = new long[8];
    private static double displayFuel;
    private static double displayHeat;
    private static boolean lastActive;
    private static boolean lastCreative;
    private static boolean heldOnce;

    public static void update(SurvivalStateMessage state) {
        available = true;
        survivalActive = state.active();
        creative = state.creative();
        mk = state.mk();
        heatLevel = state.heatLevel();
        coolLevel = state.coolLevel();
        fuelLevel = state.fuelLevel();
        recoveryLevel = state.recoveryLevel();
        mileageKm = state.mileageKm();
        hasCore = state.hasCore();
        fuel = state.fuel();
        heat = state.heat();
        tank = state.tank();
        cap = state.cap();
        offline = state.offline();
        flightTicks = state.flightTicks();
        distanceKm = state.distanceKm();
        maxSpeedKmh = state.maxSpeedKmh();
        maxAltitude = state.maxAltitude();
        fuelCharged = state.fuelCharged();
        firstFlightDay = state.firstFlightDay();
        maxSessionTicks = state.maxSessionTicks();
        fuelBurned = state.fuelBurned();
        stageTicks = state.stageTicks();
        counters = state.counters();
        if (!heldOnce || survivalActive != lastActive || creative != lastCreative) {
            displayFuel = fuel;
            displayHeat = heat;
            heldOnce = true;
        }

        lastActive = survivalActive;
        lastCreative = creative;
    }

    public static void smoothTick() {
        if (available) {
            displayFuel = displayFuel + (fuel - displayFuel) * (fuel < displayFuel ? 0.62 : 0.35);
            displayHeat = displayHeat + (heat - displayHeat) * (heat > displayHeat ? 0.62 : 0.35);
            if (Math.abs(fuel - displayFuel) < 0.005) {
                displayFuel = fuel;
            }

            if (Math.abs(heat - displayHeat) < 0.005) {
                displayHeat = heat;
            }
        }
    }

    public static void clear() {
        available = false;
        survivalActive = false;
        hasCore = false;
        offline = false;
        creative = false;
    }

    public static boolean available() {
        return available;
    }

    public static boolean survivalActive() {
        return available && survivalActive;
    }

    public static boolean creative() {
        return creative;
    }

    public static boolean hasCore() {
        return hasCore;
    }

    public static boolean offline() {
        return offline;
    }

    public static int mk() {
        return mk;
    }

    public static int displayMk() {
        return creative ? 6 : mk;
    }

    public static int displayLevel(int track) {
        if (creative) {
            return 10;
        }

        return switch (track) {
            case 0 -> heatLevel;
            case 1 -> coolLevel;
            case 2 -> fuelLevel;
            default -> recoveryLevel;
        };
    }

    public static int heatLevel() {
        return heatLevel;
    }

    public static int coolLevel() {
        return coolLevel;
    }

    public static int fuelLevel() {
        return fuelLevel;
    }

    public static int recoveryLevel() {
        return recoveryLevel;
    }

    public static double mileageKm() {
        return mileageKm;
    }

    public static double fuel() {
        return available ? displayFuel : fuel;
    }

    public static double heat() {
        return available ? displayHeat : heat;
    }

    public static double tank() {
        return tank;
    }

    public static double cap() {
        return cap;
    }

    public static double fuelPercent() {
        return tank <= 0.0 ? 0.0 : Math.max(0.0, Math.min(100.0, fuel() / tank * 100.0));
    }

    public static long flightTicks() {
        return flightTicks;
    }

    public static double distanceKm() {
        return distanceKm;
    }

    public static double maxSpeedKmh() {
        return maxSpeedKmh;
    }

    public static double maxAltitude() {
        return maxAltitude;
    }

    public static double fuelCharged() {
        return fuelCharged;
    }

    public static long firstFlightDay() {
        return firstFlightDay;
    }

    public static long maxSessionTicks() {
        return maxSessionTicks;
    }

    public static double fuelBurned() {
        return fuelBurned;
    }

    public static long stageTicks(int stage) {
        return stage >= 0 && stage < stageTicks.length ? stageTicks[stage] : 0L;
    }

    public static long counter(int index) {
        return index >= 0 && index < counters.length ? counters[index] : 0L;
    }

    public static double averageSpeedKmh() {
        double hours = flightTicks / 20.0 / 3600.0;
        return hours <= 0.0 ? 0.0 : distanceKm / hours;
    }

    public static double heatPercent() {
        return cap <= 0.0 ? 0.0 : Math.max(0.0, Math.min(100.0, heat() / cap * 100.0));
    }

    private SurvivalClientState() {}
}
