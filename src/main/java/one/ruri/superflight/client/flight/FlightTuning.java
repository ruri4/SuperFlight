package one.ruri.superflight.client.flight;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.config.ConfigSpec;
import one.ruri.superflight.engine.flight.AirDrag;
import one.ruri.superflight.engine.flight.Airframe;
import one.ruri.superflight.engine.flight.StickFlight;
import one.ruri.superflight.engine.flight.StickResponse;
import one.ruri.superflight.engine.flight.Vector;

/** Reads the settings into engine values. The fallbacks apply until the config is loaded. */
final class FlightTuning {
    private FlightTuning() {}

    static Airframe airframe() {
        Airframe.Thrust thrust = new Airframe.Thrust(
                read(FxConfig.CRUISE_ACCEL, 0.0175),
                read(FxConfig.THRUST_PUSH_N, 508.0),
                read(FxConfig.THRUST_MAX_N, 972.0),
                read(FxConfig.THRUST_OVERDRIVE_N, 3974.0));
        Airframe.Gears gears = new Airframe.Gears(
                read(FxConfig.CRUISE_MAX, 4.4444),
                read(FxConfig.STAGE1_MIN, 5.0),
                read(FxConfig.STAGE2_MIN, 10.0),
                read(FxConfig.STAGE3_MIN, 18.0),
                read(FxConfig.STAGE1_MAX, 17.5),
                read(FxConfig.STAGE2_MAX, 0.0),
                read(FxConfig.STAGE3_MAX, 0.0));
        return new Airframe(
                read(FxConfig.MASS_KG, 45.0),
                read(FxConfig.DRAG_AREA_M2, 0.006),
                read(FxConfig.ACCEL_MULTIPLIER, 1.0),
                thrust,
                gears,
                read(FxConfig.ABSOLUTE_SPEED_LIMIT, 0.0),
                SurvivalGate.supersonicAllowed());
    }

    static StickFlight.Handling handling() {
        return new StickFlight.Handling(
                read(FxConfig.MANEUVER_VELOCITY_ALIGN, 0.2),
                read(FxConfig.MANEUVER_BRAKE_DECAY, 0.985),
                read(FxConfig.MANEUVER_BRAKE_LINEAR, 0.01),
                coastMultiplier());
    }

    static StickFlight.Surroundings surroundings(LocalPlayer player) {
        return new StickFlight.Surroundings(read(FxConfig.GRAVITY_MS, 9.81), airDensity(player));
    }

    static StickResponse.Shape stickShape() {
        return new StickResponse.Shape(
                readFloat(FxConfig.MANEUVER_ROLL_DEADZONE, 0.45F),
                readFloat(FxConfig.MANEUVER_PITCH_DEADZONE, 0.4F),
                readFloat(FxConfig.MANEUVER_STICK_SENSITIVITY, 0.22F),
                readFloat(FxConfig.MANEUVER_ROLL_SENSITIVITY, 1.0F),
                readFloat(FxConfig.MANEUVER_STICK_CURVE, 1.35F),
                readFloat(FxConfig.MANEUVER_CROSS_BAND, 0.1F),
                readFloat(FxConfig.MANEUVER_CROSS_MUTE, 0.96F),
                FxConfig.SPEC.isLoaded() && FxConfig.MANEUVER_AXIS_EXCLUSIVE.get());
    }

    static double coastMultiplier() {
        return read(FxConfig.COAST_DRAG_MULTIPLIER, 1.0);
    }

    static double airDensity(LocalPlayer player) {
        return AirDrag.density(
                player.getY() - player.level().getSeaLevel(),
                read(FxConfig.AIR_THINNING_START, 0.0),
                read(FxConfig.AIR_THINNING_BLOCKS, 0.0),
                read(FxConfig.AIR_MIN_DENSITY, 0.0));
    }

    static double read(ConfigSpec.DoubleValue value, double fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get() : fallback;
    }

    static float readFloat(ConfigSpec.DoubleValue value, float fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get().floatValue() : fallback;
    }

    static Vector vector(Vec3 value) {
        return new Vector(value.x, value.y, value.z);
    }

    static Vec3 vec3(Vector value) {
        return new Vec3(value.x(), value.y(), value.z());
    }
}
