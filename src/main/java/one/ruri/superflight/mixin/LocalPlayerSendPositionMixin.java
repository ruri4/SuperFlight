package one.ruri.superflight.mixin;

import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.client.world.ChunkSkip;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerSendPositionMixin {
    @Inject(method = "sendPosition", at = @At("HEAD"), cancellable = true)
    private void superflight$suppressPositionWhileSkipping(CallbackInfo ci) {
        if (ChunkSkip.shouldSuppressMovement()) {
            ci.cancel();
        }
    }
}
