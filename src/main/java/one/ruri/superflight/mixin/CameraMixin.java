package one.ruri.superflight.mixin;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.camera.CameraController;
import one.ruri.superflight.client.camera.CameraHandler;
import one.ruri.superflight.client.camera.CameraRollHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void superflight$overrideCamera(float partialTicks, CallbackInfo ci) {
        CameraInvoker invoker = (CameraInvoker) this;
        Camera camera = (Camera) (Object) this;
        Entity entity = camera.entity();
        if (entity == null) {
            return;
        }
        double[] transform = CameraController.computeCamera(camera, entity, partialTicks);
        if (transform != null) {
            invoker.superflight$setPosition(new Vec3(transform[0], transform[1], transform[2]));
            CameraRollHelper.applyRotation(camera, (float) transform[3], (float) transform[4], 0.0F);
        }

        CameraHandler.computeCameraAngles(camera, partialTicks, camera.yRot(), camera.xRot(), 0.0F);
        CameraRollHelper.applyRotation(
                camera, CameraHandler.lastYaw(), CameraHandler.lastPitch(), CameraHandler.lastRoll());
    }
}
