package one.ruri.superflight.client.render.meteor;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.flight.boost.BoostTransitions;
import one.ruri.superflight.client.flight.state.FlightState;
import one.ruri.superflight.client.render.FlightShake;
import one.ruri.superflight.client.render.TerrainSight;
import one.ruri.superflight.client.render.effect.EffectOffsets;
import one.ruri.superflight.client.render.effect.EffectSpace;
import one.ruri.superflight.client.render.gpu.*;
import one.ruri.superflight.config.client.*;
import one.ruri.superflight.fabric.client.FabricClientBridge;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.slf4j.Logger;

public final class OdMeteorFx {
    private static final Logger LOG = ModLog.forClass(OdMeteorFx.class);

    private static final float EDITOR_TAN_HALF_FOV = (float) Math.tan(Math.toRadians(35.0));

    private static final String WHEEL_ID = "odmeteor";

    public static final String UBO_NAME = "OdMeteorParams";
    private static final BindGroupLayout UBO_LAYOUT = MachPipelines.uboLayout(UBO_NAME);
    private static final BindGroupLayout DEPTH_LAYOUT = MachPipelines.samplerLayout("uDepthTex");
    public static final RenderPipeline PIPELINE = MachPipelines.createFullscreenDepthOverlayPipeline(
            "od_meteor", "core/mach_od_meteor", UBO_LAYOUT, DEPTH_LAYOUT, MachPipelines.BLEND_ONE_ONE);
    public static boolean failed;
    private static float lastScale = 0.04775549F;
    private static float lastCamDist = 5.0F;

    private OdMeteorFx() {}

    public static float clamp01(float value) {
        return value < 0.0F ? 0.0F : (value > 1.0F ? 1.0F : value);
    }

    public static boolean ensureInitialized() {
        return !failed;
    }

    private static Vector3f localVector(Quaternionf rotation, Vector3f world) {
        Vec3 local = EffectSpace.toLocal(rotation, new Vec3(world.x, world.y, world.z));
        return new Vector3f((float) local.x, (float) local.y, (float) local.z);
    }

