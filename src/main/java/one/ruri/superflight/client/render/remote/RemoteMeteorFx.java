package one.ruri.superflight.client.render.remote;

import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.render.FlightShake;
import one.ruri.superflight.client.render.gpu.*;
import one.ruri.superflight.client.render.meteor.OdExitRays;
import one.ruri.superflight.client.render.meteor.OdMeteorFx;
import one.ruri.superflight.config.client.CameraSettings;
import one.ruri.superflight.fabric.client.FabricClientBridge;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/**
 * Renders overdrive meteor effects for remote pilots.
 */
public final class RemoteMeteorFx {
    private static final Logger LOG = ModLog.forClass(RemoteMeteorFx.class);
    private static @Nullable GpuTextureView remoteSceneDepthView;

    private RemoteMeteorFx() {}

    /**
     * Remote depth is consumed as a texture view; this entry point only keeps older callers with a
     * raw texture id compiling. {@link #setRemoteSceneDepthView} is the state that is used.
     */
    public static void setRemoteSceneDepth(int texture, int width, int height) {}

    public static void setRemoteSceneDepthView(@Nullable GpuTextureView view) {
        remoteSceneDepthView = view;
    }

    public static void renderRemote(
            Minecraft mc,
            Vec3 head,
            Vec3 axis,
            float time,
            float ramp,
            float odElapsed,
            float scale,
            float distanceGain,
            float shakeScale,
            Quaternionf attitude,
            float rayScale) {
        if (OdMeteorFx.ensureInitialized() && mc != null && mc.level != null) {
            float shakeAmp = (float) (FlightShake.odShakeEnabled() ? CameraSettings.OD_METEOR_SHAKE.get() : 0.0);
            shakeAmp *= Math.min(1.0F, ramp) * Math.max(0.0F, shakeScale);
            if (shakeAmp > 0.001F) {
                double st = time * 41.0;
                head = head.add(new Vec3(
                                Math.sin(st * 1.7) + 0.6 * Math.sin(st * 4.3 + 1.1),
                                Math.cos(st * 2.1) + 0.6 * Math.cos(st * 5.1 + 2.3),
                                Math.sin(st * 3.3 + 0.7))
                        .scale(shakeAmp * 0.5));
                axis = axis.add(new Vec3(Math.sin(st * 2.9), Math.cos(st * 3.7), Math.sin(st * 1.3))
                                .scale(shakeAmp * 0.02))
                        .normalize();
            }

            Camera camera = mc.gameRenderer.mainCamera();
            Vec3 camPos = camera.position();
            Vec3 localHead = head.subtract(camPos);
            Vec3 localAxis = axis;
            Vec3 localCamPos = Vec3.ZERO;
            Matrix3f inverseViewRotation = RenderHelper.inverseViewRotation();
            Vector3f camForward = inverseViewRotation
                    .transform(new Vector3f(0.0F, 0.0F, -1.0F))
                    .normalize();
            Vector3f camUp = inverseViewRotation
                    .transform(new Vector3f(0.0F, 1.0F, 0.0F))
                    .normalize();
            Vector3f camRight = inverseViewRotation
                    .transform(new Vector3f(1.0F, 0.0F, 0.0F))
                    .normalize();
            if (camForward.lengthSquared() < 0.5F) {
                camForward = new Vector3f(camera.forwardVector());
                camUp = new Vector3f(camera.upVector());
                camRight = new Vector3f(camera.leftVector()).negate();
            }

            Vec3 bendLocal = Vec3.ZERO;
            if (attitude != null) {
                Vec3 nose = rotationVec(attitude, 0.0, 0.0, 1.0);
                Vec3 bodyRight = rotationVec(attitude, 1.0, 0.0, 0.0);
                Vec3 bodyUp = rotationVec(attitude, 0.0, 1.0, 0.0);
                double maxSlant = Math.sin(Math.toRadians(40.0));
                double slipRight = Math.max(-maxSlant, Math.min(maxSlant, nose.dot(bodyRight)));
                double slipUp = Math.max(-maxSlant, Math.min(maxSlant, nose.dot(bodyUp)));
                Vec3 bendWorld = bodyRight.scale(-slipRight * 0.5 * 1.0).add(bodyUp.scale(-slipUp * 0.5 * 1.0));
                if (bendWorld.length() > maxSlant) {
                    bendWorld = bendWorld.normalize().scale(maxSlant);
                }

                bendLocal = bendWorld;
            }

            float gain = Math.max(1.0F, Math.min(20000.0F, distanceGain));
            float effectiveScale = scale * gain;
            float shaderTime = time * 3.0F;
            float aspect = (float) Math.max(mc.getWindow().getWidth(), 1)
                    / Math.max(mc.getWindow().getHeight(), 1);
            Matrix4f lens = FabricClientBridge.lastProjectionMatrix();
            float tanHalf = 1.0F / Math.max(lens.m11(), 1.0E-4F);
            GpuTextureView depthCopy = remoteSceneDepthView;
            int sceneW = depthCopy != null ? Math.max(1, depthCopy.getWidth(0)) : 1;
            int sceneH = depthCopy != null ? Math.max(1, depthCopy.getHeight(0)) : 1;
            float warm = OdMeteorFx.clamp01((odElapsed - 12.0F) / 2.0F);
            float flashAge = -1.0F;
            if (odElapsed >= 17.85F) {
                flashAge = Math.max(0.0F, odElapsed - 17.85F);
            }

            float flare = 0.0F;
            float exitFade = 1.0F;
            if (flashAge > 0.0F) {
                flare = flashAge < 0.03F ? flashAge / 0.03F : Math.max(0.0F, 1.0F - (flashAge - 0.03F) / 0.42F);
                exitFade = Math.max(0.0F, 1.0F - flashAge / 0.42F);
            }

            float[] u = new float[44];
            u[3] = tanHalf;
            u[4] = camRight.x();
            u[5] = camRight.y();
            u[6] = camRight.z();
            u[7] = aspect;
            u[8] = camUp.x();
            u[9] = camUp.y();
            u[10] = camUp.z();
            u[11] = shaderTime;
            u[12] = camForward.x();
            u[13] = camForward.y();
            u[14] = camForward.z();
            u[15] = ramp;
            u[16] = (float) localHead.x;
            u[17] = (float) localHead.y;
            u[18] = (float) localHead.z;
            u[19] = effectiveScale;
            u[20] = (float) localAxis.x;
            u[21] = (float) localAxis.y;
            u[22] = (float) localAxis.z;
            u[23] = 1.8F;
            u[24] = (float) bendLocal.x;
            u[25] = (float) bendLocal.y;
            u[26] = (float) bendLocal.z;
            u[28] = flashAge;
            u[29] = exitFade;
            u[30] = warm;
            u[31] = flare;
            u[32] = 126.0F;
            u[33] = 5.2F;
            u[36] = 1.0F;
            u[38] = depthCopy != null ? 1.0F : 0.0F;
            u[40] = sceneW;
            u[41] = sceneH;
            u[42] = lens.m22();
            u[43] = lens.m32();
            try {
                MachRender.drawFullscreenDepthOverlay(
                        "Superflight OdMeteor",
                        OdMeteorFx.PIPELINE,
                        OdMeteorFx.UBO_NAME,
                        GpuUploads.packFloats(u),
                        "uDepthTex",
                        depthCopy);
                OdExitRays.setOcclusionDepthView(depthCopy);
                OdExitRays.draw(localHead, localCamPos, camRight, camUp, camForward, flashAge, rayScale);
            } catch (Throwable error) {
                // Render failures must not abort frame rendering, and failed skips later passes.
                OdMeteorFx.failed = true;
                LOG.error("remote od meteor pass failed", error);
            }
        }
    }

    private static Vec3 rotationVec(Quaternionf rotation, double x, double y, double z) {
        Vector3f v = new Vector3f((float) x, (float) y, (float) z);
        v.rotate(rotation);
        return new Vec3(v.x, v.y, v.z);
    }
}
