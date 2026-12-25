package one.ruri.superflight.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import one.ruri.superflight.client.flight.attitude.RealisticFlight;
import one.ruri.superflight.client.render.model.HoverPose;
import one.ruri.superflight.client.render.model.SelfModelPoseBlend;
import one.ruri.superflight.client.render.remote.RemotePilotRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class PlayerRendererElytraPoseMixin {
    @Inject(method = "setupRotations", at = @At("HEAD"), cancellable = true)
    private void superflight$aircraftPose(
            AvatarRenderState state, PoseStack poseStack, float bodyRot, float entityScale, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        if (!(mc.level.getEntity(state.id) instanceof AbstractClientPlayer player)) {
            return;
        }
        boolean remote = RemotePilotRenderer.noteRemotePoseHook(player);
        if (remote && RemotePilotRenderer.shouldReplaceRemotePose(player)) {
            ci.cancel();
        } else if (RealisticFlight.isRealisticFlying(player) || SelfModelPoseBlend.isPoseBlending()) {
            ci.cancel();
        }
    }

    @Inject(method = "setupRotations", at = @At("TAIL"))
    private void superflight$hoverLean(
            AvatarRenderState state, PoseStack poseStack, float bodyRot, float entityScale, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.getEntity(state.id) instanceof AbstractClientPlayer player) {
            poseStack.rotateAround(HoverPose.lean(player, bodyRot), 0.0F, HoverPose.pivotHeight(player), 0.0F);
        }
    }
}
