package one.ruri.superflight.config.client;

import java.util.Objects;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.config.ConfigSpec;
import one.ruri.superflight.config.ConfigStore;
import org.slf4j.Logger;

/** Moves the defaults of older config files to the current ones. */
public final class ConfigMigrations {
    private static final Logger LOG = ModLog.forClass(ConfigMigrations.class);
    private static final int CURRENT_CONFIG_REVISION = 26;
    public static final ConfigSpec.Section SECTION = ConfigSpec.section(
            "internal",
            "Internal: bumped whenever the mod migrates defaults, so an old config file follows the new envelope without the player "
                    + "deleting it.");

    public static final ConfigSpec.IntValue CONFIG_REVISION = SECTION.comment(
                    "Configuration revision. On start the mod rewrites only the defaults it changed in a newer revision "
                            + "(logged), and leaves every other key - including your own edits - untouched. Do not edit by hand.")
            .defineInRange("configRevision", CURRENT_CONFIG_REVISION, 0, 100000);

    private ConfigMigrations() {}

    public static void migrateDefaults() {
        int revision = CONFIG_REVISION.get();
        if (revision < CURRENT_CONFIG_REVISION) {
            try {
                if (revision < 2) {
                    applyDefault("thrustMaxN", PhysicsSettings.THRUST_MAX_N, 9730.0);
                    applyDefault("dragAreaM2", PhysicsSettings.DRAG_AREA_M2, 0.015);
                }

                if (revision < 3) {
                    applyDefault("dragAreaM2", PhysicsSettings.DRAG_AREA_M2, 0.011);
                    applyDefault("thrustMaxN", PhysicsSettings.THRUST_MAX_N, 7138.0);
                    applyDefault("stage3AccelKmhPerSec", Stage3Settings.STAGE3_ACCEL_KMH_PER_SEC, 2301.0);
                    applyDefault("brakeDecay", ManeuverSettings.MANEUVER_BRAKE_DECAY, 0.985);
                    applyDefault("brakeLinear", ManeuverSettings.MANEUVER_BRAKE_LINEAR, 0.01);
                }

                if (revision < 4) {
                    applyDefault("dragAreaM2", PhysicsSettings.DRAG_AREA_M2, 0.011);
                    applyDefault("thrustMaxN", PhysicsSettings.THRUST_MAX_N, 7138.0);
                    applyDefault("stage3AccelKmhPerSec", Stage3Settings.STAGE3_ACCEL_KMH_PER_SEC, 2301.0);
                    applyDefault("brakeDecay", ManeuverSettings.MANEUVER_BRAKE_DECAY, 0.985);
                    applyDefault("brakeLinear", ManeuverSettings.MANEUVER_BRAKE_LINEAR, 0.01);
                }

                if (revision < 5) {
                    applyDefault("stage3AccelKmhPerSec", Stage3Settings.STAGE3_ACCEL_KMH_PER_SEC, 2301.0);
                }

                if (revision < 6) {
                    applyDefault("stage3CooldownTicks", CountdownSettings.STAGE3_COOLDOWN, 600);
                }

                if (revision < 7) {
                    applyDefault("dragAreaM2", PhysicsSettings.DRAG_AREA_M2, 0.003963);
                    applyDefault("thrustMaxN", PhysicsSettings.THRUST_MAX_N, 7138.0);
                }

                if (revision < 8) {
                    applyDefault("cruiseMaxBlocksPerTick", CruiseSettings.CRUISE_MAX, 2.9167);
                    applyDefault("cruiseAccelBlocksPerTickSq", CruiseSettings.CRUISE_ACCEL, 0.007);
                    applyDefault("thrustPushN", PhysicsSettings.THRUST_PUSH_N, 600.0);
                }

                if (revision < 9) {
                    applyDefault("cruiseMaxBlocksPerTick", CruiseSettings.CRUISE_MAX, 4.4444);
                    applyDefault("cruiseAccelBlocksPerTickSq", CruiseSettings.CRUISE_ACCEL, 0.0175);
                    applyDefault("thrustPushN", PhysicsSettings.THRUST_PUSH_N, 1400.0);
                }

                if (revision < 10) {
                    applyDefault(
                            "testShrinkClientRenderDistance",
                            ChunkSkipSettings.TEST_SHRINK_CLIENT_RENDER_DISTANCE,
                            true);
                    applyDefault(
                            "testShrinkServerViewDistance", ChunkSkipSettings.TEST_SHRINK_SERVER_VIEW_DISTANCE, true);
                    applyDefault("testWriteDhOverdraw", ChunkSkipSettings.TEST_WRITE_DH_OVERDRAW, true);
                    applyDefault(
                            "testBypassRenderDistanceRebuild",
                            ChunkSkipSettings.TEST_BYPASS_RENDER_DISTANCE_REBUILD,
                            false);
                }

                if (revision < 11) {
                    applyDefault(
                            "testBypassRenderDistanceRebuild",
                            ChunkSkipSettings.TEST_BYPASS_RENDER_DISTANCE_REBUILD,
                            true);
                }

                if (revision < 12 && ChunkSkipSettings.SERVER_VIEW_DISTANCE.get() == 6) {
                    ChunkSkipSettings.SERVER_VIEW_DISTANCE.set(12);
                    LOG.info("ground server radius migrated from 6 to 12 (matches the render distance)");
                }

                if (revision < 13 && GeneralSettings.AIM_TURN_SENSITIVITY.get() == 0.6) {
                    GeneralSettings.AIM_TURN_SENSITIVITY.set(0.4);
                    LOG.info("AIM turn sensitivity migrated from 0.6 to 0.4");
                }

                if (revision < 14 && EffectSettings.CONTRAIL_LIFETIME_SECONDS.get() == 12.0) {
                    EffectSettings.CONTRAIL_LIFETIME_SECONDS.set(90.0);
                    LOG.info("contrail lifetime migrated from 12 s to 90 s");
                }

                if (revision < 15) {
                    if (EffectSettings.CONTRAIL_LIFETIME_SECONDS.get() == 20.0) {
                        EffectSettings.CONTRAIL_LIFETIME_SECONDS.set(90.0);
                        LOG.info("contrail lifetime migrated from the clamped 20 s to 90 s");
                    }

                    if (EffectSettings.CONTRAIL_START_GAP.get() == 20.0) {
                        EffectSettings.CONTRAIL_START_GAP.set(10.0);
                        LOG.info("contrail start gap migrated from 20 to 10 blocks");
                    }
                }

                if (revision < 16 && EffectSettings.CONTRAIL_LIFETIME_SECONDS.get() == 90.0) {
                    EffectSettings.CONTRAIL_LIFETIME_SECONDS.set(180.0);
                    LOG.info("contrail lifetime migrated from 90 s to 180 s");
                }

                if (revision < 17 && EffectSettings.CONTRAIL_LIFETIME_SECONDS.get() == 180.0) {
                    EffectSettings.CONTRAIL_LIFETIME_SECONDS.set(45.0);
                    LOG.info("contrail lifetime migrated from 180 s to 45 s (trail style)");
                }

                if (revision < 18 && EffectSettings.CONTRAIL_MIN_ALTITUDE.get() == 5000.0) {
                    EffectSettings.CONTRAIL_MIN_ALTITUDE.set(2000.0);
                    LOG.info("contrail minimum altitude migrated from 5000 to 2000");
                }

                if (revision < 21) {
                    applyDefault("hoverSpeedBlocksPerTick", PhysicsSettings.HOVER_SPEED, 1.04);
                }

                if (revision < 19) {
                    applyDefault("thrustMaxN", PhysicsSettings.THRUST_MAX_N, 5853.0);
                    applyDefault("dragAreaM2", PhysicsSettings.DRAG_AREA_M2, 0.0032497);
                }

                if (revision < 22 && Math.abs(SoundSettings.VOICE_VOLUME.get() - 0.95) < 1.0E-6) {
                    SoundSettings.VOICE_VOLUME.set(1.0);
                    LOG.info("voice volume migrated from 0.95 to 1.0");
                }

                if (revision < 23) {
                    applyDefault("stage3CooldownTicks", CountdownSettings.STAGE3_COOLDOWN, 1200);
                }

                if (revision < 24 && EffectSettings.CONTRAIL_LIFETIME_SECONDS.get() == 45.0) {
                    EffectSettings.CONTRAIL_LIFETIME_SECONDS.set(90.0);
                    LOG.info("contrail lifetime migrated from 45 s to 90 s");
                }

                if (revision < 25 && !ChunkSkipSettings.SKIP_SMART_LOD_PROBE.get()) {
                    ChunkSkipSettings.SKIP_SMART_LOD_PROBE.set(true);
                    LOG.info("LOD collision switch migrated to ON (1.1.12 default)");
                }

                // 200 was the old default and 2000 the old maximum, and neither held OVERDRIVE.
                double oldLimit = GeneralSettings.ABSOLUTE_SPEED_LIMIT.get();
                if (revision < 26 && (oldLimit == 200.0 || oldLimit == 2000.0)) {
                    ConfigStore.set(GeneralSettings.ABSOLUTE_SPEED_LIMIT, 0.0);
                    LOG.info("absolute speed limit migrated from {} to off, it now caps OVERDRIVE too", oldLimit);
                }

                // The new cap would cut short an OVERDRIVE that was tuned to go faster.
                if (revision < 26 && Stage3Settings.STAGE3_MAX.get() == 0.0 && stockOverdrive()) {
                    applyDefault(
                            "stage3MaxBlocksPerTick",
                            Stage3Settings.STAGE3_MAX,
                            Stage3Settings.STAGE3_MAX.getDefault());
                }

                CONFIG_REVISION.set(CURRENT_CONFIG_REVISION);
                LOG.info("config migrated from revision {} to {}", revision, CURRENT_CONFIG_REVISION);
            } catch (RuntimeException error) {
                LOG.warn("config migration failed: {}", error.toString());
            }
        }
    }

    private static boolean stockOverdrive() {
        return Stage3Settings.STAGE3_ACCEL_KMH_PER_SEC
                        .get()
                        .equals(Stage3Settings.STAGE3_ACCEL_KMH_PER_SEC.getDefault())
                && Stage3Settings.STAGE3_DURATION.get().equals(Stage3Settings.STAGE3_DURATION.getDefault())
                && PhysicsSettings.ACCEL_MULTIPLIER.get().equals(PhysicsSettings.ACCEL_MULTIPLIER.getDefault());
    }

    private static <T> void applyDefault(String key, ConfigSpec.ConfigValue<T> value, T target) {
        T current = value.get();
        if (!Objects.equals(current, target)) {
            ConfigStore.set(value, target);
            LOG.info("config migration: {} {} -> {}", new Object[] {key, current, target});
        }
    }
}
