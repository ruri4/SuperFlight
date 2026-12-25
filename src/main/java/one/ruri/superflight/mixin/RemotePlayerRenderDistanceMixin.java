package one.ruri.superflight.mixin;

import net.minecraft.client.player.RemotePlayer;
import one.ruri.superflight.client.render.remote.RemoteHeadSync;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RemotePlayer.class)
public abstract class RemotePlayerRenderDistanceMixin {
    @Inject(method = "shouldRenderAtSqrDistance", at = @At("HEAD"), cancellable = true)
    private void superflight$keepGhostVisible(double distanceSqr, CallbackInfoReturnable<Boolean> cir) {
        RemotePlayer self = (RemotePlayer) (Object) this;
        if (RemoteHeadSync.shouldIgnore(self)) {
            cir.setReturnValue(true);
        }
    }
}
