package one.ruri.superflight.engine.survival;

// Shared rule tables are only read.
@SuppressWarnings("MutablePublicArray")
public final class SurvivalRules {
    public static final int TRACK_HEAT = 0;
    public static final int TRACK_COOL = 1;
    public static final int TRACK_FUEL = 2;
    public static final int TRACK_RECOVERY = 3;
    public static final int TRACK_COUNT = 4;
    public static final int MAX_MK = 6;
    public static final int MAX_TRACK_LEVEL = 10;
    public static final int[] MK_XP = new int[] {0, 15, 25, 35, 50, 75};
    public static final int[][] MK_BRANCH_TRACKS = new int[][] {new int[0], new int[0], {1}, {0, 1}, {0, 2}, {0, 1, 2}};
    public static final int[][] MK_BRANCH_LEVELS =
            new int[][] {new int[0], new int[0], {3}, {5, 5}, {8, 8}, {10, 10, 10}};
    public static final double[] TANK_LEVELS =
            new double[] {40.0, 43.0, 46.0, 50.0, 55.0, 61.0, 70.0, 82.0, 96.0, 110.0, 120.0};
    public static final double[] HEAT_CAP_LEVELS =
            new double[] {80.0, 95.0, 115.0, 145.0, 185.0, 240.0, 400.0, 700.0, 1100.0, 1500.0, 2000.0};
    public static final double COOLING_BASE = 0.4;
    public static final double COOLING_PER_LEVEL = 0.04;
    public static final double COOLING_WATER = 10.0;
    public static final double COOLING_POWDER_SNOW = 20.0;
    public static final double COOL_RAIN = 5.0;
    public static final double COOL_SNOW = 8.0;
    public static final double COOL_COLD_BIOME = 1.5;
    public static final double HEAT_NETHER = 1.5;
    public static final double LOW_ALTITUDE_Y = 1000.0;
    public static final double HEAT_LOW_ALTITUDE = 1.25;
    public static final double OFFLINE_RECOVERY_PERCENT = 50.0;
    public static final double HEAT_PER_FUEL = 3.0;
    public static final double HEAT_HOVER = 6.0;
    public static final double HEAT_CRUISE = 9.0;
    public static final double COST_HOVER = 5.0;
    public static final double COST_CRUISE = 3.0;
    public static final double COST_POWERED = 4.0;
    public static final double COST_POWERED_PER_MACH = 2.0;
    public static final double COST_SUPERSONIC = 12.0;
    public static final double COST_SUPERSONIC_PER_MACH = 1.0;
    public static final double OVERDRIVE_FUEL = 30.0;
    public static final double OVERDRIVE_HEAT = 30.0;
    public static final double JUMP_FUEL = 30.0;
    public static final double JUMP_HEAT = 30.0;
    public static final double BOOST_FUEL = 3.0;
    public static final double BOOST_HEAT = 3.0;
    public static final double MACH1_SPEED = 17.15;
    public static final double SUPERSONIC_TOP_SPEED = 85.75;
    public static final double BURST_DRAIN_SECONDS = 2.5;
    public static final double BURST_FUEL_PER_TICK = 0.6;
    public static final double BURST_HEAT_PER_TICK = 0.6;
    private static final double[] MK_EARLY_FUEL = new double[] {1.0, 0.86, 0.74, 0.63, 0.53, 0.45};
    private static final double[] MK_EARLY_HEAT = new double[] {1.0, 0.89, 0.79, 0.7, 0.62, 0.55};
    private static final double[] MK_HIGH_FUEL = new double[] {1.0, 1.0, 1.0, 1.0, 0.86, 0.76};
    private static final double[] MK_HIGH_HEAT = new double[] {1.0, 1.0, 1.0, 1.0, 0.88, 0.78};
    public static final double[] FUEL_TANK_EFFICIENCY =
            new double[] {2.0, 1.8, 1.55, 1.35, 1.15, 1.0, 0.92, 0.86, 0.82, 0.78, 0.75};
    private static final double HEAT_EFFICIENCY_PER_TRACK_LEVEL = 0.02;
    public static final double[] RECOVERY_FULL_MINUTES =
            new double[] {0.0, 480.0, 360.0, 270.0, 200.0, 150.0, 110.0, 80.0, 60.0, 45.0, 30.0};
    public static final double ENDURANCE_PER_COAL_BLOCK = 2.5;
    private static final double TICKS_PER_COAL_BLOCK = 16000.0;

