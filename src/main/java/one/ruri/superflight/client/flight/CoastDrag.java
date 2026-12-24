package one.ruri.superflight.client.flight;

import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.engine.flight.AirDrag;
import one.ruri.superflight.engine.flight.StickFlight;

/** Drag and braking above the normal top speed, where air density falls off with altitude. */
public final class CoastDrag {
    private CoastDrag() {}

    /** Top speed without OVERDRIVE. Coasting ends here and the regular gear limits take over. */
    public static double normalTopSpeed() {
        return FlightTuning.airframe().normalTop(DabrBoost.getStage());
    }

    public static boolean isActive(double speed) {
        return StickFlight.coasting(
                FlightTuning.airframe(), DabrBoost.getStage(), DabrBoost.isOverdriveBurning(), speed);
    }

    /** Speed after one tick of drag, never pulled below the normal top speed and never above the absolute limit. */
    public static double slowedSpeed(LocalPlayer player, double speed) {
        return AirDrag.slowed(
                FlightTuning.airframe(),
                DabrBoost.getStage(),
                speed,
                FlightTuning.coastMultiplier(),
                FlightTuning.airDensity(player));
    }

    public static boolean isBraking() {
        return FlightBinds.throttleDown() && Throttle.atZero();
    }

    public static double brakedSpeed(double speed) {
        return AirDrag.braked(
                speed,
                FlightTuning.read(FxConfig.MANEUVER_BRAKE_DECAY, 0.985),
                FlightTuning.read(FxConfig.MANEUVER_BRAKE_LINEAR, 0.01));
    }
}
