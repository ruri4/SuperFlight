package one.ruri.superflight.mixin;

import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.client.flight.elytra.ElytraPhysics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public class LocalPlayerCreativeFlightMixin {
    @Inject(method = "aiStep", at = @At("TAIL"))
    private void superflight$blockCreativeFlightToggle(CallbackInfo ci) {
        LocalPlayer player = (LocalPlayer) (Object) this;
        if (!player.isSpectator()) {
            ElytraPhysics.suppressCreativeFlight(player);
        }
    }
}
