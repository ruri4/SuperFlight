package one.ruri.superflight.config.client;

import one.ruri.superflight.config.ConfigSpec;

public final class CountdownSettings {
    public static final ConfigSpec.Section SECTION =
            ConfigSpec.section("countdown", "OVERDRIVE countdown: the three seconds of charge before the burst.");

    public static final ConfigSpec.DoubleValue ARC_INTENSITY = SECTION.comment(
                    "Brightness of the blue electric arcs crawling around the pilot. 0 turns them off.")
            .defineInRange("arcIntensity", 1.0, 0.0, 6.0);
    public static final ConfigSpec.DoubleValue CHARGE_FOV_PULL = SECTION.comment(
                    "How much the FOV is pulled in by the end of the countdown. 0.45 is a strong inhale; 0 disables it.")
            .defineInRange("fovPullDuringCharge", 0.45, 0.0, 0.95);
    public static final ConfigSpec.DoubleValue CHARGE_SHAKE = SECTION.comment(
                    "How hard the screen buzzes during the countdown. The buzz climbs with the square of the charge progress, "
                            + "so the last second tears hardest. 1.0 is the tuned default; 0 keeps the countdown completely steady.")
            .defineInRange("chargeShakeStrength", 1.0, 0.0, 8.0);
    public static final ConfigSpec.DoubleValue FOCUS_VIGNETTE = SECTION.comment(
                    "Vignette darkness during the countdown, centred on the pilot rather than the screen centre. 0 disables it.")
            .defineInRange("focusVignette", 0.62, 0.0, 1.0);
    public static final ConfigSpec.DoubleValue FOCUS_HALO = SECTION.comment(
                    "Soft glow hugging the pilot during the countdown, so the eye is pulled to the character instead of the "
                            + "middle of the frame.")
            .defineInRange("focusHalo", 0.55, 0.0, 6.0);
    public static final ConfigSpec.DoubleValue FOCUS_STAR_SIZE = SECTION.comment(
                    "Size of the charge star. Smaller values make it bigger.")
            .defineInRange("focusStarSize", 0.63, 0.05, 8.0);
    public static final ConfigSpec.BooleanValue FOCUS_STAR_ENABLED =
            SECTION.comment("Draw the star burst during the countdown.").define("focusStarEnabled", true);
    public static final ConfigSpec.DoubleValue FOCUS_STAR_X = SECTION.comment(
                    "Star burst sideways offset in blocks. Positive is the pilot's right. The offsets are body relative, so "
                            + "they follow the pilot as they turn; use them to line the star up with a custom skin.")
            .defineInRange("focusStarOffsetX", 0.0, -6.0, 6.0);
    public static final ConfigSpec.DoubleValue FOCUS_STAR_Y = SECTION.comment(
                    "Charge star height offset in blocks from the pilot's position. 0.90 is the centre of the body; lower "
                            + "values drop it towards the feet.")
            .defineInRange("focusStarOffsetY", 0.9, -6.0, 6.0);
    public static final ConfigSpec.DoubleValue FOCUS_STAR_Z = SECTION.comment(
                    "Star burst forward offset in blocks along the facing direction. Negative pushes it behind the pilot.")
            .defineInRange("focusStarOffsetZ", 0.0, -6.0, 6.0);
    public static final ConfigSpec.DoubleValue CHARGE_ORB_RADIUS = SECTION.comment(
                    "Starting radius of the charge orbs, in blocks. They have to start well outside the view, so 9 is "
                            + "the smallest that reads as the whole screen closing in.")
            .defineInRange("chargeOrbRadius", 9.0, 1.0, 64.0);
    public static final ConfigSpec.DoubleValue CHARGE_ORB_VARIANCE = SECTION.comment(
                    "How much the starting radius varies between orbs, in blocks. 0 makes every orb identical.")
            .defineInRange("chargeOrbVariance", 4.5, 0.0, 32.0);
    public static final ConfigSpec.IntValue IMPACT_TICKS = SECTION.comment(
                    "How long the black and white frame stays up, in ticks (20 = 1 second).")
            .defineInRange("impactTicks", 22, 1, 120);
    public static final ConfigSpec.BooleanValue IMPACT_INVERT = SECTION.comment(
                    "Alternate the polarity of the impact frame every other frame: black lines on white, then white lines on "
                            + "black. This is what the manga flash does, and it is what makes it read as a blinding flash. Turn it "
                            + "off if the strobe is uncomfortable.")
            .define("impactInvert", true);
    public static final ConfigSpec.IntValue STAGE3_COOLDOWN = SECTION.comment(
                    "Cooldown of the overload after it burns out, in ticks. 1200 is 60 s; 20 ticks = 1 s, 0 removes the wait entirely.")
            .defineInRange("stage3CooldownTicks", 1200, 0, 6000);
    public static final ConfigSpec.IntValue STAGE3_CANCEL_COOLDOWN = SECTION.comment(
                    "Shortened cooldown when OVERDRIVE is aborted by hand instead of running its timer out. 100 is 5 s.")
            .defineInRange("stage3CancelCooldownTicks", 100, 0, 6000);

    private CountdownSettings() {}
}
