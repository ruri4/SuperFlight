package one.ruri.superflight.config.client;

import one.ruri.superflight.config.ConfigSpec;
import one.ruri.superflight.config.DoubleValue;

public final class SpeedSettings {
    public static final ConfigSpec.Section SECTION =
            ConfigSpec.section("speed", "Speed window used by PUSH, also the default ramp for MAX.");

    public static final DoubleValue START_SPEED =
            SECTION.comment("Speed where PUSH effects start.").defineInRange("startSpeed", 5.0, 0.1, 60.0);

    private SpeedSettings() {}
}
