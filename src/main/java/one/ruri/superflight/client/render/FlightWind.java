package one.ruri.superflight.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.ModSounds;
import one.ruri.superflight.client.audio.WindLoopSound;
import one.ruri.superflight.client.flight.StageSpeeds;
import one.ruri.superflight.config.client.GeneralSettings;
import one.ruri.superflight.config.client.OverdriveSettings;
import one.ruri.superflight.config.client.SoundSettings;
import org.slf4j.Logger;

/** Manages looping wind and flame roar flight audio. */
public final class FlightWind {
    private static final Logger LOG = ModLog.forClass(FlightWind.class);
    private static WindLoopSound flameRoar;
    static WindLoopSound windSound;
    private static int windPitchVersion = -1;
    static int windDelayTicks = 0;
    private static final double MACH_ONE = 17.15;
    private static final double FAST_WIND_RELEASE = 15.5;
    private static boolean fastWind;

    private FlightWind() {}

    public static void adoptWindLoop(WindLoopSound loop) {
        windSound = loop;
    }

    static void updateFlameRoar(Minecraft mc) {
        float ramp = RawMeteorRenderer.getStage3Ramp();
        boolean want = ramp > 0.02F && GeneralSettings.ENABLE_SOUND.get();
        if (!want) {
            if (flameRoar != null) {
                flameRoar.fadeOut();
                if (flameRoar.isStopped()) {
                    flameRoar = null;
                }
            }
        } else {
            if (flameRoar == null) {
                flameRoar = new WindLoopSound(ModSounds.FLAME_ROAR);
                EffectEditMode.playSound(mc.getSoundManager(), flameRoar);
                LOG.debug("flame roar started");
            }

            float roarGain = (float) (SoundSettings.MASTER_VOLUME.get() * SoundSettings.WIND_OD_VOLUME_MULT.get());
            flameRoar.setTarget(0.3F * ramp * roarGain, 1.0F);
        }
    }

    static void updateSound(Minecraft mc, boolean windy, int stage, double speed) {
        if (stage >= 3) {
            windDelayTicks = 0;
            if (windSound != null) {
                windSound.fadeOutQuick();
                windSound = null;
            }
        } else if (windDelayTicks > 0) {
            windDelayTicks--;
            if (windSound != null) {
                windSound.fadeOutQuick();
                windSound = null;
            }
        } else {
            if (windy && GeneralSettings.ENABLE_SOUND.get()) {
                int tier = windTier(speed);
                float intensity = (float) FxSettings.stageFraction(tier, speed);
                float minVolume = SoundSettings.WIND_MIN_VOLUME.get().floatValue();
                float maxVolume = SoundSettings.WIND_MAX_VOLUME.get().floatValue();
                float volume = minVolume + (maxVolume - minVolume) * intensity;
                volume *= SoundSettings.MASTER_VOLUME.get().floatValue();
                float pitch = 0.95F + 0.25F * intensity;
                if (tier >= 2) {
                    volume *= 0.7F
                            * OverdriveSettings.STAGE2_WIND_VOLUME.get().floatValue()
                            * SoundSettings.WIND_MAX_VOLUME_MULT.get().floatValue();
                    pitch += OverdriveSettings.STAGE2_WIND_PITCH.get().floatValue();
                    double mach = speed / StageSpeeds.mach1Speed();
                    double topMach = Math.max(1.05, StageSpeeds.getStageCeiling(2) / StageSpeeds.mach1Speed());
                    double ramp = FxSettings.clamp01((mach - 1.0) / (topMach - 1.0));
                    ramp = ramp * ramp * (3.0 - 2.0 * ramp);
                    volume *= (float) (1.0 + OverdriveSettings.STAGE2_WIND_CURVE.get() * ramp);
                } else {
                    volume *= SoundSettings.WIND_PUSH_VOLUME.get().floatValue();
                }

                SoundEvent desired = tier >= 2 ? ModSounds.WIND_STAGE2 : ModSounds.WIND_STAGE1;
                if (windSound != null && !windSound.matches(desired)) {
                    windSound.fadeOut();
                    windSound = null;
                }

                if (windSound == null) {
                    windSound = new WindLoopSound(desired);
                    mc.getSoundManager().play(windSound);
                    LOG.debug("wind loop started (stage {}, event {})", stage, desired.location());
                }

                windSound.setTarget(volume, pitch);
            } else if (windSound != null) {
                windSound.fadeOut();
                if (windSound.isStopped()) {
                    windSound = null;
                }
            }
        }
    }

    // Separate enter and release speeds keep the loops from flickering around Mach 1.
    private static int windTier(double speed) {
        fastWind = speed >= (fastWind ? FAST_WIND_RELEASE : MACH_ONE);
        return fastWind ? 2 : 1;
    }
}
