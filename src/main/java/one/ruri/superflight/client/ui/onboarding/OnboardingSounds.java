package one.ruri.superflight.client.ui.onboarding;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvents;
import one.ruri.superflight.ModSounds;
import one.ruri.superflight.client.audio.WindLoopSound;

/** Plays wind loop and UI sound effects for the onboarding screen. */
final class OnboardingSounds {
    private WindLoopSound wind;

    OnboardingSounds() {}

    void startWind() {
        if (this.wind == null) {
            this.wind = new WindLoopSound(ModSounds.WIND_STAGE1);
            this.wind.setTarget(0.2F, 1.0F);
            Minecraft.getInstance().getSoundManager().play(this.wind);
        }
    }

    void stopWind() {
        if (this.wind != null) {
            this.wind.fadeOut();
            this.wind = null;
        }
    }

    void playHover() {
        Minecraft.getInstance()
                .getSoundManager()
                .play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.7F, 0.25F));
    }

    void playClick() {
        Minecraft.getInstance()
                .getSoundManager()
                .play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.05F, 0.65F));
    }

    void playBoom() {
        Minecraft.getInstance()
                .getSoundManager()
                .play(SimpleSoundInstance.forUI(Holder.direct(ModSounds.BOOM_STAGE2), 1.0F, 0.48F));
    }
}
