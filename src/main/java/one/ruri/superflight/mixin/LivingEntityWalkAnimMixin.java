package one.ruri.superflight.mixin;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import one.ruri.superflight.client.flight.elytra.ElytraPhysics;
import one.ruri.superflight.client.render.remote.RemotePilots;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityWalkAnimMixin {
    @Inject(method = "updateWalkAnimation", at = @At("HEAD"), cancellable = true)
    private void superflight$suppressWalkAnimation(float partialTick, CallbackInfo ci) {
        if ((Object) this instanceof LocalPlayer player) {
            if (ElytraPhysics.ownsLimbAnimation(player)) {
                ci.cancel();
            }
        } else {
            if ((Object) this instanceof Player) {
                LivingEntity self = (LivingEntity) (Object) this;
                float swing = RemotePilots.remoteLimbSwing(self);
                if (swing >= 0.0F) {
                    self.walkAnimation.update(swing, 0.4F, 1.0F);
                    ci.cancel();
                }
            }
        }
    }
}
