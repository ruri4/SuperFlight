package one.ruri.superflight.mixin;

import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import one.ruri.superflight.item.MachDriveItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerElytraFlyMixin {
    @Inject(method = "tryToStartFallFlying", at = @At("HEAD"), cancellable = true)
    private void superflight$acceptUnitGlide(CallbackInfoReturnable<Boolean> cir) {
        Player self = (Player) (Object) this;
        if (!self.level().isClientSide()) {
            if (!self.onGround()
                    && !self.isFallFlying()
                    && !self.isInLiquid()
                    && !self.hasEffect(MobEffects.LEVITATION)) {
                ItemStack chest = self.getItemBySlot(EquipmentSlot.CHEST);
                if (chest.getItem() instanceof MachDriveItem drive && drive.canElytraFly(chest, self)) {
                    self.startFallFlying();
                    cir.setReturnValue(true);
                }
            }
        }
    }
}
