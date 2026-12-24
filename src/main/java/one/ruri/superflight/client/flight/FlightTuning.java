package one.ruri.superflight.client.flight;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.config.client.CruiseSettings;
import one.ruri.superflight.config.client.GeneralSettings;
import one.ruri.superflight.config.client.ManeuverSettings;
import one.ruri.superflight.config.client.OverdriveSettings;
import one.ruri.superflight.config.client.PhysicsSettings;
import one.ruri.superflight.config.client.Stage3Settings;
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
                CruiseSettings.CRUISE_ACCEL.get(),
                PhysicsSettings.THRUST_PUSH_N.get(),
                PhysicsSettings.THRUST_MAX_N.get(),
                PhysicsSettings.THRUST_OVERDRIVE_N.get());
        Airframe.Gears gears = new Airframe.Gears(
                CruiseSettings.CRUISE_MAX.get(),
                OverdriveSettings.STAGE1_MIN.get(),
                OverdriveSettings.STAGE2_MIN.get(),
                Stage3Settings.STAGE3_MIN.get(),
                OverdriveSettings.STAGE1_MAX.get(),
                OverdriveSettings.STAGE2_MAX.get(),
                Stage3Settings.STAGE3_MAX.get());
        return new Airframe(
                PhysicsSettings.MASS_KG.get(),
                PhysicsSettings.DRAG_AREA_M2.get(),
                PhysicsSettings.ACCEL_MULTIPLIER.get(),
                thrust,
                gears,
                GeneralSettings.ABSOLUTE_SPEED_LIMIT.get(),
                SurvivalGate.supersonicAllowed());
    }

    static StickFlight.Handling handling() {
        return new StickFlight.Handling(
                ManeuverSettings.MANEUVER_VELOCITY_ALIGN.get(),
                ManeuverSettings.MANEUVER_BRAKE_DECAY.get(),
                ManeuverSettings.MANEUVER_BRAKE_LINEAR.get(),
                coastMultiplier());
    }

    static StickFlight.Surroundings surroundings(LocalPlayer player) {
        return new StickFlight.Surroundings(PhysicsSettings.GRAVITY_MS.get(), airDensity(player));
    }

    static StickResponse.Shape stickShape() {
        return new StickResponse.Shape(
                ManeuverSettings.MANEUVER_ROLL_DEADZONE.get().floatValue(),
                ManeuverSettings.MANEUVER_PITCH_DEADZONE.get().floatValue(),
                ManeuverSettings.MANEUVER_STICK_SENSITIVITY.get().floatValue(),
                ManeuverSettings.MANEUVER_ROLL_SENSITIVITY.get().floatValue(),
                ManeuverSettings.MANEUVER_STICK_CURVE.get().floatValue(),
                ManeuverSettings.MANEUVER_CROSS_BAND.get().floatValue(),
                ManeuverSettings.MANEUVER_CROSS_MUTE.get().floatValue(),
                ManeuverSettings.MANEUVER_AXIS_EXCLUSIVE.get());
    }

    static double coastMultiplier() {
        return PhysicsSettings.COAST_DRAG_MULTIPLIER.get();
    }

    static double airDensity(LocalPlayer player) {
        return AirDrag.density(
                player.getY() - player.level().getSeaLevel(),
                PhysicsSettings.AIR_THINNING_START.get(),
                PhysicsSettings.AIR_THINNING_BLOCKS.get(),
                PhysicsSettings.AIR_MIN_DENSITY.get());
    }

    static Vector vector(Vec3 value) {
        return new Vector(value.x, value.y, value.z);
    }

    static Vec3 vec3(Vector value) {
        return new Vec3(value.x(), value.y(), value.z());
    }
}
