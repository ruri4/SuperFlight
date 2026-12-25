package one.ruri.superflight.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import one.ruri.superflight.client.camera.CameraController;
import one.ruri.superflight.client.flight.attitude.RealisticFlight;
import one.ruri.superflight.client.flight.attitude.RenderAttitude;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public class ItemInHandRollMixin {
    @Inject(method = "submitHandsWithItems", at = @At("HEAD"))
    private void superflight$handRoll(
            float partialTicks,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            PlayerRenderState playerState,
            FirstPersonHandsAndItemsRenderState state,
            CallbackInfo ci) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && RealisticFlight.isRealisticFlying(player) && CameraController.cameraOverridesEnabled()) {
            poseStack.rotateDegrees(Axis.ZP, RenderAttitude.getRenderRoll());
        }
    }
}
