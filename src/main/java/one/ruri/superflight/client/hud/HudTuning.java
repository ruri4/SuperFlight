package one.ruri.superflight.client.hud;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.flight.StageSpeeds;
import one.ruri.superflight.config.client.ChunkSkipSettings;
import one.ruri.superflight.config.client.CountdownSettings;
import one.ruri.superflight.config.client.GeneralSettings;
import one.ruri.superflight.config.client.Stage3Settings;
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
        return blocksPerTick * FlightSpeed.kmhPerBlockTick();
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
        double kmhPerTick = FlightSpeed.kmhPerBlockTick();
        double mach1Speed = StageSpeeds.mach1Speed();
        double mach1Kmh = mach1Speed * kmhPerTick;
        double armSpeed = StageSpeeds.overdriveArmSpeed();
        double ceiling1 = StageSpeeds.getStageCeiling(1);
        double ceiling2 = StageSpeeds.getStageCeiling(2);
        double ceiling3 = StageSpeeds.getStageCeiling(3);
        double absolute = GeneralSettings.ABSOLUTE_SPEED_LIMIT.get();
        double redBandStart = 0.93;
        double accelKmhPerSec = StageSpeeds.overdriveAccelPerTick() * 20.0 * kmhPerTick;
        int durationTicks = Stage3Settings.STAGE3_DURATION.get();
        double burnSeconds = Math.max(0.0, (durationTicks - 60) / 20.0);
        double stage3FinalKmh = 2.05 * mach1Kmh + accelKmhPerSec * burnSeconds;
        double odCap = StageSpeeds.stage3Cap();
        if (odCap > 0.0) {
            stage3FinalKmh = Math.min(stage3FinalKmh, odCap * kmhPerTick);
        }
        double stage3MaxFinalKmh = 2.05 * mach1Kmh + 25000.0 * burnSeconds;
        double stage3MinFinalKmh = 2.05 * mach1Kmh + 50.0 * burnSeconds;
        JsonObject o = new JsonObject();
        o.addProperty("kmhPerBlockTick", round(kmhPerTick));
        o.addProperty("machPerBlockTick", round(FlightSpeed.machPerBlockTick(), 6));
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
        o.addProperty("borderDash", ChunkSkipSettings.BORDER_DASH.get());
        o.addProperty("stage3AccelKmhPerSec", round(accelKmhPerSec));
        o.addProperty("stage3BurnSeconds", round(burnSeconds));
        int cooldownTicks = CountdownSettings.STAGE3_COOLDOWN.get();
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
