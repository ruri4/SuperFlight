package one.ruri.superflight.client.audio;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.ModSounds;
import one.ruri.superflight.client.render.EffectEditMode;
import org.slf4j.Logger;

public final class ThrusterEngineAudio {
    private static final Logger LOG = ModLog.forClass(ThrusterEngineAudio.class);
    private static final float BED_VOLUME = 1.0F;
    private static final float BED_FLOOR = 0.35F;
    private static final float BED_TRACK = 0.25F;
    private static final float BED_FADE_IN = 0.45F;
    private static final float SMOOTH_VOLUME = 0.42F;
    private static final float BOOST_VOLUME = 0.5F;
    private static final float SMOOTH_DOWN_START = 0.08F;
    private static final float SMOOTH_DOWN_RAMP = 0.4F;
    private static final float SMOOTH_COOLDOWN = 0.5F;
    private static final float SHUTDOWN_BED_FADE = 0.3F;
    private static final float SHUTDOWN_SMOOTH_FADE = 0.12F;
    private static final float DECLICK_SECONDS = 0.008F;
    private static final float MOVE_EPSILON = 0.004F;
    private static float smoothSeconds = 2.6F;
    private static boolean timingLoaded;
    private static EngineClip bed;
    private static EngineClip smooth;
    private static volatile boolean deployedNow;
    private static float smoothLeft = -1.0F;
    private static boolean smoothIsUp = true;
    private static float smoothCooldown;
    private static float lastPower = -1.0F;
    private static boolean wasRising;
    private static boolean wasBraking;
    private static boolean wasFalling;
    private static boolean running;

    public static boolean isDeployedAudio() {
        return deployedNow;
    }

    public static void tick(boolean deployed, double power, boolean rising, boolean braking) {
        boolean soundOn = FxConfig.SPEC.isLoaded() && FxConfig.ENABLE_SOUND.get();
        deployedNow = deployed && soundOn;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            resetAll();
        } else if (!soundOn) {
            shutdown();
        } else {
            loadTiming();
            float dt = 0.05F;
            smoothCooldown = Math.max(0.0F, smoothCooldown - dt);
            if (smoothLeft > 0.0F) {
                smoothLeft -= dt;
                if (smoothLeft <= 0.0F) {
                    smooth = null;
                }
            }

            if (!deployed) {
                shutdown();
            } else {
                float level = (float) Math.max(0.0, Math.min(1.0, power));
                float bedTarget = 1.0F * (0.35F + 0.65F * level) * engineGain();
                if (bed == null) {
                    bed = play(mc, cruiseEvent(), true, 0.06F);
                    bed.setTarget(bedTarget, 0.45F);
                    spawnSmooth(mc, true, 0.42F * engineGain(), true);
                    running = true;
                } else {
                    bed.setTarget(bedTarget, 0.25F);
                }

                boolean falling = level < lastPower - 0.004F && lastPower >= 0.0F;
                if (rising && !wasRising) {
                    spawnSmooth(mc, true, 0.42F * engineGain(), false);
                }

                if (falling && !wasFalling || braking && !wasBraking) {
                    spawnSmooth(mc, false, 0.42F * engineGain(), false);
                }

                lastPower = level;
                wasRising = rising;
                wasFalling = falling;
                wasBraking = braking;
            }
        }
    }

    public static void boostBurst() {
        if (running && FxConfig.SPEC.isLoaded() && FxConfig.ENABLE_SOUND.get()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.level != null) {
                spawnSmooth(mc, true, 0.5F * engineGain(), true);
            }
        }
    }

    private static float engineGain() {
        if (!FxConfig.SPEC.isLoaded()) {
            return 1.0F;
        } else {
            return !FxConfig.ENABLE_SOUND.get()
                    ? 0.0F
                    : (float) (FxConfig.ENGINE_VOLUME.get() * FxConfig.MASTER_VOLUME.get());
        }
    }

    private static void spawnSmooth(Minecraft mc, boolean up, float volume, boolean force) {
        if (force || !(smoothCooldown > 0.0F) || smoothIsUp != up) {
            if (smooth != null) {
                smooth.setTarget(0.0F, 0.03F);
                smooth = null;
            }

            if (up) {
                smooth = play(mc, smoothUpEvent(), false, volume);
            } else {
                smooth = play(mc, smoothDownEvent(), false, 0.08F);
                smooth.setTarget(volume, 0.4F);
            }

            smoothIsUp = up;
            smoothLeft = smoothSeconds;
            smoothCooldown = 0.5F;
        }
    }

    private static void shutdown() {
        if (running || bed != null) {
            if (bed != null) {
                bed.setTarget(0.0F, 0.3F);
                bed = null;
            }

            if (smooth != null) {
                smooth.setTarget(0.0F, 0.12F);
                smooth = null;
            }

            running = false;
            smoothLeft = -1.0F;
            lastPower = -1.0F;
            wasRising = false;
            wasFalling = false;
            wasBraking = false;
        }
    }

    private static void resetAll() {
        if (bed != null) {
            bed.stopNow();
            bed = null;
        }

        if (smooth != null) {
            smooth.stopNow();
            smooth = null;
        }

        running = false;
        smoothLeft = -1.0F;
        lastPower = -1.0F;
        wasRising = false;
        wasFalling = false;
        wasBraking = false;
        smoothCooldown = 0.0F;
    }

    private static EngineClip play(Minecraft mc, SoundEvent event, boolean looping, float volume) {
        EngineClip clip = new EngineClip(event, looping, volume, 0.008F);
        EffectEditMode.playSound(mc.getSoundManager(), clip);
        return clip;
    }

    private static SoundEvent cruiseEvent() {
        return ModSounds.THRUSTER_ENGINE_CRUISE;
    }

    private static SoundEvent smoothUpEvent() {
        return ModSounds.THRUSTER_ENGINE_SMOOTH_UP;
    }

    private static SoundEvent smoothDownEvent() {
        return ModSounds.THRUSTER_ENGINE_SMOOTH_DOWN;
    }

    private static void loadTiming() {
        if (!timingLoaded) {
            timingLoaded = true;

            try {
                label88:
                {
                    try (InputStream in = ThrusterEngineAudio.class.getResourceAsStream(
                            "/assets/superflight/sounds/thruster_engine_timing.txt")) {
                        if (in != null) {
                            BufferedReader reader =
                                    new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));

                            String line;
                            while ((line = reader.readLine()) != null) {
                                int eq = line.indexOf(61);
                                if (eq > 0) {
                                    String key = line.substring(0, eq).trim().toLowerCase();

                                    float value;
                                    try {
                                        value = Float.parseFloat(
                                                line.substring(eq + 1).trim());
                                    } catch (NumberFormatException e) {
                                        continue;
                                    }

                                    if (value > 0.0F && "smooth".equals(key)) {
                                        smoothSeconds = value;
                                    }
                                }
                            }
                            break label88;
                        }
                    }

                    return;
                }
            } catch (Throwable var10) {
                LOG.debug("thruster timing load failed: {}", var10.toString());
            }
        }
    }

    private ThrusterEngineAudio() {}
}
