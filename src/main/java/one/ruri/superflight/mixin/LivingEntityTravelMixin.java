package one.ruri.superflight.mixin;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.flight.elytra.ElytraPhysics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityTravelMixin {
    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void superflight$ownElytraPhysics(Vec3 travelVector, CallbackInfo ci) {
        if ((Object) this instanceof LocalPlayer player) {
            boolean enabled = ElytraPhysics.enabled(player);
            if (enabled) {
                ElytraPhysics.travel(player);
                ci.cancel();
            }
        }
    }
}
