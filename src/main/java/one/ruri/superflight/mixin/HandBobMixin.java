package one.ruri.superflight.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.flight.DabrBoost;
import one.ruri.superflight.client.flight.RealisticFlight;
import one.ruri.superflight.client.flight.Stage3Sequence;
import one.ruri.superflight.client.render.RemoteFxRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class HandBobMixin {
    @Inject(method = "bobView", at = @At("HEAD"), cancellable = true)
    private void superflight$noViewBob(CameraRenderState cameraState, PoseStack poseStack, CallbackInfo ci) {
        if (modCameraFxActive()) {
            ci.cancel();
        }
    }

    @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
    private void superflight$noHurtBob(CameraRenderState cameraState, PoseStack poseStack, CallbackInfo ci) {
        if (modCameraFxActive()) {
            ci.cancel();
        }
    }

    private static boolean modCameraFxActive() {
        if (FxConfig.SPEC.isLoaded() && !FxConfig.ENABLE_CAMERA_OVERRIDES.get()) {
            return false;
        } else {
            Minecraft mc = Minecraft.getInstance();
            if (RealisticFlight.isRealisticFlying(mc.player)) {
                return true;
            } else {
                return DabrBoost.getStage() < 3 && Stage3Sequence.getState() == 0
                        ? RemoteFxRenderer.remoteEffectsRecent()
                        : true;
            }
        }
    }
}
