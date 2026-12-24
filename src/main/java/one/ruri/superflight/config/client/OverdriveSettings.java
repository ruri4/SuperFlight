package one.ruri.superflight.config.client;

import one.ruri.superflight.config.ConfigSpec;

public final class OverdriveSettings {
    public static final ConfigSpec.Section SECTION =
            ConfigSpec.section("overdrive", "Stage floors, wind and turn behaviour for the powered phases.");

    public static final ConfigSpec.DoubleValue STAGE1_MIN =
            SECTION.comment("Speed below which the PUSH label dims.").defineInRange("stage1Min", 5.0, 0.0, 60.0);
    public static final ConfigSpec.DoubleValue STAGE2_MIN = SECTION.comment(
                    "Speed below which MAX loses thrust and its label dims.")
            .defineInRange("stage2Min", 10.0, 0.0, 80.0);
    public static final ConfigSpec.DoubleValue STAGE1_MAX = SECTION.comment(
                    "Direct PUSH stage top speed in blocks per tick. Default 17.5 (~1260 km/h, just above Mach 1).")
            .defineInRange("stage1MaxBlocksPerTick", 17.5, 2.0, 120.0);
    public static final ConfigSpec.DoubleValue STAGE2_MAX = SECTION.comment(
                    "Direct MAX stage top speed in blocks per tick. 0 derives the ceiling from thrustMaxN and dragAreaM2 "
                            + "(~85.75 b/t = Mach 5 by default); any positive value overrides the ceiling directly.")
            .defineInRange("stage2MaxBlocksPerTick", 0.0, 0.0, 500.0);
    public static final ConfigSpec.DoubleValue STAGE2_WIND_PITCH =
            SECTION.comment("Extra wind pitch in MAX.").defineInRange("stage2WindPitchBonus", 0.35, 0.0, 4.0);
    public static final ConfigSpec.DoubleValue STAGE2_WIND_VOLUME = SECTION.comment("Wind volume multiplier in MAX.")
            .defineInRange("stage2WindVolumeMultiplier", 0.75, 0.0, 8.0);
    public static final ConfigSpec.DoubleValue STAGE2_WIND_CURVE = SECTION.comment(
                    "Loudness curve of the supersonic airflow: the wind at Mach 1 stays exactly where it is now (that is "
                            + "the floor) and this adds up to the given factor at the top of the envelope, so the faster you fly "
                            + "the louder the air gets. 0 = flat, 1 = twice as loud at the ceiling, 2 = three times.")
            .defineInRange("stage2WindSpeedCurve", 1.0, 0.0, 4.0);
    public static final ConfigSpec.IntValue STAGE2_WIND_DELAY = SECTION.comment(
                    "Ticks to wait after the MAX boom before the wind fades in. 20 ticks = 1 s. Gives the boom an empty pocket to land in.")
            .defineInRange("stage2WindDelayTicks", 36, 0, 400);
    public static final ConfigSpec.DoubleValue BOOM_SHAKE_BONUS = SECTION.comment(
                    "Extra camera buzz in degrees right at the boom, decaying over about half a second. MAX uses the full "
                            + "value, PUSH half of it.")
            .defineInRange("boomShakeBonus", 5.0, 0.0, 40.0);
    public static final ConfigSpec.BooleanValue ENABLE_BOOM_RING = SECTION.comment(
                    "Draw the expanding shockwave ring on screen when a boom fires.")
            .define("enableBoomRing", true);

    private OverdriveSettings() {}
}
