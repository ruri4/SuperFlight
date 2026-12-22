package one.ruri.superflight.mixin;

import one.ruri.superflight.client.flight.ShoulderAim;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class GameRendererPickMixin {
    @Inject(method = "pick", at = @At("TAIL"), require = 0)
    private void superflight$shoulderPick(float partialTicks, CallbackInfo ci) {
        ShoulderAim.pickFromCamera((Minecraft) (Object) this, partialTicks);
    }
}
