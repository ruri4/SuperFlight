package one.ruri.superflight.config.client;

import java.util.List;
import java.util.function.BooleanSupplier;
import one.ruri.superflight.config.ConfigSpec;

public final class TuningLock {
    private TuningLock() {}

    /** Holds the settings that change flight performance at their defaults while the condition is true. */
    public static void lockWhen(BooleanSupplier condition) {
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
