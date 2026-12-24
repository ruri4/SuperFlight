package one.ruri.superflight.config.client;

import one.ruri.superflight.config.ConfigSpec;

public final class HotkeySettings {
    public static final ConfigSpec.Section SECTION = ConfigSpec.section(
            "hotkeys",
            "Custom hotkeys. Format: S:k21 single key, C:k224+k21 combination held together, M:k21x3@250 three presses inside 250 "
                    + "ms; empty means unbound. k<code> is an SDL scancode (k21 is R), m<button> a mouse button.");

    public static final ConfigSpec.ConfigValue<String> BIND_PANEL =
            SECTION.comment("Control panel key (default R).").define("bindPanel", "S:k21");
    public static final ConfigSpec.ConfigValue<String> BIND_BOOST =
            SECTION.comment("Thruster BOOST key (default V).").define("bindBoost", "S:k25");
    public static final ConfigSpec.ConfigValue<String> BIND_AUTOPILOT =
            SECTION.comment("Autopilot toggle. Unbound by default.").define("bindAutopilot", "");
    public static final ConfigSpec.ConfigValue<String> BIND_SPEED_LOCK =
            SECTION.comment("Speed lock toggle. Unbound by default.").define("bindSpeedLock", "");
    public static final ConfigSpec.ConfigValue<String> BIND_CAM_DISTANCE = SECTION.comment(
                    "Camera distance adjust: one key cycles the shoulder/chase zoom 1.00 -> 1.50 -> ... -> 6.00 -> 1.00 (default B).")
            .define("bindCameraDistance", "S:k5");
    public static final ConfigSpec.ConfigValue<String> BIND_DOWNSHIFT = SECTION.comment(
                    "Thruster DOWNSHIFT key: steps down one stage smoothly without dropping into hover (default X).")
            .define("bindDownshift", "S:k27");
    public static final ConfigSpec.ConfigValue<String> BIND_PITCH_POS = SECTION.comment(
                    "Flight pitch + (nose down). Empty: mouse axis only (default Y).")
            .define("bindPitchPos", "");
    public static final ConfigSpec.ConfigValue<String> BIND_PITCH_NEG =
            SECTION.comment("Flight pitch - (nose up).").define("bindPitchNeg", "");
    public static final ConfigSpec.ConfigValue<String> BIND_ROLL_POS = SECTION.comment(
                    "Flight roll + (roll right). Empty: mouse axis only (default X).")
            .define("bindRollPos", "");
    public static final ConfigSpec.ConfigValue<String> BIND_ROLL_NEG =
            SECTION.comment("Flight roll - (roll left).").define("bindRollNeg", "");
    public static final ConfigSpec.ConfigValue<String> BIND_YAW_POS =
            SECTION.comment("Flight yaw + (left). Default A.").define("bindYawPos", "S:k4");
    public static final ConfigSpec.ConfigValue<String> BIND_YAW_NEG =
            SECTION.comment("Flight yaw - (right). Default D.").define("bindYawNeg", "S:k7");
    public static final ConfigSpec.ConfigValue<String> BIND_THROTTLE_POS =
            SECTION.comment("Throttle up. Default W.").define("bindThrottlePos", "S:k26");
    public static final ConfigSpec.ConfigValue<String> BIND_THROTTLE_NEG = SECTION.comment(
                    "Throttle down / air brake / OVERDRIVE cancel at idle. Default S.")
            .define("bindThrottleNeg", "S:k22");
    public static final ConfigSpec.ConfigValue<String> BIND_PITCH_MOUSE = SECTION.comment(
                    "Mouse axis feeding pitch: empty, X, Y, -X or -Y. Default Y.")
            .define("mousePitch", "Y");
    public static final ConfigSpec.ConfigValue<String> BIND_ROLL_MOUSE = SECTION.comment(
                    "Mouse axis feeding roll: empty, X, Y, -X or -Y. Default X.")
            .define("mouseRoll", "X");
    public static final ConfigSpec.ConfigValue<String> BIND_YAW_MOUSE = SECTION.comment(
                    "Mouse axis feeding yaw: empty, X, Y, -X or -Y. Default none.")
            .define("mouseYaw", "");
    public static final ConfigSpec.ConfigValue<String> BIND_THROTTLE_MOUSE = SECTION.comment(
                    "Mouse axis feeding the throttle lever: empty, X, Y, -X or -Y. Default none.")
            .define("mouseThrottle", "");

    private HotkeySettings() {}
}
