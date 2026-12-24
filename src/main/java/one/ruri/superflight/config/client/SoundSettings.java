package one.ruri.superflight.config.client;

import one.ruri.superflight.config.ConfigSpec;

public final class SoundSettings {
    public static final ConfigSpec.Section SECTION =
            ConfigSpec.section("sound", "Sound volumes. Values above 1 are allowed and are the point.");

    public static final ConfigSpec.DoubleValue WIND_MIN_VOLUME = SECTION.comment(
                    "Wind volume at the stage floor (just after ignition).")
            .defineInRange("windMinVolume", 0.75, 0.0, 8.0);
    public static final ConfigSpec.DoubleValue WIND_MAX_VOLUME = SECTION.comment(
                    "Wind volume at the stage ceiling. Interpolated linearly between the two.")
            .defineInRange("windMaxVolume", 1.8, 0.0, 8.0);
    public static final ConfigSpec.DoubleValue BOOM_VOLUME_STAGE1 =
            SECTION.comment("Volume of the PUSH ignition boom.").defineInRange("boomVolumeStage1", 2.0, 0.0, 40.0);
    public static final ConfigSpec.DoubleValue BOOM_VOLUME_STAGE2 =
            SECTION.comment("Volume of the MAX ignition boom.").defineInRange("boomVolumeStage2", 6.0, 0.0, 40.0);
    public static final ConfigSpec.DoubleValue BOOM_VOLUME_CROSSING = SECTION.comment(
                    "Volume of the plain Mach 1 sonic boom.")
            .defineInRange("boomVolumeMach1Crossing", 2.2, 0.0, 40.0);
    public static final ConfigSpec.DoubleValue REMOTE_BOOM_VOLUME = SECTION.comment(
                    "Volume of another player's supersonic fly-by boom.")
            .defineInRange("remoteBoomVolume", 1.0, 0.0, 4.0);
    public static final ConfigSpec.DoubleValue REMOTE_MASTER_VOLUME = SECTION.comment(
                    "Master volume of all third person (observer side) sounds of other players: their flight loops and the boost / boom "
                            + "cues. The individual third person sliders and this master multiply each other.")
            .defineInRange("remoteMasterVolume", 1.0, 0.0, 4.0);
    public static final ConfigSpec.DoubleValue REMOTE_OD_VOLUME = SECTION.comment(
                    "Volume of another player's OVERDRIVE pass (audible to 50 km).")
            .defineInRange("remoteOdVolume", 1.0, 0.0, 4.0);
    public static final ConfigSpec.DoubleValue REMOTE_FLIGHT_VOLUME = SECTION.comment(
                    "Volume of the continuous flight loop of other players.")
            .defineInRange("remoteFlightVolume", 1.0, 0.0, 4.0);
    public static final ConfigSpec.DoubleValue REMOTE_AIR_VOLUME = SECTION.comment(
                    "Third person airflow (cruise) volume multiplier.")
            .defineInRange("remoteAirVolume", 1.0, 0.0, 4.0);
    public static final ConfigSpec.DoubleValue REMOTE_SUPER_VOLUME = SECTION.comment(
                    "Third person supersonic flight volume multiplier.")
            .defineInRange("remoteSuperVolume", 1.0, 0.0, 4.0);
    public static final ConfigSpec.BooleanValue SOUND_PROBE = SECTION.comment(
                    "Log a sound probe line every second (sound diagnostics).")
            .define("soundProbe", true);
    public static final ConfigSpec.DoubleValue VOLUME_COOLDOWN = SECTION.comment(
                    "Volume of the chime played when the OVERDRIVE cooldown finishes.")
            .defineInRange("volumeCooldownReady", 0.95, 0.0, 8.0);
    public static final ConfigSpec.DoubleValue MASTER_VOLUME = SECTION.comment(
                    "Master volume for the mod's effects and cockpit sounds. 1.0 keeps the tuned levels.")
            .defineInRange("masterVolume", 1.0, 0.0, 4.0);
    public static final ConfigSpec.DoubleValue WIND_PUSH_VOLUME =
            SECTION.comment("Wind loop volume multiplier in PUSH.").defineInRange("windPushVolume", 1.0, 0.0, 4.0);
    public static final ConfigSpec.DoubleValue WIND_MAX_VOLUME_MULT = SECTION.comment(
                    "Wind loop volume multiplier in SUPERSONIC.")
            .defineInRange("windMaxVolumeMult", 1.0, 0.0, 4.0);
    public static final ConfigSpec.DoubleValue WIND_OD_VOLUME_MULT = SECTION.comment(
                    "Wind loop volume multiplier in OVERDRIVE.")
            .defineInRange("windOverdriveVolume", 1.0, 0.0, 4.0);
    public static final ConfigSpec.DoubleValue BOOST_BOOM_VOLUME =
            SECTION.comment("Volume of the PUSH to MAX boost boom.").defineInRange("boostBoomVolume", 1.0, 0.0, 4.0);
    public static final ConfigSpec.DoubleValue CROSSING_BOOM_VOLUME = SECTION.comment(
                    "Volume of the plain Mach 1 sonic boom.")
            .defineInRange("crossingBoomVolume", 1.0, 0.0, 4.0);
    public static final ConfigSpec.DoubleValue ALARM_VOLUME = SECTION.comment(
                    "Volume of the warning beeps (overheat alarm and friends).")
            .defineInRange("alarmVolume", 1.0, 0.0, 4.0);
    public static final ConfigSpec.DoubleValue CRUISE_EDGE_VOLUME = SECTION.comment(
                    "Volume of the two-beep cue played entering / leaving the powered band.")
            .defineInRange("cruiseEdgeVolume", 1.0, 0.0, 4.0);
    public static final ConfigSpec.DoubleValue OD_IGNITION_VOLUME = SECTION.comment(
                    "Volume of the OVERDRIVE ignition boom.")
            .defineInRange("overdriveIgnitionVolume", 1.0, 0.0, 4.0);
    public static final ConfigSpec.DoubleValue OD_EXIT_VOLUME = SECTION.comment(
                    "Volume of the OVERDRIVE exit flash explosion (the bright flash that ends the burn).")
            .defineInRange("overdriveExitVolume", 1.0, 0.0, 4.0);
    public static final ConfigSpec.DoubleValue COOLDOWN_VOLUME = SECTION.comment(
                    "Volume of the overdrive cooldown-finished chime.")
            .defineInRange("cooldownReadyVolume", 1.0, 0.0, 4.0);
    public static final ConfigSpec.DoubleValue PANEL_VOLUME =
            SECTION.comment("Volume of the control panel UI sounds.").defineInRange("panelUiVolume", 1.0, 0.0, 4.0);
    public static final ConfigSpec.DoubleValue ENGINE_VOLUME = SECTION.comment(
                    "Volume of the thruster jet engine: the cruise bed, the spool up/down transition piece and the boost burst.")
            .defineInRange("engineVolume", 1.0, 0.0, 4.0);
    public static final ConfigSpec.DoubleValue JETPACK_BUILD_VOLUME = SECTION.comment(
                    "Volume of the thruster shell build / stow servo sounds: the noise the backpack makes when it "
                            + "materialises and when it folds away.")
            .defineInRange("jetpackBuildVolume", 1.0, 0.0, 4.0);
    public static final ConfigSpec.DoubleValue VOICE_VOLUME = SECTION.comment(
                    "Playback volume of the cockpit voice callouts. 1.0 is the baked asset level; values above 1 push the "
                            + "voices further forward.")
            .defineInRange("voiceVolume", 1.0, 0.0, 6.0);

    private SoundSettings() {}
}
