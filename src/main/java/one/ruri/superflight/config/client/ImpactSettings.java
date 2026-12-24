package one.ruri.superflight.config.client;

import one.ruri.superflight.config.ConfigSpec;

public final class ImpactSettings {
    public static final ConfigSpec.Section SECTION =
            ConfigSpec.section("impact", "One shot camera punch on every ignition, in degrees of buzz amplitude.");

    public static final ConfigSpec.DoubleValue PUNCH_STAGE1 =
            SECTION.comment("Punch when PUSH ignites.").defineInRange("punchDegreesStage1", 2.5, 0.0, 40.0);
    public static final ConfigSpec.DoubleValue PUNCH_STAGE2 = SECTION.comment(
                    "Punch when MAX ignites (the manual boost).")
            .defineInRange("punchDegreesStage2", 5.0, 0.0, 40.0);
    public static final ConfigSpec.DoubleValue PUNCH_STAGE3 = SECTION.comment(
                    "Punch at the OVERDRIVE ignition, after the countdown ends.")
            .defineInRange("punchDegreesStage3", 12.0, 0.0, 60.0);
    public static final ConfigSpec.DoubleValue PUNCH_CROSSING = SECTION.comment(
                    "Punch when the aircraft breaks Mach 1 on its own, without a boost.")
            .defineInRange("punchDegreesMach1Crossing", 2.25, 0.0, 40.0);

    private ImpactSettings() {}
}
