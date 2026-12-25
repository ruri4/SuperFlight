package one.ruri.superflight.client.flight.boost;

import one.ruri.superflight.client.flight.FlightTuning;
import one.ruri.superflight.client.flight.input.FlightBinds;
import one.ruri.superflight.engine.flight.StickFlight;

/** Tells whether the flight coasts above the normal top speed and whether the air brake is held. */
public final class CoastDrag {
    private CoastDrag() {}

    public static boolean isActive(double speed) {
        return StickFlight.coasting(
                FlightTuning.airframe(), DabrBoost.getStage(), DabrBoost.isOverdriveBurning(), speed);
    }

    public static boolean isBraking() {
        return FlightBinds.throttleDown() && Throttle.atZero();
    }
}
