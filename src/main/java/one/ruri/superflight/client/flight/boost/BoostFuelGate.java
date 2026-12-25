package one.ruri.superflight.client.flight.boost;

import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.flight.state.FlightEvents;
import one.ruri.superflight.client.flight.state.FlightListener;
import one.ruri.superflight.client.survival.SurvivalClientState;
import org.slf4j.Logger;

/** Checks fuel and heat headroom before boost stages and tracks refusal pulses. */
public final class BoostFuelGate {
    private static final Logger LOG = ModLog.forClass(BoostFuelGate.class);
    static volatile int denyPulseTicks;
    private static volatile int denyReason;

    private BoostFuelGate() {}

    public static int getDenyPulseTicks() {
        return denyPulseTicks;
    }

    public static int getDenyReason() {
        return denyReason;
    }

    public static int denyPulseLength() {
        return 24;
    }

    public static boolean affordable(double fuelCost, double heatCost) {
        if (!SurvivalClientState.survivalActive() || !SurvivalClientState.hasCore()) {
            return true;
        }

        if (SurvivalClientState.offline()) {
            return false;
        }

        double margin = 1.0;
        return SurvivalClientState.fuel() < fuelCost + margin
                ? false
                : SurvivalClientState.heat() + heatCost + margin < SurvivalClientState.cap();
    }

    public static boolean canAffordOverdrive() {
        return affordable(30.0, 30.0);
    }

    public static boolean canAffordBurst(double fuelCost, double heatCost) {
        if (affordable(fuelCost, heatCost)) {
            return true;
        } else if (SurvivalClientState.survivalActive()
                && SurvivalClientState.hasCore()
                && !SurvivalClientState.offline()) {
            boolean fuelShort = SurvivalClientState.fuel() < fuelCost + 1.0;
            refuse(fuelShort ? 1 : 2);
            return false;
        } else {
            return false;
        }
    }

    private static void refuse(int reason) {
        denyReason = reason;
        denyPulseTicks = 24;
        FlightEvents.announce(FlightListener::boostRefused);
        LOG.debug("supersonic boost refused ({}): fuel {} / tank {}, heat {} / cap {}", new Object[] {
            reason == 1 ? "fuel" : "heat",
            String.format("%.1f", SurvivalClientState.fuel()),
            String.format("%.0f", SurvivalClientState.tank()),
            String.format("%.1f", SurvivalClientState.heat()),
            String.format("%.0f", SurvivalClientState.cap())
        });
    }
}
