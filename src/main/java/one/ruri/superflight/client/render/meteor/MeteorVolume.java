package one.ruri.superflight.client.render.meteor;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.UniformType;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.render.effect.*;
import one.ruri.superflight.client.render.gpu.*;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.slf4j.Logger;

/** Owns the raw meteor volume pipeline and draws airflow and vapour volumes. */
final class MeteorVolume {
    private static final Logger LOG = ModLog.forClass(MeteorVolume.class);
    private static final String METEOR_UBO = "RawMeteorParams";
    private static final BindGroupLayout METEOR_LAYOUT = BindGroupLayout.builder()
            .withUniform(METEOR_UBO, UniformType.UNIFORM_BUFFER)
            .build();
    private static final RenderPipeline METEOR_PIPELINE = MachPipelines.createFullscreenOverlayPipeline(
            "raw_meteor", "core/mach_raw_meteor", METEOR_LAYOUT, MachPipelines.BLEND_ONE_ONE);
    static float airflowTint;

    private MeteorVolume() {}

    static void drawVolume(
            Minecraft mc,
            LevelRenderFrame frame,
            Vec3 head,
            Vec3 axis,
            float time,
            float length,
            float radius,
            float flow,
            float whitenAmount,
            float intensity,
            float coneShape,
            float densityMul,
            float disk,
            float seed,
            float sphereStrength) {
        Camera camera = mc.gameRenderer.mainCamera();
        Vec3 camPos = camera.position();
        double camDist = camPos.distanceTo(head);
        float firstPerson = (float) Math.max(0.0, Math.min(1.0, (3.0 - camDist) / 1.5));
        Quaternionf localRotation = null;
        Vec3 localCamPos = Vec3.ZERO;
        Vec3 localAxis = axis;
        Vec3 localBodyCentre = null;
        Vec3 bodyCentre = mc.player == null
                ? head
                : EffectAnchor.origin(mc.player, frame.partialTick().getGameTimeDeltaPartialTick(false), 0.9);
        Vec3 localHead;
        if (mc.player != null && EffectSpace.active(mc.player)) {
            localRotation = EffectSpace.rotation();
            Vec3 playerPos = mc.player.getPosition(frame.partialTick().getGameTimeDeltaPartialTick(false));
            localCamPos = EffectSpace.toLocal(localRotation, camPos.subtract(playerPos));
            localHead = EffectSpace.toLocal(localRotation, head.subtract(playerPos));
            localAxis = EffectSpace.toLocal(localRotation, axis);
            localBodyCentre = EffectSpace.toLocal(localRotation, bodyCentre.subtract(playerPos));
            Vec3 localUp = EffectSpace.up();
            localHead = localUp.scale(0.35).add(localAxis.scale(1.2)).add(EffectOffsets.raw("airflow"));
            if (mc.options.getCameraType().isFirstPerson()) {
                localHead = localCamPos.add(localAxis.scale(2.0));
                localBodyCentre = localCamPos;
            }
        } else {
            localHead = head.subtract(camPos);
            localBodyCentre = bodyCentre.subtract(camPos);
        }

        float tintMix = airflowTint;
        float flameR = (float) (MeteorShape.blueFlameR() + (1.0 - MeteorShape.blueFlameR()) * tintMix);
        float flameG = (float) (MeteorShape.blueFlameG() + (0.55 - MeteorShape.blueFlameG()) * tintMix);
        float flameB = (float) (MeteorShape.blueFlameB() + (0.18 - MeteorShape.blueFlameB()) * tintMix);
        float sharpness = 2.35F + (MeteorShape.tailSharpness() - 2.35F) * RawMeteorRenderer.stage3Ramp;
        Matrix3f inverseViewRotation = RenderHelper.inverseViewRotation();
        Vector3f camForward =
                inverseViewRotation.transform(new Vector3f(0.0F, 0.0F, -1.0F)).normalize();
        Vector3f camUp =
                inverseViewRotation.transform(new Vector3f(0.0F, 1.0F, 0.0F)).normalize();
        Vector3f camRight =
                inverseViewRotation.transform(new Vector3f(1.0F, 0.0F, 0.0F)).normalize();
        if (camForward.lengthSquared() < 0.5F) {
            camForward = new Vector3f(camera.forwardVector());
            camUp = new Vector3f(camera.upVector());
            camRight = new Vector3f(camera.leftVector()).negate();
        }

        if (localRotation != null) {
            camForward = localVector(localRotation, camForward);
            camUp = localVector(localRotation, camUp);
            camRight = localVector(localRotation, camRight);
        }

        MachRender.CameraBasis basis = MachRender.cameraBasis(camForward, camUp, camRight, mc);
        float[] u = new float[48];
        u[0] = time;
        u[1] = intensity;
        u[2] = flow;
        u[3] = whitenAmount;
        u[4] = flameR;
        u[5] = flameG;
        u[6] = flameB;
        u[7] = coneShape;
        u[8] = densityMul;
        u[9] = disk;
        u[10] = seed;
        u[11] = sharpness;
        u[12] = MeteorShape.holeRadius();
        u[13] = MeteorShape.holeFeather();
        u[14] = MeteorShape.holeMin();
        u[15] = firstPerson;
        u[16] = (float) localBodyCentre.x;
        u[17] = (float) localBodyCentre.y;
        u[18] = (float) localBodyCentre.z;
        u[19] = MeteorShape.sphereRadius();
        u[20] = MeteorShape.sphereFeather();
        u[21] = MeteorShape.sphereMin();
        u[22] = sphereStrength * (1.0F - firstPerson);
        u[23] = basis.tanHalfFov();
        u[24] = (float) localCamPos.x;
        u[25] = (float) localCamPos.y;
        u[26] = (float) localCamPos.z;
        u[27] = basis.aspect();
        u[28] = basis.right().x;
        u[29] = basis.right().y;
        u[30] = basis.right().z;
        u[31] = length;
        u[32] = basis.up().x;
        u[33] = basis.up().y;
        u[34] = basis.up().z;
        u[35] = radius;
        u[36] = basis.forward().x;
        u[37] = basis.forward().y;
        u[38] = basis.forward().z;
        u[40] = (float) localHead.x;
        u[41] = (float) localHead.y;
        u[42] = (float) localHead.z;
        u[44] = (float) localAxis.x;
        u[45] = (float) localAxis.y;
        u[46] = (float) localAxis.z;
        try {
            MachRender.drawFullscreenOverlay(
                    "Superflight RawMeteor", METEOR_PIPELINE, METEOR_UBO, GpuUploads.packFloats(u));
        } catch (Throwable error) {
            // Render failures must not abort frame rendering, and failed skips later passes.
            RawMeteorRenderer.failed = true;
            LOG.error("raw meteor pass failed", error);
        }
    }

    private static Vector3f localVector(Quaternionf rotation, Vector3f world) {
        Vec3 local = EffectSpace.toLocal(rotation, new Vec3(world.x, world.y, world.z));
        return new Vector3f((float) local.x, (float) local.y, (float) local.z);
    }
}
