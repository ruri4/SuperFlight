package one.ruri.superflight.client.audio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.ModSounds;
import one.ruri.superflight.client.flight.FlightState;
import one.ruri.superflight.client.render.EffectEditMode;
import one.ruri.superflight.client.survival.SurvivalClientState;
import one.ruri.superflight.config.client.GeneralSettings;
import one.ruri.superflight.config.client.SoundSettings;
import org.slf4j.Logger;

public final class HeatAlarm {
    private static final Logger LOG = ModLog.forClass(HeatAlarm.class);
    public static final double ON_RATIO = 0.7;
    public static final double OFF_RATIO = 0.66;
    public static final double WARM_RATIO = 0.7;
    public static final double WARM_OFF_RATIO = 0.66;
    public static final double CRITICAL_RATIO = 0.9;
    public static final double CRITICAL_OFF_RATIO = 0.87;
    private static final int REPEAT_TICKS = 20;
    private static final float BEEP_VOLUME = 0.5F;
    private static boolean active;
    private static boolean warm;
    private static boolean critical;
    private static int repeatTicks;
    private static SoundInstance beep;

    public static boolean active() {
        return active;
    }

    public static boolean warm() {
        return warm;
    }

    public static boolean critical() {
        return critical;
    }

    public static double ratio() {
        return SurvivalClientState.heatPercent() / 100.0;
    }

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            clear();
        } else {
            boolean live = SurvivalClientState.survivalActive()
                    && SurvivalClientState.hasCore()
                    && !SurvivalClientState.offline()
                    && !SurvivalClientState.creative()
                    && !mc.player.isSpectator()
                    && !mc.player.isCreative();
            double ratio = live ? ratio() : 0.0;
            if (!active && ratio >= 0.7) {
                active = true;
                warm = false;
                critical = false;
                repeatTicks = 0;
                playBeep();
                LOG.debug(
                        "core overheat alarm: {} % of cap ({} / {})",
                        new Object[] {
                            Math.round(ratio * 100.0),
                            String.format("%.1f", SurvivalClientState.heat()),
                            String.format("%.1f", SurvivalClientState.cap())
                        });
            } else if (active && (!live || ratio <= 0.66)) {
                active = false;
                warm = false;
                critical = false;
                repeatTicks = 0;
                stopBeep();
                LOG.debug("core overheat alarm cleared at {} % of cap", Math.round(ratio * 100.0));
            }

            if (active) {
                if (!warm && ratio >= 0.7) {
                    warm = true;
                    LOG.debug("core heat warning: {} % of cap", Math.round(ratio * 100.0));
                } else if (warm && ratio <= 0.66) {
                    warm = false;
                }

                if (!critical && ratio >= 0.9) {
                    critical = true;
                    playBeep();
                    repeatTicks = 20;
                    LOG.debug("core heat critical: {} % of cap, OFFLINE at 100 %", Math.round(ratio * 100.0));
                } else if (critical && ratio <= 0.87) {
                    critical = false;
                    repeatTicks = 0;
                }

                if (critical) {
                    boolean airborne =
                            mc.player.isFallFlying() || FlightState.current().hovering();
                    if (airborne) {
                        if (repeatTicks <= 0) {
                            playBeep();
                            repeatTicks = 20;
                        } else {
                            repeatTicks--;
                        }
                    } else {
                        repeatTicks = 0;
                    }
                }
            }
        }
    }

    private static void clear() {
        active = false;
        warm = false;
        critical = false;
        repeatTicks = 0;
        stopBeep();
    }

    private static float alarmGain() {
        return (float) (SoundSettings.ALARM_VOLUME.get() * SoundSettings.MASTER_VOLUME.get());
    }

    public static void previewAlarm() {
        playBeep();
    }

    private static void playBeep() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            if (GeneralSettings.ENABLE_SOUND.get()) {
                Vec3 position = mc.player == null ? Vec3.ZERO : mc.player.position();
                Identifier location = ModSounds.OVERHEAT_ALARM.location();
                beep = new SimpleSoundInstance(
                        location,
                        SoundSource.PLAYERS,
                        0.5F * alarmGain(),
                        1.0F,
                        RandomSource.create(),
                        false,
                        0,
                        Attenuation.NONE,
                        position.x,
                        position.y,
                        position.z,
                        true);
                EffectEditMode.playSound(mc.getSoundManager(), beep);
            }
        }
    }

    private static void stopBeep() {
        Minecraft mc = Minecraft.getInstance();
        if (beep != null) {
            mc.getSoundManager().stop(beep);
            beep = null;
        }
    }
}
