package one.ruri.superflight.config.client;

import one.ruri.superflight.config.ConfigSpec;

/** The client settings, listed in the order they appear in the config file. */
public final class ClientConfig {
    public static final ConfigSpec SPEC = ConfigSpec.of(
            GeneralSettings.SECTION,
            SpeedSettings.SECTION,
            PhysicsSettings.SECTION,
            ChunkSkipSettings.SECTION.with(CameraSettings.SECTION),
            CruiseSettings.SECTION,
            ManeuverSettings.SECTION,
            StageFxSettings.SECTION,
            CockpitSettings.SECTION,
            TrailSettings.SECTION,
            CountdownSettings.SECTION,
            ImpactSettings.SECTION,
            SoundSettings.SECTION,
            HotkeySettings.SECTION,
            OverdriveSettings.SECTION.with(Stage3Settings.SECTION),
            HudSettings.SECTION,
            RadarSettings.SECTION,
            EffectSettings.SECTION,
            CompatSettings.SECTION,
            ConfigMigrations.SECTION);

    private ClientConfig() {}
}
