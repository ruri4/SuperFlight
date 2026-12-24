package one.ruri.superflight.config.client;

import one.ruri.superflight.config.ConfigSpec;

public final class Stage3Settings {
    public static final ConfigSpec.Section SECTION = ConfigSpec.section("stage3");

    public static final ConfigSpec.DoubleValue STAGE3_MIN =
            SECTION.comment("OVERDRIVE ignition kick / speed floor.").defineInRange("stage3Min", 30.0, 0.0, 160.0);
    public static final ConfigSpec.DoubleValue STAGE3_MAX = SECTION.comment(
                    "Optional OVERDRIVE speed cap in blocks per tick, however often OVERDRIVE is chained. 0 leaves it uncapped. "
                            + "A border dash ignores this cap, and drops to it when cut short. The default 857.5 is 50 Mach, which "
                            + "a single OVERDRIVE at default settings never reaches.")
            .defineInRange("stage3MaxBlocksPerTick", 857.5, 0.0, 20000.0);
    public static final ConfigSpec.DoubleValue OVERDRIVE_ARM_RATIO = SECTION.comment(
                    "Fraction of the MAX stage ceiling required to arm OVERDRIVE. 0.95 matches the default Mach 4.75 arm threshold.")
            .defineInRange("overdriveArmRatio", 0.95, 0.1, 1.0);
    public static final ConfigSpec.DoubleValue STAGE3_ACCEL_KMH_PER_SEC = SECTION.comment(
                    "OVERDRIVE boost in km/h per second of boost. The burnout speed is the ignition speed (2.05 Mach) plus this value "
                            + "times the burn time (15 s with the default 360 tick duration minus the 3 s charge). Handy stops: 325 = 6 Mach, "
                            + "2301 = 30 Mach (default), 8063 = 100 Mach. Raise it and the burnout speed rises linearly.")
            .defineInRange("stage3AccelKmhPerSec", 2301.0, 50.0, 25000.0);
    public static final ConfigSpec.DoubleValue STAGE3_BOOM_VOLUME = SECTION.comment(
                    "Volume of the OVERDRIVE boom. Values above 1 are allowed and are the point.")
            .defineInRange("stage3BoomVolume", 12.0, 0.0, 40.0);
    public static final ConfigSpec.IntValue STAGE3_DURATION = SECTION.comment(
                    "How long OVERDRIVE lasts before it falls back to MAX, in ticks. Default 360 = 3 s countdown + 10 s of "
                            + "wind (until the alarm ends), then it drops to MAX. 20 ticks = 1 s.")
            .defineInRange("stage3DurationTicks", 360, 20, 4800);
    public static final ConfigSpec.DoubleValue STAGE3_WIND_VOLUME = SECTION.comment(
                    "Volume of the OVERDRIVE wind track (absolute, values above 1 are allowed).")
            .defineInRange("stage3WindVolume", 40.0, 0.0, 160.0);
    public static final ConfigSpec.IntValue STAGE3_WIND_DELAY = SECTION.comment(
                    "Ticks to wait after the OVERDRIVE boom before the wind fades in.")
            .defineInRange("stage3WindDelayTicks", 45, 0, 600);

    private Stage3Settings() {}
}