    public static double stageFloor(int stage) {
        return switch (stage) {
            case 1 -> 4.0;
            case 2 -> 12.0;
            case 3 -> 0.0;
            default -> 3.0;
        };
    }

    public static double fuelPerMinute(double speedBpt, boolean hover, int stage) {
        if (hover) {
            return COST_HOVER;
        }

        if (stage >= 3) {
            return 0.0;
        }

        if (stage <= 0) {
            return COST_CRUISE;
        }

        double mach = Math.max(0.0, speedBpt) / MACH1_SPEED;
        return stage == 1
                ? COST_POWERED + COST_POWERED_PER_MACH * mach
                : COST_SUPERSONIC + COST_SUPERSONIC_PER_MACH * Math.max(0.0, mach - 1.0);
    }

    public static double heatPerMinute(double speedBpt, boolean hover, int stage) {
        if (hover) {
            return HEAT_HOVER;
        }

        if (stage >= 3) {
            return 0.0;
        }

        if (stage <= 0) {
            return HEAT_CRUISE;
        }

        double mach = Math.max(0.0, speedBpt) / MACH1_SPEED;
        return HEAT_PER_FUEL * fuelPerMinute(speedBpt, false, stage) * Math.max(1.0, mach);
    }

    public static double heatEnvironment(boolean nether, double height) {
        double environment = nether ? HEAT_NETHER : 1.0;
        return height < LOW_ALTITUDE_Y ? environment * HEAT_LOW_ALTITUDE : environment;
    }

    public static double fuelTankEfficiency(int fuelLevel) {
        return FUEL_TANK_EFFICIENCY[clampTrack(fuelLevel)];
    }

    public static double fuelEfficiency(boolean hover, int stage, double speedBpt, int mk, int fuelLevel) {
        double mkFactor = mkEfficiency(MK_EARLY_FUEL, MK_HIGH_FUEL, hover, stage, mk);
        return mkFactor * fuelTankEfficiency(fuelLevel);
    }

    public static double heatEfficiency(boolean hover, int stage, double speedBpt, int mk, int heatLevel) {
        double mkFactor = mkEfficiency(MK_EARLY_HEAT, MK_HIGH_HEAT, hover, stage, mk);
        return mkFactor * (1.0 - HEAT_EFFICIENCY_PER_TRACK_LEVEL * clampTrack(heatLevel));
    }

    private static double mkEfficiency(double[] early, double[] high, boolean hover, int stage, int mk) {
        int index = clampMk(mk);
        return !hover && stage > 1 ? high[index] : early[index];
    }

    private static int clampMk(int mk) {
        return Math.max(1, Math.min(MAX_MK, mk)) - 1;
    }

    public static int inferredStage(double speedBpt) {
        if (speedBpt >= MACH1_SPEED) {
            return 2;
        } else {
            return speedBpt >= 5.0 ? 1 : 0;
        }
    }

    public static double naturalRefuelMinutes(int recoveryLevel) {
        return RECOVERY_FULL_MINUTES[clampTrack(recoveryLevel)];
    }

    public static double naturalRefuelPerMinute(double tank, int recoveryLevel) {
        double minutes = naturalRefuelMinutes(recoveryLevel);
        return !(minutes <= 0.0) && !(tank <= 0.0) ? tank / minutes : 0.0;
    }

    public static double tankMax(int fuelLevel) {
        return TANK_LEVELS[clampTrack(fuelLevel)];
    }

    public static double heatCap(int heatLevel) {
        return HEAT_CAP_LEVELS[clampTrack(heatLevel)];
    }

    public static double coolingRate(int coolLevel) {
        return COOLING_BASE + COOLING_PER_LEVEL * clampTrack(coolLevel);
    }

    private static int clampTrack(int level) {
        return Math.max(0, Math.min(MAX_TRACK_LEVEL, level));
    }

    public static double endurance(double burnTicks) {
        return burnTicks / TICKS_PER_COAL_BLOCK * ENDURANCE_PER_COAL_BLOCK;
    }

    public static int displayStage(boolean flying, boolean hovering, int reportedStage, double speedBpt) {
        if (hovering) {
            return 0;
        }

        if (!flying) {
            return 1;
        }

        if (reportedStage >= 4) {
            return 5;
        }

        return Math.min(4, (reportedStage >= 0 ? reportedStage : inferredStage(speedBpt)) + 1);
    }

    private SurvivalRules() {}
}
