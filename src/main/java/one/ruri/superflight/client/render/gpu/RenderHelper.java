package one.ruri.superflight.client.render.gpu;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.joml.Matrix3f;
import org.joml.Vector3f;

public final class RenderHelper {
    private RenderHelper() {}

    public static Matrix3f inverseViewRotation() {
        Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
        Vector3f right = new Vector3f(camera.leftVector()).negate();
        Vector3f up = new Vector3f(camera.upVector());
        Vector3f back = new Vector3f(camera.forwardVector()).negate();
        Matrix3f matrix = new Matrix3f();
        matrix.setColumn(0, right);
        matrix.setColumn(1, up);
        matrix.setColumn(2, back);
        return matrix;
    }
}
