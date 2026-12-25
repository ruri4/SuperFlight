package one.ruri.superflight.client.render;

import one.ruri.superflight.client.flight.state.FlightListener;
import one.ruri.superflight.client.render.afterburner.AfterburnerFx;

/** Starts booms, shake and the burnout fade when the flight changes. */
public final class FlightEffects implements FlightListener {
    private static final int CROSSING_SUPPRESS_TICKS = 50;

    @Override
    public void stageEntered(int stage) {
        FlightFov.cancelBurnoutFade();
        // The jetpack effect plays its own boom once the thrusters have opened.
        if (stage == 2 && AfterburnerFx.jetpackVisualsEnabled()) {
            AfterburnerFx.onBoostKeyPress();
            MachCrossing.suppressMachCrossing(CROSSING_SUPPRESS_TICKS);
        } else {
            FlightBooms.triggerBoom(stage);
        }
    }

    @Override
    public void stageLowered() {
        FlightFov.cancelBurnoutFade();
    }

    @Override
    public void boostEnded() {
        FlightFov.cancelBurnoutFade();
    }

    @Override
    public void overdriveIgnited() {
        FlightBooms.onStage3Ignition();
    }

    @Override
    public void overdriveBurnedOut() {
        FlightFov.startBurnoutFade();
    }

    @Override
    public void overdriveReady() {
        FlightBooms.playCooldownReady();
    }
}
