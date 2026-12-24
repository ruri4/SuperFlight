package one.ruri.superflight.survival;

import one.ruri.superflight.config.ConfigSpec;

public final class SurvivalConfig {
    private static final ConfigSpec.Section SURVIVAL = ConfigSpec.section(
            "survival", "Superflight survival layer. Creative mode always uses the free flight rules.");
    public static final ConfigSpec.BooleanValue SURVIVAL_ENABLED = SURVIVAL.comment(
                    "Master switch: when false every player flies with the free (creative) rules.")
            .define("enabled", true);
    public static final ConfigSpec.BooleanValue DROP_CORE_ON_DEATH = SURVIVAL.comment(
                    "Drop the worn core on death with its fuel cleared and heat reset.")
            .define("dropCoreOnDeath", true);
    public static final ConfigSpec.IntValue MAX_MK_LEVEL = SURVIVAL.comment(
                    "Highest MK level a survival player may reach (1..6).")
            .defineInRange("maxMkLevel", 6, 1, 6);

    private static final ConfigSpec.Section COSTS = ConfigSpec.section("costs", "Upgrade costs.");
    public static final ConfigSpec.DoubleValue XP_COST_MULTIPLIER =
            COSTS.comment("Multiplier on MK experience-level costs.").defineInRange("xpCostMultiplier", 1.0, 0.0, 10.0);
    public static final ConfigSpec.BooleanValue REQUIRE_BRANCH_LEVELS = COSTS.comment(
                    "Require the heat/cooling/fuel branch levels for MK upgrades.")
            .define("requireBranchLevels", true);

    private static final ConfigSpec.Section RATES = ConfigSpec.section("rates", "Consumption rates.");
    public static final ConfigSpec.DoubleValue FUEL_RATE_MULTIPLIER = RATES.comment(
                    "Multiplier on endurance burn while flying.")
            .defineInRange("fuelRateMultiplier", 1.0, 0.0, 20.0);
    public static final ConfigSpec.DoubleValue HEAT_RATE_MULTIPLIER = RATES.comment(
                    "Multiplier on heat build-up while flying.")
            .defineInRange("heatRateMultiplier", 1.0, 0.0, 20.0);
    public static final ConfigSpec.DoubleValue COOLING_MULTIPLIER = RATES.comment(
                    "Multiplier on passive cooling on the ground, in water and in powder snow.")
            .defineInRange("coolingMultiplier", 1.0, 0.0, 20.0);
    public static final ConfigSpec.BooleanValue NATURAL_REFUEL_ENABLED = RATES.comment(
                    "Master switch for natural ground refill. The rate comes from the fuel-regeneration upgrade "
                            + "line: level 0 is charging only, level 10 fills a tank in about 30 minutes.")
            .define("naturalRefuelEnabled", true);

    private static final ConfigSpec.Section MULTIPLAYER = ConfigSpec.section(
            "multiplayer", "Multiplayer: how much of the server side the flight is allowed to borrow.");
    public static final ConfigSpec.BooleanValue PEER_CHUNK_SKIP = MULTIPLAYER
            .comment(
                    "Let a client on this server use the chunk skip (fast flight with the server side player re-anchored "
                            + "on landing). The client asks this server to move its player copy, generate and push landing chunks "
                            + "and sample the landing surface; the same operations the integrated server does for a single player. "
                            + "Turning it off keeps every connected client on the vanilla movement packet path.")
            .define("peerChunkSkip", true);

    public static final ConfigSpec SPEC = ConfigSpec.of(SURVIVAL.with(COSTS, RATES, MULTIPLAYER));

    private SurvivalConfig() {}

    public static boolean survivalEnabled() {
        return SURVIVAL_ENABLED.get();
    }

    public static boolean dropCoreOnDeath() {
        return DROP_CORE_ON_DEATH.get();
    }

    public static int maxMkLevel() {
        return MAX_MK_LEVEL.get();
    }

    public static double xpCostMultiplier() {
        return XP_COST_MULTIPLIER.get();
    }

    public static boolean requireBranchLevels() {
        return REQUIRE_BRANCH_LEVELS.get();
    }

    public static double fuelRateMultiplier() {
        return FUEL_RATE_MULTIPLIER.get();
    }

    public static double heatRateMultiplier() {
        return HEAT_RATE_MULTIPLIER.get();
    }

    public static double coolingMultiplier() {
        return COOLING_MULTIPLIER.get();
    }

    public static boolean naturalRefuelEnabled() {
        return NATURAL_REFUEL_ENABLED.get();
    }

    public static boolean peerChunkSkip() {
        return PEER_CHUNK_SKIP.get();
    }
}
