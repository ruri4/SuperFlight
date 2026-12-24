package one.ruri.superflight.mixin;

import net.minecraft.client.Camera;
import one.ruri.superflight.client.camera.CameraInternalAccess;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(Camera.class)
public abstract class CameraInternalsMixin implements CameraInternalAccess {
    private static final float DEG_TO_RAD = 0.017453292F;

    @Shadow
    private float xRot;

    @Shadow
    private float yRot;

    @Shadow
    private Quaternionf rotation;

    @Shadow
    private Vector3f forwards;

    @Shadow
    private Vector3f up;

    @Shadow
    private Vector3f left;

    @Shadow
    private int matrixPropertiesDirty;

    @Override
    public void superflight$applyYawPitchRoll(float yaw, float pitch, float roll) {
        this.xRot = pitch;
        this.yRot = yaw;
        this.rotation.rotationYXZ(3.1415927F - yaw * 0.017453292F, -pitch * 0.017453292F, -roll * 0.017453292F);
        this.forwards.set(new Vector3f(0.0F, 0.0F, -1.0F).rotate(this.rotation));
        this.up.set(new Vector3f(0.0F, 1.0F, 0.0F).rotate(this.rotation));
        this.left.set(new Vector3f(-1.0F, 0.0F, 0.0F).rotate(this.rotation));
        this.matrixPropertiesDirty |= 3;
    }
}
