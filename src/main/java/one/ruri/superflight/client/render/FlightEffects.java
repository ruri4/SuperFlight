package one.ruri.superflight.client.render;

import one.ruri.superflight.client.flight.FlightListener;

/** Starts booms, shake and the burnout fade when the flight changes. */
public final class FlightEffects implements FlightListener {
    private static final int CROSSING_SUPPRESS_TICKS = 50;

    @Override
    public void stageEntered(int stage) {
        ClientFxHandler.cancelBurnoutFade();
        // The jetpack effect plays its own boom once the thrusters have opened.
        if (stage == 2 && AfterburnerFx.jetpackVisualsEnabled()) {
            AfterburnerFx.onBoostKeyPress();
            ClientFxHandler.suppressMachCrossing(CROSSING_SUPPRESS_TICKS);
        } else {
            ClientFxHandler.triggerBoom(stage);
        }
    }

    @Override
    public void stageLowered() {
        ClientFxHandler.cancelBurnoutFade();
    }

    @Override
    public void boostEnded() {
        ClientFxHandler.cancelBurnoutFade();
    }

    @Override
    public void overdriveIgnited() {
        ClientFxHandler.onStage3Ignition();
    }

    @Override
    public void overdriveBurnedOut() {
        ClientFxHandler.startBurnoutFade();
    }

    @Override
    public void overdriveReady() {
        ClientFxHandler.playCooldownReady();
    }
}
