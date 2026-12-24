package one.ruri.superflight.client.flight;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.ModLog;
import org.slf4j.Logger;

/** Appends per-tick boost telemetry rows to the CSV log when enabled. */
final class BoostTelemetry {
    private static final Logger LOG = ModLog.forClass(BoostTelemetry.class);

    private BoostTelemetry() {}

    private static Path telemetryPath() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("logs").resolve("elytra-telemetry.csv");
    }

    static void recordTelemetry(long tick, int stage, Vec3 motion, double ceiling) {
        if (FxConfig.SPEC.isLoaded() && FxConfig.TELEMETRY_LOG.get()) {
            try {
                Path path = telemetryPath();
                boolean fresh = !Files.exists(path);
                StringBuilder sb = new StringBuilder();
                if (fresh) {
                    sb.append("tick,stage,speed,thrust,ceiling,vx,vy,vz\n");
                }

                sb.append(String.format(
                        Locale.ROOT,
                        "%d,%d,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f%n",
                        tick,
                        stage,
                        motion.length(),
                        Throttle.value(),
                        ceiling,
                        motion.x,
                        motion.y,
                        motion.z));
                Files.writeString(path, sb.toString(), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException error) {
                LOG.debug("could not append the flight telemetry row: {}", error.toString());
            }
        }
    }
}
