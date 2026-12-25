package one.ruri.superflight.client.render.afterburner;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.render.gpu.*;
import one.ruri.superflight.client.render.model.ModelAnchor;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class AfterburnerGeometry {
    private static final BindGroupLayout CIRCLE_UBO = MachPipelines.uboLayout("AbCircleParams");
    private static final RenderPipeline CIRCLE_PIPELINE = MachPipelines.createFullscreenOverlayPipeline(
            "ab_circle", "core/mach_ab_circle", CIRCLE_UBO, MachPipelines.BLEND_ONE_ONE);

    private static final float MODEL_ANCHOR_LIMIT = (float) Math.toRadians(25.0);

    private AfterburnerGeometry() {}

    static void drawCircle(
            Vec3 camPos,
            Vec3 origin,
            Vec3 normal,
            Vec3 right,
            Vec3 up,
            Vector3f camForward,
            Vector3f camUp,
            Vector3f camRight,
            double time) {
        double radius = 0.14 * (0.82 + 0.18 * AfterburnerFx.draw);
        float spin = (float) (time * 0.018);
        float intensity = (float) (AfterburnerFx.draw * (0.85 + 0.15 * Math.sin(time * 0.12)));
        MachRender.CameraBasis basis = MachRender.cameraBasis(camForward, camUp, camRight, Minecraft.getInstance());
        float[] ubo = new float[32];
        PlumeRenderer.putVec4(ubo, 0, (float) camPos.x, (float) camPos.y, (float) camPos.z, basis.tanHalfFov());
        PlumeRenderer.putVec4(ubo, 4, basis.right().x, basis.right().y, basis.right().z, basis.aspect());
        PlumeRenderer.putVec4(ubo, 8, basis.up().x, basis.up().y, basis.up().z, (float) radius);
        PlumeRenderer.putVec4(
                ubo, 12, basis.forward().x, basis.forward().y, basis.forward().z, (float) AfterburnerFx.draw);
        PlumeRenderer.putVec4(ubo, 16, (float) origin.x, (float) origin.y, (float) origin.z, spin);
        PlumeRenderer.putVec4(ubo, 20, (float) normal.x, (float) normal.y, (float) normal.z, (float)
                (0.14 * Math.pow(AfterburnerFx.plume, 1.5)));
        PlumeRenderer.putVec4(ubo, 24, (float) right.x, (float) right.y, (float) right.z, intensity);
        PlumeRenderer.putVec4(ubo, 28, (float) up.x, (float) up.y, (float) up.z, (float) (time * 0.05));
        MachRender.drawFullscreenOverlay(
                "Superflight AB Circle", CIRCLE_PIPELINE, "AbCircleParams", GpuUploads.packFloats(ubo));
    }

    public static Vector3f toVector(Vec3 vector) {
        return new Vector3f((float) vector.x, (float) vector.y, (float) vector.z);
    }

    static Quaternionf modelAnchorDelta(Vector3f camRight, Vector3f camUp, Vector3f camForward) {
        if (!ModelAnchor.fresh()) {
            return null;
        }

        Matrix4f captured = ModelAnchor.matrix();
        Matrix3f model = new Matrix3f();

        for (int column = 0; column < 3; column++) {
            Vector3f axis = captured.getColumn(column, new Vector3f());
            if (axis.lengthSquared() < 1.0E-8F) {
                return null;
            }

            model.setColumn(column, axis.normalize());
        }

        Quaternionf modelRotation = new Quaternionf().setFromNormalized(model);
        Matrix3f expected = new Matrix3f();
        expected.setRow(0, new Vector3f(camRight));
        expected.setRow(1, new Vector3f(camUp));
        expected.setRow(2, new Vector3f(-camForward.x, -camForward.y, -camForward.z));
        Quaternionf expectedRotation = new Quaternionf().setFromNormalized(expected);
        Quaternionf deltaCamera = new Quaternionf(modelRotation).mul(new Quaternionf(expectedRotation).conjugate());
        float angle = Math.abs(deltaCamera.angle());
        if (angle > 3.141592653589793) {
            angle = (float) (6.283185307179586 - angle);
        }

        if (angle > MODEL_ANCHOR_LIMIT) {
            return null;
        } else {
            return new Quaternionf(expectedRotation)
                    .conjugate()
                    .mul(deltaCamera)
                    .mul(expectedRotation);
        }
    }

    public static Vec3 rotateVec(Vec3 vector, Quaternionf rotation) {
        Vector3f v = new Vector3f((float) vector.x, (float) vector.y, (float) vector.z);
        v.rotate(rotation);
        return new Vec3(v.x, v.y, v.z);
    }
}
