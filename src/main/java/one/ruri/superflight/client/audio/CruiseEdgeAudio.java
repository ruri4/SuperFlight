package one.ruri.superflight.client.audio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.ModSounds;
import one.ruri.superflight.client.hud.HudFrame;
import one.ruri.superflight.client.render.EffectEditMode;
import one.ruri.superflight.config.client.GeneralSettings;
import one.ruri.superflight.config.client.SoundSettings;
import org.slf4j.Logger;

public final class CruiseEdgeAudio {
    private static final Logger LOG = ModLog.forClass(CruiseEdgeAudio.class);
    private static final int STABLE_TICKS = 3;
    private static final long RATE_MS = 1500L;
    private static final int NONE = -2147483648;
    private static int committedTarget = -2147483648;
    private static int pendingTarget = -2147483648;
    private static int pendingTicks;
    private static long lastEnterMillis;
    private static long lastExitMillis;

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.level != null && !mc.isPaused()) {
            int target = HudFrame.stageTarget();
            if (target == committedTarget) {
                pendingTarget = -2147483648;
                pendingTicks = 0;
            } else if (target != pendingTarget) {
                pendingTarget = target;
                pendingTicks = 1;
            } else {
                pendingTicks++;
                if (pendingTicks >= 3) {
                    long now = System.currentTimeMillis();
                    if (target == 1 && committedTarget < 1) {
                        if (now - lastEnterMillis >= 1500L) {
                            lastEnterMillis = now;
                            play(true);
                        }
                    } else if (target < 1 && committedTarget >= 1 && now - lastExitMillis >= 1500L) {
                        lastExitMillis = now;
                        play(false);
                    }

                    committedTarget = target;
                    pendingTarget = -2147483648;
                    pendingTicks = 0;
                }
            }
        } else {
            committedTarget = -2147483648;
            pendingTarget = -2147483648;
            pendingTicks = 0;
        }
    }

    private static void play(boolean enter) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getSoundManager() != null && GeneralSettings.ENABLE_SOUND.get()) {
            float gain = (float) SoundSettings.MASTER_VOLUME.get().doubleValue()
                    * (float) SoundSettings.CRUISE_EDGE_VOLUME.get().doubleValue();
            EffectEditMode.playSound(
                    mc.getSoundManager(),
                    new SimpleSoundInstance(
                            (enter ? ModSounds.CRUISE_ENTER : ModSounds.CRUISE_EXIT).location(),
                            SoundSource.MASTER,
                            Math.max(0.05F, 0.85F * gain),
                            1.0F,
                            RandomSource.create(),
                            false,
                            0,
                            Attenuation.NONE,
                            0.0,
                            0.0,
                            0.0,
                            true));
            LOG.debug("cruise edge {} cue (gain {})", enter ? "enter" : "exit", String.format("%.2f", 0.85F * gain));
        }
    }
}
