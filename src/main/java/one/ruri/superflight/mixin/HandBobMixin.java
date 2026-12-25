package one.ruri.superflight.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import one.ruri.superflight.client.flight.attitude.RealisticFlight;
import one.ruri.superflight.client.flight.state.FlightState;
import one.ruri.superflight.client.render.remote.RemoteFxRenderer;
import one.ruri.superflight.config.client.CompatSettings;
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
        FlightState flight = FlightState.current();
        if (!CompatSettings.ENABLE_CAMERA_OVERRIDES.get()) {
            return false;
        } else {
            Minecraft mc = Minecraft.getInstance();
            if (RealisticFlight.isRealisticFlying(mc.player)) {
                return true;
            } else {
                return flight.stage() < 3 && flight.overdrive().phase() == FlightState.Overdrive.OFF
                        ? RemoteFxRenderer.remoteEffectsRecent()
                        : true;
            }
        }
    }
}
