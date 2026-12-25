package one.ruri.superflight.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;
import one.ruri.superflight.client.flight.elytra.ElytraPhysics;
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

    /** Covers the change check too, so sneak still held once suppression ends gets sent. */
    @ModifyExpressionValue(
            method = "sendChanges",
            at =
                    @At(
                            value = "FIELD",
                            target =
                                    "Lnet/minecraft/client/player/ClientInput;keyPresses:Lnet/minecraft/world/entity/player/Input;"))
    private Input superflight$hideSneakFromServer(Input keys) {
        if (!keys.shift() || !ElytraPhysics.suppressSneak((LocalPlayer) (Object) this)) {
            return keys;
        }

        return new Input(keys.forward(), keys.backward(), keys.left(), keys.right(), keys.jump(), false, keys.sprint());
    }
}
