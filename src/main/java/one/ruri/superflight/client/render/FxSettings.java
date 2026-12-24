package one.ruri.superflight.client.render;

import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.flight.StageSpeeds;
import one.ruri.superflight.config.ConfigSpec;

/** Reads FX configuration values and computes stage interpolation helpers. */
final class FxSettings {
    private FxSettings() {}

    static double lerp(double a, double b, double t) {
        double clamped = Math.max(0.0, Math.min(1.0, t));
        return a + (b - a) * clamped;
    }

    static double stageFraction(int stage, double speed) {
        double start = stageStart(stage);
        double full = Math.max(start + 0.05, StageSpeeds.getStageCeiling(stage));
        return clamp01((Math.min(speed, full) - start) / (full - start));
    }

    static double stageStart(int stage) {
        return stage >= 2 ? cfgDouble(FxConfig.STAGE2_MIN, 10.0) : cfgDouble(FxConfig.START_SPEED, 5.0);
    }

    static double stageFull(int stage) {
        return StageSpeeds.getStageCeiling(stage);
    }

    static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    static boolean cfgBool(ConfigSpec.BooleanValue value, boolean fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get() : fallback;
    }

    static double cfgDouble(ConfigSpec.DoubleValue value, double fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get() : fallback;
    }

    static int cfgInt(ConfigSpec.IntValue value, int fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get() : fallback;
    }
}
