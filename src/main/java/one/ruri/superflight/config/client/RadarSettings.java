package one.ruri.superflight.config.client;

import one.ruri.superflight.config.ConfigSpec;

public final class RadarSettings {
    public static final ConfigSpec.Section SECTION = ConfigSpec.section("radar");

    public static final ConfigSpec.BooleanValue ENABLE_RADAR =
            SECTION.comment("Show the tactical radar HSD widget.").define("enableRadar", true);
    public static final ConfigSpec.BooleanValue RADAR_ALWAYS_SHOW =
            SECTION.comment("Keep the radar visible even when not flying.").define("radarAlwaysShow", false);
    public static final ConfigSpec.EnumValue<RadarCorner> RADAR_CORNER =
            SECTION.comment("Screen corner the radar anchors to.").defineEnum("radarCorner", RadarCorner.TOP_RIGHT);
    public static final ConfigSpec.IntValue RADAR_SIZE =
            SECTION.comment("Radar diameter in GUI pixels.").defineInRange("radarSize", 104, 64, 180);
    public static final ConfigSpec.DoubleValue RADAR_OPACITY =
            SECTION.comment("Radar widget opacity.").defineInRange("radarOpacity", 0.85, 0.25, 1.0);
    public static final ConfigSpec.DoubleValue RADAR_RANGE_SCALE =
            SECTION.comment("Radar range scale multiplier.").defineInRange("radarRangeScale", 1.0, 0.4, 2.5);
    public static final ConfigSpec.BooleanValue RADAR_TERRAIN =
            SECTION.comment("Render terrain and contours inside the radar.").define("radarTerrain", true);
    public static final ConfigSpec.BooleanValue RADAR_BLIPS =
            SECTION.comment("Render pilot blips on the radar.").define("radarBlips", true);
    public static final ConfigSpec.BooleanValue RADAR_COORDINATES =
            SECTION.comment("Show the player coordinates under the radar.").define("radarCoordinates", true);
    public static final ConfigSpec.BooleanValue RADAR_RANGE_LABEL =
            SECTION.comment("Show the radar range under the radar.").define("radarRangeLabel", true);

    private RadarSettings() {}

    public enum RadarCorner {
        TOP_RIGHT,
        TOP_LEFT,
        BOTTOM_RIGHT,
        BOTTOM_LEFT;
    }
}
