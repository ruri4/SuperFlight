package one.ruri.superflight.config.client;

import one.ruri.superflight.config.ConfigSpec;

public final class CameraSettings {
    public static final ConfigSpec.Section SECTION = ConfigSpec.section(
            "camera",
            "Camera feature: the cycle key (default C) switches between off, shoulder, chase, flyby and orbit.");

    public static final ConfigSpec.DoubleValue CAMERA_SHOULDER_DISTANCE =
            SECTION.defineInRange("camShoulderDistance", 4.0, 1.0, 12.0);
    public static final ConfigSpec.DoubleValue CAMERA_SHOULDER_SIDE =
            SECTION.defineInRange("camShoulderSide", 1.1, -4.0, 4.0);
    public static final ConfigSpec.DoubleValue CAMERA_SHOULDER_HEIGHT =
            SECTION.defineInRange("camShoulderHeight", 0.7, -3.0, 3.0);
    public static final ConfigSpec.DoubleValue CAMERA_CHASE_DISTANCE =
            SECTION.defineInRange("camChaseDistance", 7.0, 2.0, 20.0);
    public static final ConfigSpec.DoubleValue CAMERA_CHASE_HEIGHT =
            SECTION.defineInRange("camChaseHeight", 2.0, 0.0, 10.0);
    public static final ConfigSpec.DoubleValue CAMERA_CHASE_SMOOTH =
            SECTION.defineInRange("camChaseSmooth", 0.35, 0.0, 1.0);
    public static final ConfigSpec.DoubleValue CAMERA_FLYBY_DISTANCE =
            SECTION.defineInRange("camFlybyDistance", 40.0, 10.0, 160.0);
    public static final ConfigSpec.DoubleValue CAMERA_FLYBY_SLOW =
            SECTION.defineInRange("camFlybySlow", 0.97, 0.5, 0.999);
    public static final ConfigSpec.DoubleValue CAMERA_ZOOM_STEP = SECTION.comment(
                    "Zoom step per press of the zoom keys, in zoom multiplier units: 0.5 walks 1.00 -> 1.50 -> 2.00 ... "
                            + "up to camZoomMax. The old multiplicative step was replaced by this.")
            .defineInRange("camZoomStep", 0.5, 0.1, 2.0);
    public static final ConfigSpec.DoubleValue CAMERA_ZOOM_SMOOTH_SECONDS = SECTION.comment(
                    "Seconds the camera distance takes to glide to a new zoom value, so a press reads as a "
                            + "smooth pull instead of a jump. 0 snaps instantly (old behaviour).")
            .defineInRange("camZoomSmoothSeconds", 0.22, 0.0, 2.0);
    public static final ConfigSpec.DoubleValue CAMERA_ZOOM_MAX = SECTION.comment(
                    "Highest zoom multiplier the shoulder and chase views can reach. 12 pulled the camera too far (the "
                            + "model left the frame); 6 keeps the whole aircraft and its effects in shot.")
            .defineInRange("camZoomMax", 6.0, 1.0, 12.0);
    public static final ConfigSpec.DoubleValue CAMERA_ZOOM_LEVEL = SECTION.comment(
                    "Saved zoom multiplier, 1.0 = default. Written by the zoom keys and kept across restarts and config "
                            + "resets, exactly like the key bindings.")
            .defineInRange("camZoomLevel", 1.0, 1.0, 12.0);
    public static final ConfigSpec.DoubleValue OD_METEOR_SHAKE = SECTION.comment(
                    "OVERDRIVE meteor shake: how many blocks the meteor head and its cross star jitter at high frequency "
                            + "while the burn runs. 0 turns it off. This is the effect itself shaking, on top of the camera buzz.")
            .defineInRange("odMeteorShake", 0.6, 0.0, 5.0);
    public static final ConfigSpec.BooleanValue OD_SHAKE = SECTION.comment(
                    "OVERDRIVE shake master switch: camera buzz, ignition punch and the meteor's own shaking. Off since 1.0.0; "
                            + "the individual values are kept so it can be switched back on.")
            .define("odShake", false);
    public static final ConfigSpec.DoubleValue BURNOUT_FOV_BONUS = SECTION.comment(
                    "Extra FOV multiplier halfway through the five second view change "
                            + "after OVERDRIVE burns out. 0.06 is a slight widening; 0 keeps the old curve.")
            .defineInRange("burnoutFovBonus", 0.06, 0.0, 1.0);

    private CameraSettings() {}
}
