package one.ruri.superflight.mixin;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import one.ruri.superflight.client.flight.elytra.ElytraPhysics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerElytraStartBlockMixin {
    @Inject(method = "tryToStartFallFlying", at = @At("HEAD"), cancellable = true)
    private void superflight$blockJumpIntoGlide(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof LocalPlayer player && ElytraPhysics.wearingUnit(player)) {
            cir.setReturnValue(false);
        }
    }
}
