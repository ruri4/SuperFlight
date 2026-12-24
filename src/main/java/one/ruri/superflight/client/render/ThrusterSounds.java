package one.ruri.superflight.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.ModSounds;

/** Computes gain and plays thruster deploy and stow sounds. */
final class ThrusterSounds {
    private ThrusterSounds() {}

    static float thrusterGain() {
        if (!FxConfig.SPEC.isLoaded()) {
            return 1.0F;
        } else {
            return !FxConfig.ENABLE_SOUND.get()
                    ? 0.0F
                    : (float) (FxConfig.JETPACK_BUILD_VOLUME.get() * FxConfig.MASTER_VOLUME.get());
        }
    }

    static void playBuildSound() {
        playThrusterSound(ModSounds.THRUSTER_DEPLOY, 0.9F * thrusterGain(), 1.0F);
    }

    static void playThrusterSound(SoundEvent event, float volume, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && event != null) {
            if (FxConfig.SPEC.isLoaded() && FxConfig.ENABLE_SOUND.get()) {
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
