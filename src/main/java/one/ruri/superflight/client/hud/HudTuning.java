package one.ruri.superflight.client.hud;

import com.google.gson.JsonObject;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.flight.DabrBoost;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;

public final class HudTuning {
    private static final Logger LOG = ModLog.forClass(HudTuning.class);
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("superflight-tuning.json");
    private static final long REFRESH_MS = 1000L;
    public static final double RED_BAND_START = 0.93;
    public static final double RED_BAND_RAMP = 0.3;
    private static long lastCheckMs;
    private static String lastWritten;

    private HudTuning() {}

    public static double kmh(double blocksPerTick) {
        return blocksPerTick * HudRenderer.kmhPerBlockTick();
    }

    public static void tick() {
        long now = System.currentTimeMillis();
        if (now - lastCheckMs >= 1000L) {
            lastCheckMs = now;
            String json = build();
            if (!json.equals(lastWritten)) {
                try {
                    Files.createDirectories(FILE.getParent());
                    Files.writeString(FILE, json, StandardCharsets.UTF_8);
                    lastWritten = json;
                } catch (IOException e) {
                    LOG.warn("[hud] could not publish the tuning file: {}", e.getMessage());
                }
            }
        }
    }

    private static String build() {
        double kmhPerTick = HudRenderer.kmhPerBlockTick();
        double mach1Speed = DabrBoost.mach1Speed();
        double mach1Kmh = mach1Speed * kmhPerTick;
        double armSpeed = DabrBoost.overdriveArmSpeed();
        double ceiling1 = DabrBoost.getStageCeiling(1);
        double ceiling2 = DabrBoost.getStageCeiling(2);
        double ceiling3 = DabrBoost.getStageCeiling(3);
        double absolute = FxConfig.SPEC.isLoaded() ? FxConfig.ABSOLUTE_SPEED_LIMIT.get() : 300.0;
        double redBandStart = 0.93;
        double accelKmhPerSec = DabrBoost.overdriveAccelPerTick() * 20.0 * kmhPerTick;
        double fallbackKmhPerSec = FxConfig.SPEC.isLoaded() ? FxConfig.STAGE3_FALLBACK_KMH_PER_SEC.get() : 720.0;
        int durationTicks = FxConfig.SPEC.isLoaded() ? FxConfig.STAGE3_DURATION.get() : 360;
        double burnSeconds = Math.max(0.0, (durationTicks - 60) / 20.0);
        double stage3FinalKmh = 2.05 * mach1Kmh + accelKmhPerSec * burnSeconds;
        double odCap = DabrBoost.stage3Cap();
        if (odCap > 0.0) {
            stage3FinalKmh = Math.min(stage3FinalKmh, odCap * kmhPerTick);
        }
        double stage3MaxFinalKmh = 2.05 * mach1Kmh + 25000.0 * burnSeconds;
        double stage3MinFinalKmh = 2.05 * mach1Kmh + 50.0 * burnSeconds;
        JsonObject o = new JsonObject();
        o.addProperty("kmhPerBlockTick", round(kmhPerTick));
        o.addProperty("machPerBlockTick", round(HudRenderer.machPerBlockTick(), 6));
        o.addProperty("mach1Speed", round(mach1Speed));
        o.addProperty("mach1Kmh", round(mach1Kmh));
        o.addProperty("overdriveArmSpeed", round(armSpeed));
        o.addProperty("overdriveArmKmh", round(armSpeed * kmhPerTick));
        o.addProperty("stageCeiling1", round(ceiling1));
        o.addProperty("stageCeiling2", round(ceiling2));
        o.addProperty("stageCeiling3", round(ceiling3));
        o.addProperty("stageCeiling1Kmh", round(ceiling1 * kmhPerTick));
        o.addProperty("stageCeiling2Kmh", round(ceiling2 * kmhPerTick));
        o.addProperty("stageCeiling3Kmh", round(ceiling3 * kmhPerTick));
        o.addProperty("absoluteSpeedLimit", round(absolute));
        o.addProperty("redBandStart", round(redBandStart));
        o.addProperty("redBandStartKmh", round(ceiling2 * redBandStart * kmhPerTick));
        o.addProperty("redBandEndKmh", round(ceiling2 * kmhPerTick));
        o.addProperty("redBandRamp", round(0.3));
        o.addProperty("maxKmh", round(Math.max(Math.max(ceiling3, ceiling2) * kmhPerTick, stage3MaxFinalKmh)));
        o.addProperty("stage3MinFinalKmh", round(stage3MinFinalKmh));
        o.addProperty("stage3MaxFinalKmh", round(stage3MaxFinalKmh));
        o.addProperty("stage3AccelMinKmhPerSec", 50.0);
        o.addProperty("stage3AccelMaxKmhPerSec", 25000.0);
        o.addProperty("borderDash", FxConfig.SPEC.isLoaded() && FxConfig.BORDER_DASH.get());
        o.addProperty("stage3AccelKmhPerSec", round(accelKmhPerSec));
        o.addProperty("stage3FallbackKmhPerSec", round(fallbackKmhPerSec));
        o.addProperty("stage3BurnSeconds", round(burnSeconds));
        int cooldownTicks = FxConfig.SPEC.isLoaded() ? FxConfig.STAGE3_COOLDOWN.get() : 600;
        o.addProperty("stage3CooldownSeconds", round(cooldownTicks / 20.0));
        o.addProperty("stage3FinalKmh", round(stage3FinalKmh));
        o.addProperty("brakeConstantKmh", 100.0);
        o.addProperty("marqueePerKmh", 500.0);
        o.addProperty("flowPerKmh", 1500.0);
        return o.toString();
    }

    private static double round(double value) {
        return round(value, 3);
    }

    private static double round(double value, int decimals) {
        double scale = Math.pow(10.0, decimals);
        return Math.round(value * scale) / scale;
    }
}
