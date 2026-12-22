package one.ruri.superflight.client.camera;

import net.minecraft.client.Camera;
import one.ruri.superflight.mixin.CameraInvoker;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class CameraRollHelper {
    private CameraRollHelper() {}

    public static void applyRotation(Camera camera, float yaw, float pitch, float roll) {
        if (camera instanceof CameraInternalAccess access) {
            access.superflight$applyYawPitchRoll(yaw, pitch, roll);
        }
    }

    public static float currentRoll(Camera camera) {
        if (camera instanceof CameraInvoker invoker) {
            Quaternionf rotation = invoker.superflight$rotation();
            Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F).rotate(rotation);
            return (float) Math.toDegrees(Math.atan2(up.x, up.y));
        } else {
            return 0.0F;
        }
    }
}
