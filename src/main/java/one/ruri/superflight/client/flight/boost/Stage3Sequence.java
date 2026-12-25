package one.ruri.superflight.client.flight.boost;

import net.minecraft.client.Minecraft;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.flight.state.*;
import org.slf4j.Logger;

/** Countdown and burn phases of OVERDRIVE. */
public final class Stage3Sequence {
    private static final Logger LOG = ModLog.forClass(Stage3Sequence.class);
    private static int phase = FlightState.Overdrive.OFF;
    private static int ticks;

    private Stage3Sequence() {}

    public static int getState() {
        return phase;
    }

    public static boolean isBurning() {
        return phase == FlightState.Overdrive.BURNING;
    }

    public static int phaseTicks() {
        return ticks;
    }

    static void begin() {
        enter(FlightState.Overdrive.CHARGING);
        FlightEvents.announce(FlightListener::overdriveCharging);
        LOG.debug("stage 3 countdown started ({} ticks)", FlightState.Overdrive.COUNTDOWN_TICKS);
    }

    static void tick(int ticksLeft) {
        if (phase == FlightState.Overdrive.OFF) {
            return;
        }

        ticks++;
        if (phase == FlightState.Overdrive.CHARGING && ticks >= FlightState.Overdrive.COUNTDOWN_TICKS) {
            ignite();
        }

        if (isBurning()) {
            int burnTicks = ticks;
            FlightEvents.announce(listener -> listener.overdriveBurning(burnTicks, ticksLeft));
        }
    }

    private static void ignite() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            stop();
            return;
        }

        enter(FlightState.Overdrive.BURNING);
        FlightEvents.announce(FlightListener::overdriveIgnited);
        BoostTransitions.kickStage3();
        LOG.debug("stage 3 ignited");
    }

    static void burnOut() {
        enter(FlightState.Overdrive.OFF);
        FlightEvents.announce(FlightListener::overdriveBurnedOut);
    }

    static void stop() {
        enter(FlightState.Overdrive.OFF);
        FlightEvents.announce(FlightListener::overdriveStopped);
    }

    private static void enter(int nextPhase) {
        phase = nextPhase;
        ticks = 0;
    }
}
