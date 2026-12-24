package one.ruri.superflight.client.audio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.ModSounds;
import one.ruri.superflight.client.flight.FlightState;
import one.ruri.superflight.client.flight.StageSpeeds;
import one.ruri.superflight.client.render.EffectEditMode;
import one.ruri.superflight.config.client.CompatSettings;
import one.ruri.superflight.config.client.GeneralSettings;
import one.ruri.superflight.config.client.SoundSettings;
import org.slf4j.Logger;

public final class VoiceCallout {
    private static final Logger LOG = ModLog.forClass(VoiceCallout.class);
    private static final long CRITICAL_GAP_MS = 4000L;
    private static final long OD_READY_GAP_MS = 5000L;
    private static boolean bingoFired;
    private static boolean lowFired;
    private static boolean refuelLatch = true;
    private static boolean lockWasActive;
    private static boolean overdriveWasStage3;
    private static boolean odReadyWasArmed;
    private static boolean heatWarnWasActive;
    private static boolean heatCritWasActive;
    private static int heatVoiceDelay = -1;
    private static long nextCriticalMs;
    private static long nextOdReadyMs;
    private static final float VOICE_VOLUME_FALLBACK = 1.0F;

    public static void onClientTick() {
        FlightState flight = FlightState.current();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            bingoFired = false;
            lowFired = false;
            refuelLatch = true;
            lockWasActive = false;
            overdriveWasStage3 = false;
            odReadyWasArmed = false;
            heatWarnWasActive = false;
            heatCritWasActive = false;
            heatVoiceDelay = -1;
        } else {
            long now = System.currentTimeMillis();
            boolean flying = mc.player.isFallFlying();
            double percent = flight.tank().percent();
            if (percent > 55.0) {
                bingoFired = false;
            }

            if (percent > 15.0) {
                lowFired = false;
            }

            if (flying && !bingoFired && percent <= 50.0) {
                bingoFired = true;
                call(ModSounds.VOICE_BINGO_FUEL);
            }

            if (flying && !lowFired && percent <= 10.0) {
                lowFired = true;
                call(ModSounds.VOICE_FUEL_LOW);
            }

            if (flying && percent <= 1.0 && percent > 0.0 && now >= nextCriticalMs) {
                nextCriticalMs = now + 4000L;
                call(ModSounds.VOICE_FUEL_CRITICAL);
            }

            if (percent <= 99.5) {
                refuelLatch = false;
            } else if (!refuelLatch) {
                refuelLatch = true;
                if (!flying) {
                    call(ModSounds.VOICE_REFUEL_COMPLETE);
                }
            }

            int stage = flight.stage();
            if (stage == 3 && !overdriveWasStage3) {
                call(ModSounds.VOICE_INITIATING_OVERDRIVE);
            }

            overdriveWasStage3 = stage == 3;
            boolean armed = flying
                    && stage == 2
                    && mc.player.getDeltaMovement().length() >= StageSpeeds.overdriveArmSpeed()
                    && flight.overdrive().available();
            if (armed && !odReadyWasArmed && now >= nextOdReadyMs) {
                nextOdReadyMs = now + 5000L;
                call(ModSounds.VOICE_OD_READY);
            }

            odReadyWasArmed = armed;
            boolean locked = flight.speedHold().locked();
            if (locked && !lockWasActive) {
                call(ModSounds.VOICE_SPEED_LOCK);
            }

            lockWasActive = locked;
            boolean heatWarn = HeatAlarm.active();
            boolean heatCrit = HeatAlarm.critical();
            if (heatCrit && !heatCritWasActive) {
                heatVoiceDelay = -1;
                LOG.debug("voice callout: overheat land ({} % of cap)", Math.round(HeatAlarm.ratio() * 100.0));
                call(ModSounds.VOICE_OVERHEAT_LAND);
            } else if (heatWarn && !heatWarnWasActive && !heatCrit) {
                heatVoiceDelay = 30;
            }

            if (heatVoiceDelay > 0) {
                heatVoiceDelay--;
                if (heatVoiceDelay == 0 && HeatAlarm.active() && !HeatAlarm.critical()) {
                    LOG.debug("voice callout: overheat warning ({} % of cap)", Math.round(HeatAlarm.ratio() * 100.0));
                    call(ModSounds.VOICE_OVERHEAT_WARNING);
                }
            }

            heatWarnWasActive = heatWarn;
            heatCritWasActive = heatCrit;
        }
    }

    private static float voiceVolume() {
        return (float) (SoundSettings.VOICE_VOLUME.get() * SoundSettings.MASTER_VOLUME.get());
    }

    private static void call(SoundEvent sound) {
        if (sound != null) {
            if (CompatSettings.ENABLE_VOICE_CALLOUTS.get()) {
                if (GeneralSettings.ENABLE_SOUND.get()) {
                    try {
                        Minecraft mc = Minecraft.getInstance();
                        if (mc.getSoundManager() != null) {
                            float gain = voiceVolume();
                            LOG.debug("voice callout gain={}", gain);
                            EffectEditMode.playSound(
                                    mc.getSoundManager(), SimpleSoundInstance.forUI(Holder.direct(sound), 1.0F, gain));
                        }
                    } catch (RuntimeException error) {
                        LOG.warn("voice callout failed: {}", error.toString());
                    }
                }
            }
        }
    }

    public static void previewVoice() {
        call(ModSounds.VOICE_BINGO_FUEL);
    }

    public static void overdriveCancelled() {
        call(ModSounds.VOICE_OVERDRIVE_CANCELLED);
    }

    public static void warpJump() {
        call(ModSounds.VOICE_WARP_JUMP);
    }

    public static void boundaryReached() {
        call(ModSounds.VOICE_BOUNDARY_REACHED);
    }

    public static void autopilotEngaged() {
        call(ModSounds.VOICE_AUTOPILOT_ENGAGED);
    }

    public static void autopilotWarning() {
        call(ModSounds.VOICE_AUTOPILOT_WARNING);
    }

    public static void pullUp() {
        call(ModSounds.VOICE_PULL_UP);
    }
}
