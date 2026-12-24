package one.ruri.superflight.config.client;

import one.ruri.superflight.config.ConfigSpec;

public final class TrailSettings {
    public static final ConfigSpec.Section SECTION =
            ConfigSpec.section("trail", "OVERDRIVE meteor look: how the trail tapers.");

    public static final ConfigSpec.DoubleValue TAIL_SHARPNESS = SECTION.comment(
                    "Exponent of the tail taper. The old 2.35 left a blunt stub behind the aircraft; 4.2 keeps the body fat "
                            + "and then collapses into a needle point. Higher is sharper and effectively shorter.")
            .defineInRange("tailSharpness", 4.2, 0.5, 24.0);
    public static final ConfigSpec.BooleanValue BLUE_FLAME = SECTION.comment(
                    "Blue variant of the OVERDRIVE flame. The heat ramp is the same, only the colours shade towards a cold "
                            + "plasma, and the head glow turns cold with it.")
            .define("blueFlame", false);
    public static final ConfigSpec.BooleanValue TELEMETRY_LOG = SECTION.comment(
                    "Write one line per tick to logs/elytra-telemetry.csv: speed, throttle key, stage, ceiling and the "
                            + "velocity vector. Used to measure the boost response; off in normal play.")
            .define("telemetryLog", false);
    public static final ConfigSpec.IntValue THEME_COLOR = SECTION.comment(
                    "Theme colour as a packed 0xRRGGBB integer. This is the main colour: the flame, the lightning, the glare, "
                            + "the darkening overlay and the blue family of the HUD are all derived from it. Default 0x5AA0FF is the "
                            + "blue the effects were tuned against; 0xFF8A2A is the orange set.")
            .defineInRange("themeColor", 5939455, 0, 16777215);
    public static final ConfigSpec.IntValue THEME_TEXT_COLOR = SECTION.comment(
                    "Text colour as a packed 0xRRGGBB integer. The HUD palette has two base colours: the main theme colour above drives the "
                            + "blue accents and every effect, while this one drives the white / near neutral readouts (speed, altitude and friends). "
                            + "It does not touch the flame or the other effects. Default 0xFFFFFF is the white the HUD was authored with.")
            .defineInRange("themeTextColor", 16777215, 0, 16777215);
    public static final ConfigSpec.DoubleValue TAIL_LENGTH = SECTION.comment(
                    "Length multiplier for the fire trail, so the sharper tail can still reach back.")
            .defineInRange("tailLength", 1.15, 0.1, 6.0);
    public static final ConfigSpec.DoubleValue ABERRATION = SECTION.comment(
                    "Radial chromatic aberration strength in OVERDRIVE. 0 disables it.")
            .defineInRange("aberrationStrength", 1.0, 0.0, 8.0);
    public static final ConfigSpec.DoubleValue GRAIN = SECTION.comment(
                    "Film grain over the OVERDRIVE picture, applied in the same pass as the aberration. 0 disables it, 0.05 is a "
                            + "light print texture, higher gets noisy.")
            .defineInRange("grainStrength", 0.05, 0.0, 1.0);
    public static final ConfigSpec.DoubleValue AURA_SIZE = SECTION.comment(
                    "Size multiplier for the subsonic and PUSH/MAX airflow flame around the aircraft. 1.0 is the tuned default.")
            .defineInRange("auraSize", 1.0, 0.1, 6.0);
    public static final ConfigSpec.DoubleValue EFFECT_OFFSET_X = SECTION.comment(
                    "Horizontal offset of the supersonic airflow and the thermal barrier heat flow, in blocks. Shared by both effects.")
            .defineInRange("effectOffsetX", 0.0, -4.0, 4.0);
    public static final ConfigSpec.DoubleValue EFFECT_OFFSET_Y = SECTION.comment(
                    "Vertical offset of the supersonic airflow and the thermal barrier heat flow, in blocks. Shared by both effects.")
            .defineInRange("effectOffsetY", 0.0, -4.0, 4.0);
    public static final ConfigSpec.DoubleValue EFFECT_OFFSET_Z = SECTION.comment(
                    "Depth offset of the supersonic airflow and the thermal barrier heat flow, in blocks. Shared by both effects.")
            .defineInRange("effectOffsetZ", 0.0, -4.0, 4.0);
    public static final ConfigSpec.DoubleValue AURA_DENSITY = SECTION.comment(
                    "Opacity multiplier for that airflow flame. Higher is a thicker sheet of air.")
            .defineInRange("auraDensity", 1.0, 0.0, 8.0);
    public static final ConfigSpec.DoubleValue DECEL_CLOUD_SIZE = SECTION.comment(
                    "Size multiplier for the two condensation puffs thrown while OVERDRIVE decelerates. 1.0 is the tuned "
                            + "default (0.50 then 0.30 of a standard crossing cloud).")
            .defineInRange("decelCloudSize", 1.0, 0.05, 6.0);
    public static final ConfigSpec.DoubleValue DECEL_CLOUD_VOLUME = SECTION.comment(
                    "Volume multiplier for the two low pitched boom sounds that go with those puffs. 0 silences the deceleration puffs only.")
            .defineInRange("decelPuffVolume", 1.0, 0.0, 8.0);

    private TrailSettings() {}
}
