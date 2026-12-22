package one.ruri.superflight.mixin;

import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.client.flight.ElytraPhysics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocalPlayer.class)
public class LocalPlayerSneakMixin {
    @Inject(method = "isShiftKeyDown", at = @At("HEAD"), cancellable = true)
    private void superflight$suppressSneakWhileFlying(CallbackInfoReturnable<Boolean> cir) {
        if (ElytraPhysics.suppressSneak((LocalPlayer) (Object) this)) {
            cir.setReturnValue(Boolean.FALSE);
        }
    }
}
