package one.ruri.superflight.config.client;

import one.ruri.superflight.config.ConfigSpec;

public final class GeneralSettings {
    public static final ConfigSpec.Section SECTION =
            ConfigSpec.section("general", "Elytra Flight FX - client side effects");

    public static final ConfigSpec.BooleanValue ENABLE_SOUND = SECTION.comment(
                    "Play the wind loop sound while an overdrive stage is burning.")
            .define("enableSound", true);
    public static final ConfigSpec.BooleanValue ENABLE_FOV =
            SECTION.comment("Stretch the FOV with speed.").define("enableFov", true);
    public static final ConfigSpec.BooleanValue FOV_IN_FIRST_PERSON = SECTION.comment(
                    "Also stretch the FOV in first person. Off keeps the cockpit view flat.")
            .define("fovInFirstPerson", false);
    public static final ConfigSpec.EnumValue<FlightControlMode> FLIGHT_CONTROL_MODE = SECTION.comment(
                    "Flight controls: AIM aims the flight vector with the mouse (old feel); MANEUVER is aircraft "
                            + "style, mouse pitch + roll, A/D yaw.")
            .defineEnum("flightControlMode", FlightControlMode.REALISTIC);
    public static final ConfigSpec.BooleanValue ENABLE_FLIGHT_FEEL = SECTION.comment(
                    "Aircraft style control feel: limited turn rate with inertia and an automatic visual bank into turns.")
            .define("enableFlightFeel", true);
    public static final ConfigSpec.DoubleValue AIM_TURN_SENSITIVITY = SECTION.comment(
                    "AIM mode mouse look multiplier. 1.0 is the normal Minecraft camera sensitivity; 0.4 is the tuned "
                            + "default: the nose turns calmly enough that the hull model and the effects follow.")
            .defineInRange("aimTurnSensitivity", 0.4, 0.1, 2.0);
    public static final ConfigSpec.BooleanValue ENABLE_SHAKE =
            SECTION.comment("Camera buzz that grows with speed.").define("enableCameraShake", true);
    public static final ConfigSpec.BooleanValue ENABLE_POST_FX = SECTION.comment(
                    "Our own sonic_boom post chain (chromatic aberration + screen buzz).")
            .define("enablePostFx", true);
    public static final ConfigSpec.BooleanValue ENABLE_SONIC_BOOM =
            SECTION.comment("Play a sonic boom on every overdrive ignition.").define("enableSonicBoom", true);
    public static final ConfigSpec.BooleanValue ENABLE_DEBUG =
            SECTION.comment("Log speed / stage changes (for debugging).").define("enableDebugLog", false);
    public static final ConfigSpec.DoubleValue ABSOLUTE_SPEED_LIMIT = SECTION.comment(
                    "Speed nothing can exceed, in blocks per tick, on top of every stage ceiling. It also holds "
                            + "OVERDRIVE, however often it is chained, and the coast after it. A border dash cannot reach "
                            + "the border with a limit set. 171.5 blocks per tick is 10 Mach. 0 turns the limit off.")
            .defineInRange("absoluteSpeedLimitBlocksPerTick", 0.0, 0.0, 20000.0);

    private GeneralSettings() {}

    public enum FlightControlMode {
        POINT,
        REALISTIC;
    }
}
