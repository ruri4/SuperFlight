package one.ruri.superflight.config.client;

import one.ruri.superflight.config.ConfigSpec;
import one.ruri.superflight.config.DoubleValue;

public final class CruiseSettings {
    public static final ConfigSpec.Section SECTION =
            ConfigSpec.section("cruise", "Cruise engine: the weak extra push available before PUSH is lit.");

    public static final DoubleValue CRUISE_ACCEL = SECTION.comment(
                    "Cruise thrust in blocks per tick squared. The weak push available before PUSH is lit: linear "
                            + "acceleration up to cruiseMax. 0.0175 is the only place cruise thrust is applied now, so it walks from "
                            + "a hover launch to the 320 km/h ceiling in about ten seconds.")
            .defineInRange("cruiseAccelBlocksPerTickSq", 0.0175, 0.0, 2.0);
    public static final DoubleValue CRUISE_MAX = SECTION.comment(
                    "Cruise speed cap in blocks per tick. 4.4444 is 320 km/h, a relaxed but usable cruise. The cruise engine "
                            + "never pushes past it, and cruise never lights PUSH on its own.")
            .defineInRange("cruiseMaxBlocksPerTick", 4.4444, 0.5, 100.0);

    private CruiseSettings() {}
}
