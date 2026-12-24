package one.ruri.superflight.config.client;

import one.ruri.superflight.config.ConfigSpec;

public final class CockpitSettings {
    public static final ConfigSpec.Section SECTION = ConfigSpec.section(
            "cockpit",
            "Cockpit window. In first person the fire and the condensation wrap around the camera, and the middle of the screen is "
                    + "exactly where they are densest. These carve one feathered hole out of the centre instead of thinning the whole "
                    + "effect, so the plume still frames the view but stops covering it. The hole is only applied in first person.");

    public static final ConfigSpec.DoubleValue HOLE_RADIUS = SECTION.comment(
                    "Radius of the clear window, in half screen heights. 0.34 is roughly the middle third of the screen. 0 "
                            + "turns the window off.")
            .defineInRange("holeRadius", 0.34, 0.0, 3.0);
    public static final ConfigSpec.DoubleValue HOLE_FEATHER = SECTION.comment(
                    "Width of the soft edge around the window. Bigger is a gentler transition.")
            .defineInRange("holeFeather", 0.36, 0.01, 3.0);
    public static final ConfigSpec.DoubleValue HOLE_MIN = SECTION.comment(
                    "How much of the effect survives in the very centre. 0.15 keeps a faint haze so the middle is clear but not "
                            + "empty; 0 is a fully clean window; 1 disables the cut.")
            .defineInRange("holeMinDensity", 0.15, 0.0, 1.0);
    public static final ConfigSpec.BooleanValue HOLE_SPHERE_ENABLED = SECTION.comment(
                    "Carve a spherical window through the OVERDRIVE fireball around the pilot, so the model shows through the flame in "
                            + "third person. The flame still wraps the body, it is just thinner inside that ball. Only the OVERDRIVE fireball "
                            + "gets it: the transonic clouds and the MAX aura are left alone.")
            .define("sphereWindow", true);
    public static final ConfigSpec.DoubleValue HOLE_SPHERE_RADIUS = SECTION.comment(
                    "Radius of that ball, in blocks. A Steve is 1.8 tall and 0.6 wide, so 0.90 only just covers the "
                            + "body; 1.45 opens a visible window around it with room to spare.")
            .defineInRange("sphereRadius", 1.45, 0.1, 6.0);
    public static final ConfigSpec.DoubleValue HOLE_SPHERE_FEATHER = SECTION.comment(
                    "Thickness of the soft rim around the ball. Bigger blends the window into the fire more gently.")
            .defineInRange("sphereFeather", 0.25, 0.01, 4.0);
    public static final ConfigSpec.DoubleValue HOLE_SPHERE_MIN = SECTION.comment(
                    "How much fire survives inside the ball. 0.30 is a see through haze, 0.45 keeps more heat, 1.0 disables the cut.")
            .defineInRange("sphereMinDensity", 0.3, 0.0, 1.0);

    private CockpitSettings() {}
}
