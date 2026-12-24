package one.ruri.superflight;

import java.util.List;
import java.util.function.BooleanSupplier;
import one.ruri.superflight.config.ConfigSpec;
import one.ruri.superflight.config.ConfigStore;
import one.ruri.superflight.config.client.CameraSettings;
import one.ruri.superflight.config.client.ChunkSkipSettings;
import one.ruri.superflight.config.client.CockpitSettings;
import one.ruri.superflight.config.client.CompatSettings;
import one.ruri.superflight.config.client.ConfigMigrations;
import one.ruri.superflight.config.client.CountdownSettings;
import one.ruri.superflight.config.client.CruiseSettings;
import one.ruri.superflight.config.client.EffectSettings;
import one.ruri.superflight.config.client.GeneralSettings;
import one.ruri.superflight.config.client.HotkeySettings;
import one.ruri.superflight.config.client.HudSettings;
import one.ruri.superflight.config.client.ImpactSettings;
import one.ruri.superflight.config.client.ManeuverSettings;
import one.ruri.superflight.config.client.OverdriveSettings;
import one.ruri.superflight.config.client.PhysicsSettings;
import one.ruri.superflight.config.client.RadarSettings;
import one.ruri.superflight.config.client.SoundSettings;
import one.ruri.superflight.config.client.SpeedSettings;
import one.ruri.superflight.config.client.Stage3Settings;
import one.ruri.superflight.config.client.StageFxSettings;
import one.ruri.superflight.config.client.TrailSettings;
import org.slf4j.Logger;

/** The client settings, listed in the order they appear in the config file. */
public final class FxConfig {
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
    private static final Logger LOG = ModLog.forClass(FxConfig.class);

    private FxConfig() {}

    public static void onLoaded() {
        ConfigMigrations.migrateDefaults();
    }

    public static <T> boolean setValue(ConfigSpec.ConfigValue<T> value, T newValue) {
        try {
            value.set(newValue);
            return true;
        } catch (RuntimeException error) {
            LOG.warn("config value not persisted (the second game client may hold the file): {}", error.toString());
            return false;
        }
    }

    public static boolean saveClient() {
        return ConfigStore.save();
    }

    /** Holds the settings that change flight performance at their defaults while the condition is true. */
    public static void lockFlightTuning(BooleanSupplier condition) {
        for (ConfigSpec.ConfigValue<?> value : List.of(
                PhysicsSettings.ACCEL_MULTIPLIER,
                CruiseSettings.CRUISE_MAX,
                CruiseSettings.CRUISE_ACCEL,
                OverdriveSettings.STAGE1_MAX,
                OverdriveSettings.STAGE2_MAX,
                Stage3Settings.STAGE3_MAX,
                GeneralSettings.ABSOLUTE_SPEED_LIMIT,
                PhysicsSettings.DOWNSHIFT_DECEL_KMH_PER_SEC,
                Stage3Settings.OVERDRIVE_ARM_RATIO,
                PhysicsSettings.THRUST_PUSH_N,
                PhysicsSettings.THRUST_MAX_N,
                PhysicsSettings.THRUST_OVERDRIVE_N,
                PhysicsSettings.MASS_KG,
                PhysicsSettings.DRAG_AREA_M2,
                PhysicsSettings.COAST_DRAG_MULTIPLIER,
                PhysicsSettings.AIR_THINNING_BLOCKS,
                PhysicsSettings.AIR_THINNING_START,
                PhysicsSettings.AIR_MIN_DENSITY,
                PhysicsSettings.GRAVITY_MS,
                ChunkSkipSettings.DRAG_DELAY_TICKS,
                PhysicsSettings.HOVER_SPEED,
                PhysicsSettings.HOVER_SPRINT_MULT,
                PhysicsSettings.CRUISE_LAUNCH_SPEED,
                Stage3Settings.STAGE3_ACCEL_KMH_PER_SEC,
                Stage3Settings.STAGE3_DURATION,
                CountdownSettings.STAGE3_COOLDOWN,
                CountdownSettings.STAGE3_CANCEL_COOLDOWN,
                ManeuverSettings.MANEUVER_PITCH_RATE,
                ManeuverSettings.MANEUVER_ROLL_RATE,
                ManeuverSettings.MANEUVER_YAW_RATE,
                ManeuverSettings.MANEUVER_VELOCITY_ALIGN,
                ManeuverSettings.MANEUVER_BRAKE_DECAY,
                ManeuverSettings.MANEUVER_BRAKE_LINEAR)) {
            value.lockWhen(condition);
        }
    }
}
