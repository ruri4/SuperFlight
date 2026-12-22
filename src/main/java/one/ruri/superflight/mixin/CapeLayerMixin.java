package one.ruri.superflight.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import one.ruri.superflight.client.flight.ElytraPhysics;
import one.ruri.superflight.client.render.ContrailRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CapeLayer.class)
public abstract class CapeLayerMixin {
    @Inject(method = "submit", at = @At("HEAD"), cancellable = true)
    private void superflight$hideCapeWithCore(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords,
        AvatarRenderState state, float yRot, float xRot, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        if (!(mc.level.getEntity(state.id) instanceof AbstractClientPlayer player)) {
            return;
        }
        if (player instanceof LocalPlayer localPlayer) {
            if (localPlayer == Minecraft.getInstance().player && ElytraPhysics.wearingUnit(localPlayer)) {
                ci.cancel();
            }
        } else {
            if (ContrailRenderer.isRemoteUnitWorn(player)) {
                ci.cancel();
            }
        }
    }
}
