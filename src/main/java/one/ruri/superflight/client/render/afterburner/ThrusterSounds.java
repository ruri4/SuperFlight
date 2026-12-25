package one.ruri.superflight.client.render.afterburner;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import one.ruri.superflight.ModSounds;
import one.ruri.superflight.client.render.effect.EffectEditMode;
import one.ruri.superflight.config.client.GeneralSettings;
import one.ruri.superflight.config.client.SoundSettings;

/** Computes gain and plays thruster deploy and stow sounds. */
public final class ThrusterSounds {
    private ThrusterSounds() {}

    static float thrusterGain() {
        return !GeneralSettings.ENABLE_SOUND.get()
                ? 0.0F
                : (float) (SoundSettings.JETPACK_BUILD_VOLUME.get() * SoundSettings.MASTER_VOLUME.get());
    }

    public static void playBuildSound() {
        playThrusterSound(ModSounds.THRUSTER_DEPLOY, 0.9F * thrusterGain(), 1.0F);
    }

    static void playThrusterSound(SoundEvent event, float volume, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && event != null) {
            if (GeneralSettings.ENABLE_SOUND.get()) {
                EffectEditMode.playSound(
                        mc.getSoundManager(),
                        new SimpleSoundInstance(
                                event.location(),
                                SoundSource.PLAYERS,
                                volume,
                                pitch,
                                RandomSource.create(),
                                false,
                                0,
                                Attenuation.NONE,
                                0.0,
                                0.0,
                                0.0,
                                true));
            }
        }
    }
}
