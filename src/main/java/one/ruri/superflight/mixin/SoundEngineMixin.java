package one.ruri.superflight.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import one.ruri.superflight.client.audio.ElytraSoundMute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundEngine.class)
public class SoundEngineMixin {
    private static final ThreadLocal<Boolean> SUPERFLIGHT_REPLAY = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void superflight$playSound(SoundInstance sound, CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
        if (!Boolean.TRUE.equals(SUPERFLIGHT_REPLAY.get())) {
            SoundInstance replacement = ElytraSoundMute.filterSound(sound);
            if (replacement != null) {
                if (replacement != sound) {
                    cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.getSoundManager() != null) {
                        SUPERFLIGHT_REPLAY.set(Boolean.TRUE);

                        try {
                            mc.getSoundManager().play(replacement);
                        } finally {
                            SUPERFLIGHT_REPLAY.set(Boolean.FALSE);
                        }
                    }
                }
            } else {
                cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
            }
        }
    }
}
