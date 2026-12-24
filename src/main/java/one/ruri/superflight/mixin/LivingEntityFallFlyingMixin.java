package one.ruri.superflight.mixin;

import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import one.ruri.superflight.item.MachDriveItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityFallFlyingMixin {
    @Inject(method = "canGlide", at = @At("RETURN"), cancellable = true)
    private void superflight$checkUnitCanGlide(CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        ItemStack chest = self.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.getItem() instanceof MachDriveItem drive) {
            if (cir.getReturnValue()) {
                if (!drive.canElytraFly(chest, self)) {
                    cir.setReturnValue(false);
                }
            } else if (!self.onGround()
                    && !self.isPassenger()
                    && !self.hasEffect(MobEffects.LEVITATION)
                    && drive.canElytraFly(chest, self)) {
                cir.setReturnValue(true);
            }
        }
    }
}
