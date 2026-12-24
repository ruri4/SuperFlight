package one.ruri.superflight.config.client;

import one.ruri.superflight.config.ConfigSpec;

public final class ManeuverSettings {
    public static final ConfigSpec.Section SECTION = ConfigSpec.section(
            "maneuver",
            "Maneuver flight: the aircraft style control feel of the REALISTIC control mode. Every value is read on the tick it is "
                    + "used, so moving a slider changes the feel immediately; the config screen shows pilot units (deg/s, deg, %, 1/s) while "
                    + "this file stores tick units.");

    public static final ConfigSpec.DoubleValue MANEUVER_PITCH_RATE = SECTION.comment(
                    "Max body pitch rate in radians per tick. 0.09 is about 103 deg/s.")
            .defineInRange("maxPitchRate", 0.09, 0.01, 0.3);
    public static final ConfigSpec.DoubleValue MANEUVER_YAW_RATE = SECTION.comment(
                    "Max body yaw rate in radians per tick. 0.032 is about 37 deg/s.")
            .defineInRange("maxYawRate", 0.032, 0.003, 0.15);
    public static final ConfigSpec.DoubleValue MANEUVER_ROLL_RATE = SECTION.comment(
                    "Max body roll rate in radians per tick. 0.15 is about 172 deg/s.")
            .defineInRange("maxRollRate", 0.15, 0.02, 0.4);
    public static final ConfigSpec.DoubleValue MANEUVER_STICK_SENSITIVITY = SECTION.comment(
                    "Mouse travel (degrees per tick) that counts as one unit of stick deflection. 0.22 means "
                            + "about 4.5 degrees of travel reaches full stick.")
            .defineInRange("stickSensitivity", 0.22, 0.03, 1.0);
    public static final ConfigSpec.DoubleValue MANEUVER_ROLL_SENSITIVITY = SECTION.comment(
                    "Extra multiplier on the roll stick only, so roll can be made heavier or lighter than pitch "
                            + "without touching the rate limits.")
            .defineInRange("rollSensitivity", 1.0, 0.1, 3.0);
    public static final ConfigSpec.DoubleValue MANEUVER_ROLL_DEADZONE = SECTION.comment(
                    "Roll input deadzone in degrees of mouse travel per tick.")
            .defineInRange("rollDeadzoneDegrees", 0.45, 0.0, 3.0);
    public static final ConfigSpec.DoubleValue MANEUVER_PITCH_DEADZONE = SECTION.comment(
                    "Pitch input deadzone in degrees of mouse travel per tick.")
            .defineInRange("pitchDeadzoneDegrees", 0.4, 0.0, 3.0);
    public static final ConfigSpec.DoubleValue MANEUVER_STICK_CURVE = SECTION.comment(
                    "Stick response exponent. 1.0 is linear; higher values make small movements gentler and the middle of the range finer.")
            .defineInRange("stickCurve", 1.35, 1.0, 3.0);
    public static final ConfigSpec.DoubleValue MANEUVER_STICK_ATTACK = SECTION.comment(
                    "Fraction of the target stick position reached per tick while pushing away from centre. 1.0 is instant.")
            .defineInRange("stickAttack", 0.5, 0.05, 1.0);
    public static final ConfigSpec.DoubleValue MANEUVER_STICK_RELEASE = SECTION.comment(
                    "Fraction of the target stick position reached per tick while returning to centre.")
            .defineInRange("stickRelease", 0.22, 0.05, 1.0);
    public static final ConfigSpec.DoubleValue MANEUVER_RATE_RESPONSE = SECTION.comment(
                    "How quickly the body rate chases the commanded rate, per tick. Higher is snappier, lower is heavier.")
            .defineInRange("rateResponse", 0.32, 0.05, 1.0);
    public static final ConfigSpec.DoubleValue MANEUVER_RATE_DAMPING = SECTION.comment(
                    "Body rate damping multiplier applied per tick on an axis with no input. 1.0 keeps the rate, lower values settle faster.")
            .defineInRange("rateDamping", 0.96, 0.8, 1.0);
    public static final ConfigSpec.DoubleValue MANEUVER_CROSS_BAND = SECTION.comment(
                    "Half width of the cross axis gating band. Inside the band both axes pass through; towards the "
                            + "edges the smaller axis is muted.")
            .defineInRange("crossDeadzoneBand", 0.1, 0.0, 0.5);
    public static final ConfigSpec.DoubleValue MANEUVER_CROSS_MUTE = SECTION.comment(
                    "How strongly the smaller axis is muted at the edge of the gating band.")
            .defineInRange("crossDeadzoneMute", 0.96, 0.0, 1.0);
    public static final ConfigSpec.BooleanValue MANEUVER_AXIS_EXCLUSIVE = SECTION.comment(
                    "Axis mutual exclusion: with this on only the stronger of pitch and roll is passed through, so "
                            + "the two axes can never fight each other. Off keeps the softer gating band above (both axes "
                            + "pass near the cross, the weaker one is muted towards the edges).")
            .define("axisExclusive", false);
    public static final ConfigSpec.BooleanValue MANEUVER_HEAD_FREEZE_YAW = SECTION.comment(
                    "With this on the rendered head keeps looking along the body in the realistic takeover: the "
                            + "yaw/pitch steering no longer turns the head left and right.")
            .define("maneuverHeadFreezeYaw", true);
    public static final ConfigSpec.DoubleValue MANEUVER_HEAD_PITCH_LIMIT = SECTION.comment(
                    "Maximum head pitch in degrees while flying realistically. The head animation used to slam "
                            + "into the up/down stops; 90 disables the limit.")
            .defineInRange("maneuverHeadPitchLimit", 25.0, 0.0, 90.0);
    public static final ConfigSpec.BooleanValue MANEUVER_YSM_MODEL_FLIP = SECTION.comment(
                    "Flip the third person model orientation by 180 degrees when Yes Steve Model is installed. YSM "
                            + "custom models are modelled facing the opposite way from the vanilla player model, so "
                            + "without this the pilot's face points at the camera in the back view.")
            .define("ysmModelFlip", true);
    public static final ConfigSpec.BooleanValue MANEUVER_YSM_PRONE = SECTION.comment(
                    "With the YSM glide animations muted the model keeps its idle standing pose. This tips it 90 degrees forward so the "
                            + "pilot lies prone along the flight direction instead of standing in mid air.")
            .define("ysmPronePose", true);
    public static final ConfigSpec.BooleanValue MANEUVER_YSM_MUTE_ANIM = SECTION.comment(
                    "Mute Yes Steve Model's glide / jump animation conditions while the unit is flying. Off keeps "
                            + "the model's own elytra flight pose (the reactive lean/turn animations are part of that "
                            + "pose); on replaces it with the idle pose plus the prone tip above.")
            .define("ysmMuteGlideAnim", false);
    public static final ConfigSpec.BooleanValue MANEUVER_YSM_NEUTRAL_GLIDE = SECTION.comment(
                    "Pin YSM's glide pose variables (head yaw, head pitch, elytra_rot_z) to neutral while the unit is flying. Keeps the "
                            + "elytra flight pose but removes the extra side lean and the climb/dive pitch built out of those variables.")
            .define("ysmNeutralGlideVars", true);
    public static final ConfigSpec.DoubleValue MANEUVER_VELOCITY_ALIGN = SECTION.comment(
                    "Fraction per tick the velocity vector is pulled towards the nose. 0 keeps the momentum, 1 "
                            + "makes the aircraft fly exactly where it points.")
            .defineInRange("velocityAlign", 0.2, 0.0, 1.0);
    public static final ConfigSpec.DoubleValue MANEUVER_BRAKE_DECAY =
            SECTION.comment("Air brake (S) exponential decay per tick.").defineInRange("brakeDecay", 0.985, 0.5, 1.0);
    public static final ConfigSpec.DoubleValue MANEUVER_BRAKE_LINEAR = SECTION.comment(
                    "Air brake (S) constant speed loss per tick, on top of the decay.")
            .defineInRange("brakeLinear", 0.01, 0.0, 0.5);
    public static final ConfigSpec.DoubleValue MANEUVER_CAMERA_SMOOTHING = SECTION.comment(
                    "Camera attitude smoothing in 1/s. 16 is the tuned baseline; lower is floatier, higher locks "
                            + "the camera to the attitude more directly.")
            .defineInRange("cameraSmoothing", 16.0, 2.0, 60.0);
    public static final ConfigSpec.DoubleValue MANEUVER_CAMERA_ROLL_GAIN = SECTION.comment(
                    "How much of the aircraft roll the camera takes. 1.0 is the full roll, 0 keeps the horizon flat.")
            .defineInRange("cameraRollGain", 1.0, 0.0, 1.5);
    public static final ConfigSpec.IntValue MANEUVER_HOVER_DOUBLE_TAP_TICKS = SECTION.comment(
                    "Max ticks between the two jump presses that make the hover gesture. 6 ticks is 0.3 s.")
            .defineInRange("hoverDoubleTapTicks", 6, 2, 20);

    private ManeuverSettings() {}
}