    public static void render(
            Minecraft mc, LevelRenderFrame frame, Vec3 head, Vec3 axis, float time, float ramp, float exitSec) {
        FlightState flight = FlightState.current();
        if (ensureInitialized() && mc != null && mc.player != null) {
            float shakeAmp = (float) (FlightShake.odShakeEnabled() ? CameraSettings.OD_METEOR_SHAKE.get() : 0.0);
            shakeAmp *= Math.min(1.0F, ramp);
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
            double camDistWorld = camPos.distanceTo(head);
            lastCamDist = (float) Math.max(1.0, camDistWorld);
            float firstPerson =
                    camDistWorld < 0.75 ? (float) Math.max(0.0, Math.min(1.0, (0.75 - camDistWorld) / 0.5)) : 0.0F;
            Vec3 localCamPos = Vec3.ZERO;
            Vec3 localAxis = axis;
            Quaternionf localRotation = null;
            LocalPlayer player = mc.player;
            Vec3 playerPos = player.getPosition(frame.partialTick().getGameTimeDeltaPartialTick(false));
            Vec3 localHead;
            if (EffectSpace.active(player)) {
                localRotation = EffectSpace.rotation();
                localCamPos = EffectSpace.toLocal(localRotation, camPos.subtract(playerPos));
                localAxis = EffectSpace.toLocal(localRotation, axis);
                Vec3 localUp = EffectSpace.up();
                localHead = localUp.scale(0.35)
                        .add(localAxis.scale(1.2))
                        .add(EffectOffsets.raw("airflow"))
                        .add(EffectOffsets.raw("odmeteor"));
                if (mc.options.getCameraType().isFirstPerson()) {
                    localHead = localCamPos.add(localAxis.scale(2.0));
                }
            } else {
                localHead =
                        head.add(EffectOffsets.worldOffset(player, "odmeteor")).subtract(camPos);
                localCamPos = Vec3.ZERO;
            }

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

            if (localRotation != null) {
                camForward = localVector(localRotation, camForward);
                camUp = localVector(localRotation, camUp);
                camRight = localVector(localRotation, camRight);
            }

            Matrix4f lens = FabricClientBridge.lastProjectionMatrix();
            float tanLens = 1.0F / Math.max(lens.m11(), 1.0E-4F);
            float fovComp = Math.max(0.25F, Math.min(6.0F, tanLens / EDITOR_TAN_HALF_FOV));
            float scale = (float) Math.max(
                    0.01, Math.min(8.0, 1.0 * camDistWorld / 104.7 * fovComp * EffectOffsets.scale("odmeteor")));
            lastScale = scale;
            float fpFade = 1.0F - firstPerson;
            float rampUse = ramp * fpFade;
            if (rampUse > 0.002F
                    && !TerrainSight.lineOfSightBlocked(
                            mc,
                            camPos,
                            player.getEyePosition(frame.partialTick().getGameTimeDeltaPartialTick(false)))) {
                float shaderTime = time * 3.0F;
                Vec3 bendLocal = OdMeteorMotion.computeBendAndProbe(
                        mc,
                        player,
                        axis,
                        localRotation,
                        camRight,
                        camUp,
                        camForward,
                        localHead,
                        localCamPos,
                        localAxis,
                        scale,
                        shaderTime,
                        rampUse,
                        camDistWorld);

                float aspect = (float) Math.max(mc.getWindow().getWidth(), 1)
                        / Math.max(mc.getWindow().getHeight(), 1);
                int sceneW = SceneDepth.effectDepthWidth();
                int sceneH = SceneDepth.effectDepthHeight();
                float odElapsed = (BoostTransitions.stage3WindowTicks()
                                        - flight.overdrive().ticksLeft())
                                / 20.0F
                        + frame.partialTick().getGameTimeDeltaPartialTick(false) / 20.0F;
                float warm = clamp01((odElapsed - 12.0F) / 2.0F);
                float flashAge = OdMeteorMotion.updateExitFlashAge(odElapsed);

                float flare = 0.0F;
                float exitFade = 1.0F;
                if (flashAge > 0.0F) {
                    flare = flashAge < 0.03F ? flashAge / 0.03F : Math.max(0.0F, 1.0F - (flashAge - 0.03F) / 0.42F);
                    exitFade = Math.max(0.0F, 1.0F - flashAge / 0.42F);
                }

                float[] u = new float[44];
                u[0] = (float) localCamPos.x;
                u[1] = (float) localCamPos.y;
                u[2] = (float) localCamPos.z;
                u[3] = tanLens;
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
                u[15] = rampUse;
                u[16] = (float) localHead.x;
                u[17] = (float) localHead.y;
                u[18] = (float) localHead.z;
                u[19] = scale;
                u[20] = (float) localAxis.x;
                u[21] = (float) localAxis.y;
                u[22] = (float) localAxis.z;
                u[23] = 1.8F;
                u[24] = (float) bendLocal.x;
                u[25] = (float) bendLocal.y;
                u[26] = (float) bendLocal.z;
                u[28] = exitSec;
                u[29] = exitFade;
                u[30] = warm;
                u[31] = flare;
                u[32] = 126.0F;
                u[33] = 5.2F;
                u[34] = firstPerson;
                u[35] = MeteorShape.holeRadius();
                u[36] = MeteorShape.holeFeather();
                u[37] = MeteorShape.holeMin();
                u[40] = sceneW;
                u[41] = sceneH;
                u[42] = lens.m22();
                u[43] = lens.m32();
                try {
                    MachRender.drawFullscreenDepthOverlay(
                            "Superflight OdMeteor", PIPELINE, UBO_NAME, GpuUploads.packFloats(u), "uDepthTex", null);
                    OdExitRays.setOcclusionDepthView(null);
                    OdExitRays.draw(localHead, localCamPos, camRight, camUp, camForward, flashAge, 1.0F);
                } catch (Throwable error) {
                    // Render failures must not abort frame rendering, and failed skips later passes.
                    failed = true;
                    LOG.error("od meteor pass failed", error);
                }

                OdMeteorMotion.updateExitSound(mc, flashAge);
            }
        }
    }

    /** With the meteor switched off, the pilot stays visible in its place. */
    public static boolean shown() {
        return EffectOffsets.visible(WHEEL_ID);
    }

    public static float currentScale() {
        return lastScale > 1.0E-4F ? lastScale : 0.04775549F;
    }

    public static float currentCamDistance() {
        return lastCamDist > 1.0E-4F ? lastCamDist : 5.0F;
    }

    public static float flashSeconds() {
        return 17.85F;
    }
}
