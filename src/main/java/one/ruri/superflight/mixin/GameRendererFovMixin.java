package one.ruri.superflight.mixin;

import one.ruri.superflight.client.camera.CameraController;
import one.ruri.superflight.client.camera.FovHandler;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public class GameRendererFovMixin {
    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
    private void superflight$computeFov(float partialTicks, CallbackInfoReturnable<Float> cir) {
        Camera camera = (Camera) (Object) this;
        float base = cir.getReturnValue();
        double fov = FovHandler.computeFov(camera, partialTicks, base);
        fov = CameraController.computeFov(camera, partialTicks, fov);
        if (fov != (double) base) {
            cir.setReturnValue((float) fov);
        }
    }
}
