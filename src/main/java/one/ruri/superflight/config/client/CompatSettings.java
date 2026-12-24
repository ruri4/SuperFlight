package one.ruri.superflight.config.client;

import one.ruri.superflight.config.ConfigSpec;

public final class CompatSettings {
    public static final ConfigSpec.Section SECTION = ConfigSpec.section(
            "compat",
            "Modpack / compatibility switches. Every default keeps the mod exactly as it ships; a pack turns a layer off only when "
                    + "another mod already owns that job (e.g. Do a Barrel Roll owns the flight physics, CMDCam owns the camera). See "
                    + "docs/MODPACK_API.md.");

    public static final ConfigSpec.BooleanValue ENABLE_CAMERA_OVERRIDES = SECTION.comment(
                    "Let Superflight own the camera (chase / shoulder / orbit / camera distance / camera roll / "
                            + "hand bob). Off hands the camera back to vanilla and other camera mods.")
            .define("enableCameraOverrides", true);
    public static final ConfigSpec.BooleanValue ENABLE_FLIGHT_PHYSICS = SECTION.comment(
                    "EXPERIMENTAL: drive the flight with Superflight's own physics. Off leaves the movement to vanilla or another "
                            + "flight mod and only keeps the visual + HUD layers, which then read the ordinary fall-flying state that the other "
                            + "mod provides. Hover / cruise / the stage buttons are not driven in this mode. See docs/MODPACK_API.md.")
            .define("enableFlightPhysics", true);
    public static final ConfigSpec.BooleanValue REQUIRE_DRIVE_UNIT = SECTION.comment(
                    "EXPERIMENTAL: require the Mach Drive Unit to be worn for the flight systems. Off lets a modpack grant the flight "
                            + "through its own progression gear (the visuals and HUD then work without the unit).")
            .define("requireDriveUnit", true);
    public static final ConfigSpec.BooleanValue ENABLE_VOICE_CALLOUTS = SECTION.comment(
                    "Play the spoken cockpit voice callouts (autopilot, pull up, bingo fuel, ...).")
            .define("enableVoiceCallouts", true);
    public static final ConfigSpec.BooleanValue ENABLE_CONTROL_PANEL = SECTION.comment(
                    "Allow opening the control panel / HUD editor / effect editor with their keys.")
            .define("enableControlPanel", true);
    public static final ConfigSpec.BooleanValue ENABLE_ONBOARDING =
            SECTION.comment("Show the first launch onboarding / setup screen.").define("enableOnboarding", true);

    private CompatSettings() {}
}
