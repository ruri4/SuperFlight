package one.ruri.superflight.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import one.ruri.superflight.item.MachDriveItem;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerMixin {
    @Inject(method = "renderArmorPiece", at = @At("HEAD"), cancellable = true)
    private void superflight$hideDriveCoreArmour(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, ItemStack itemStack,
        EquipmentSlot slot, int lightCoords, HumanoidRenderState state, CallbackInfo ci) {
        if (itemStack != null && itemStack.getItem() instanceof MachDriveItem) {
            ci.cancel();
        }
    }
}
