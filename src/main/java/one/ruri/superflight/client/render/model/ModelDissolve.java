package one.ruri.superflight.client.render.model;

import one.ruri.superflight.client.flight.state.FlightState;
import one.ruri.superflight.client.render.meteor.OdMeteorFx;

/** The player model turns to wireframe at the end of the OVERDRIVE countdown and stays hidden during the burn. */
public final class ModelDissolve {
    private static final float START_TICKS = 50.0F;
    private static final float END_TICKS = 60.0F;

    private ModelDissolve() {}

    /** 0 to 1 while dissolving, -1 otherwise. */
    static float progress(float partialTick) {
        FlightState.Overdrive overdrive = FlightState.current().overdrive();
        if (!overdrive.charging() || !OdMeteorFx.shown()) {
            return -1.0F;
        }

        float elapsed = overdrive.phaseTicks() + partialTick;
        return elapsed >= START_TICKS && elapsed < END_TICKS
                ? (elapsed - START_TICKS) / (END_TICKS - START_TICKS)
                : -1.0F;
    }

    static boolean hidden(float partialTick) {
        FlightState.Overdrive overdrive = FlightState.current().overdrive();
        return OdMeteorFx.shown()
                && (overdrive.burning() || overdrive.charging() && overdrive.phaseTicks() + partialTick >= END_TICKS);
    }

    /** Share of the model still visible. */
    public static float remaining(float partialTick) {
        if (hidden(partialTick)) {
            return 0.0F;
        }

        float progress = progress(partialTick);
        return progress < 0.0F ? 1.0F : 1.0F - progress;
    }
}
