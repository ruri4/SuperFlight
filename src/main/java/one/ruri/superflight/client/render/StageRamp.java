package one.ruri.superflight.client.render;

import one.ruri.superflight.client.flight.boost.StageSpeeds;
import one.ruri.superflight.config.client.OverdriveSettings;
import one.ruri.superflight.config.client.SpeedSettings;

/** Where a speed stage starts and tops out, and how far into it a speed is. */
final class StageRamp {
    private StageRamp() {}

    static double lerp(double a, double b, double t) {
        double clamped = Math.max(0.0, Math.min(1.0, t));
        return a + (b - a) * clamped;
    }

    static double fraction(int stage, double speed) {
        double start = start(stage);
        double full = Math.max(start + 0.05, StageSpeeds.getStageCeiling(stage));
        return clamp01((Math.min(speed, full) - start) / (full - start));
    }

    static double start(int stage) {
        return stage >= 2 ? OverdriveSettings.STAGE2_MIN.get() : SpeedSettings.START_SPEED.get();
    }

    static double full(int stage) {
        return StageSpeeds.getStageCeiling(stage);
    }

    static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
