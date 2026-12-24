package one.ruri.superflight.config.client;

import one.ruri.superflight.config.ConfigSpec;

public final class StageFxSettings {
    public static final ConfigSpec.Section SECTION = ConfigSpec.section(
            "stagefx",
            "Per stage visual response. Each phase owns its FOV stretch and camera buzz, and both ramp across that phase's own speed "
                    + "envelope, so custom speed ceilings keep working without the old Mach-anchored keyframes.");

    public static final ConfigSpec.DoubleValue PUSH_FOV = SECTION.comment(
                    "PUSH FOV multiplier at the top of its envelope. 1.0 leaves the view alone.")
            .defineInRange("pushFov", 1.45, 1.0, 4.0);
    public static final ConfigSpec.DoubleValue PUSH_BUZZ_DEG = SECTION.comment(
                    "PUSH camera buzz amplitude in degrees at the top of its envelope.")
            .defineInRange("pushBuzzDegrees", 0.5, 0.0, 20.0);
    public static final ConfigSpec.DoubleValue PUSH_BUZZ_FREQ = SECTION.comment(
                    "PUSH buzz frequency multiplier. Do not take this far below 1.5: a slow buzz reads as a stutter or "
                            + "dropped frames rather than as a shake.")
            .defineInRange("pushBuzzFrequency", 1.7, 0.1, 10.0);
    public static final ConfigSpec.DoubleValue MAX_FOV =
            SECTION.comment("MAX FOV multiplier at the top of its envelope.").defineInRange("maxFov", 1.75, 1.0, 4.0);
    public static final ConfigSpec.DoubleValue MAX_BUZZ_DEG = SECTION.comment(
                    "MAX camera buzz amplitude in degrees at the top of its envelope.")
            .defineInRange("maxBuzzDegrees", 0.83, 0.0, 20.0);
    public static final ConfigSpec.DoubleValue MAX_BUZZ_FREQ =
            SECTION.comment("MAX buzz frequency multiplier.").defineInRange("maxBuzzFrequency", 1.7, 0.1, 10.0);
    public static final ConfigSpec.DoubleValue OVERDRIVE_FOV = SECTION.comment(
                    "OVERDRIVE FOV multiplier at the top of its envelope. Past roughly 2.4 the projected view approaches 180 "
                            + "degrees and starts to fold, so the handler clips it just below.")
            .defineInRange("overdriveFov", 2.1, 1.0, 4.0);
    public static final ConfigSpec.DoubleValue OVERDRIVE_BUZZ_DEG = SECTION.comment(
                    "OVERDRIVE camera buzz amplitude in degrees at the top of its envelope.")
            .defineInRange("overdriveBuzzDegrees", 1.6, 0.0, 20.0);
    public static final ConfigSpec.DoubleValue OVERDRIVE_BUZZ_FREQ = SECTION.comment(
                    "OVERDRIVE buzz frequency multiplier.")
            .defineInRange("overdriveBuzzFrequency", 2.22, 0.1, 10.0);
    public static final ConfigSpec.IntValue FOV_RELEASE_TICKS = SECTION.comment(
                    "How long the FOV takes to ease back after OVERDRIVE ends, in ticks. The move starts on the first "
                            + "tick and is front loaded, so 24 means about a second and a bit end to end. 0 snaps instantly.")
            .defineInRange("fovReleaseTicks", 24, 0, 400);

    private StageFxSettings() {}
}
