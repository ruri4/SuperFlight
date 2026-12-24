package one.ruri.superflight.client.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.ModSounds;
import one.ruri.superflight.client.flight.DabrBoost;
import one.ruri.superflight.client.flight.FlightState;
import one.ruri.superflight.fabric.client.FabricClientBridge;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

public final class OdMeteorFx {
    private static final Logger LOG = ModLog.forClass(OdMeteorFx.class);
    private static Vec3 prevAxis;
    private static long prevAxisNanos;
    private static double heldYawRate;
    private static double heldPitchRate;
    private static final double EDITOR_CAMERA_DISTANCE = 104.7;
    private static final double GAME_FRAMING = 1.0;
    private static final double INNER_CAMERA_DISTANCE = 0.75;
    private static final float INNER_CAMERA_FADE = 0.5F;
    private static final float EDITOR_TAN_HALF_FOV = (float) Math.tan(Math.toRadians(35.0));
    private static final double SCALE_MIN = 0.01;
    private static final double SCALE_MAX = 8.0;
    private static final String WHEEL_ID = "odmeteor";
    private static final double EDITOR_LEN = 90.0;
    private static final double BEND_MAX_SLIP_DEG = 40.0;
    private static final double BEND_GAIN = 1.0;
    private static final float BEND_POW = 1.8F;
    private static final float BEND_TAIL = 0.0F;
    private static final double TURN_LAG_SECONDS = 0.25;
    private static final double SLIP_WEIGHT = 0.5;
    private static final String UBO_NAME = "OdMeteorParams";
    private static final BindGroupLayout UBO_LAYOUT = MachRender.uboLayout(UBO_NAME);
    private static final BindGroupLayout DEPTH_LAYOUT = MachRender.samplerLayout("uDepthTex");
    private static final RenderPipeline PIPELINE = MachRender.createFullscreenDepthOverlayPipeline(
            "od_meteor", "core/mach_od_meteor", UBO_LAYOUT, DEPTH_LAYOUT, MachRender.BLEND_ONE_ONE);
    private static long lastProbeNanos = 0L;
    private static boolean failed;
    private static @Nullable GpuTextureView remoteSceneDepthView;
    private static boolean exitStarted;
    private static long exitStartMillis;
    private static float lastScale = 0.04775549F;
    private static float lastCamDist = 5.0F;
    private static boolean localExitSoundPlayed;

    private OdMeteorFx() {}

    /**
     * Remote depth is consumed as a texture view; this entry point only keeps older callers with a
     * raw texture id compiling. {@link #setRemoteSceneDepthView} is the state that is used.
     */
    public static void setRemoteSceneDepth(int texture, int width, int height) {}

    public static void setRemoteSceneDepthView(@Nullable GpuTextureView view) {
        remoteSceneDepthView = view;
    }

    private static float clamp01(float value) {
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
            float shakeAmp = (float)
                    (FxConfig.SPEC.isLoaded() && ClientFxHandler.odShakeEnabled()
                            ? FxConfig.OD_METEOR_SHAKE.get()
                            : 0.0);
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
                    && !ContrailRenderer.lineOfSightBlocked(
                            mc,
                            camPos,
                            player.getEyePosition(frame.partialTick().getGameTimeDeltaPartialTick(false)))) {
                Vec3 bendLocal = Vec3.ZERO;
                double slipRight = 0.0;
                double slipUp = 0.0;
                double yawRate = 0.0;
                double pitchRate = 0.0;
                if (player != null) {
                    Vec3 look = player.getLookAngle();
                    Vec3 bodyRight = EffectAnchor.right(player);
                    Vec3 bodyUp = EffectAnchor.up(player);
                    long now = System.nanoTime();
                    if (mc.isPaused()) {
                        yawRate = heldYawRate;
                        pitchRate = heldPitchRate;
                    } else if (prevAxis != null && now - prevAxisNanos > 1000000L && now - prevAxisNanos < 200000000L) {
                        double dt = (now - prevAxisNanos) / 1.0E9;
                        Vec3 omega = prevAxis.cross(axis).scale(1.0 / dt);
                        yawRate = omega.dot(bodyUp);
                        pitchRate = omega.dot(bodyRight);
                        if (!Double.isFinite(yawRate)) {
                            yawRate = 0.0;
                        }

                        if (!Double.isFinite(pitchRate)) {
                            pitchRate = 0.0;
                        }
                    }

                    heldYawRate = yawRate;
                    heldPitchRate = pitchRate;
                    prevAxis = axis;
                    prevAxisNanos = now;
                    double maxSlant = Math.sin(Math.toRadians(40.0));
                    slipRight = Math.max(-maxSlant, Math.min(maxSlant, look.dot(bodyRight)));
                    slipUp = Math.max(-maxSlant, Math.min(maxSlant, look.dot(bodyUp)));
                    double yawLag = Math.max(-maxSlant, Math.min(maxSlant, yawRate * 0.25));
                    double pitchLag = Math.max(-maxSlant, Math.min(maxSlant, pitchRate * 0.25));
                    Vec3 bendWorld = bodyRight
                            .scale(-(slipRight * 0.5 + yawLag) * 1.0)
                            .add(bodyUp.scale(-(slipUp * 0.5 + pitchLag) * 1.0));
                    if (bendWorld.length() > maxSlant) {
                        bendWorld = bendWorld.normalize().scale(maxSlant);
                    }

                    bendLocal = localRotation != null ? EffectSpace.toLocal(localRotation, bendWorld) : bendWorld;
                } else {
                    prevAxis = null;
                }

                float shaderTime = time * 3.0F;
                if (System.nanoTime() - lastProbeNanos > 1000000000L) {
                    lastProbeNanos = System.nanoTime();
                    Matrix4f probeProjection = FabricClientBridge.lastProjectionMatrix();
                    float tanHalfProbe = 1.0F / Math.max(probeProjection.m11(), 1.0E-4F);
                    float aspectNow = (float) Math.max(mc.getWindow().getWidth(), 1)
                            / Math.max(mc.getWindow().getHeight(), 1);
                    Vec3 right3 = new Vec3(camRight.x, camRight.y, camRight.z);
                    Vec3 up3 = new Vec3(camUp.x, camUp.y, camUp.z);
                    Vec3 fwd3 = new Vec3(camForward.x, camForward.y, camForward.z);
                    Vec3 rel = localHead.subtract(localCamPos);
                    float zc = (float) rel.dot(fwd3);
                    float nx = zc > 0.05F ? (float) rel.dot(right3) / (zc * tanHalfProbe * aspectNow) : 0.0F / 0.0F;
                    float ny = zc > 0.05F ? (float) rel.dot(up3) / (zc * tanHalfProbe) : 0.0F / 0.0F;
                    Vec3 tail = localHead.subtract(localAxis.scale(90.0 * scale));
                    Vec3 relT = tail.subtract(localCamPos);
                    float zt = (float) relT.dot(fwd3);
                    float nxT = zt > 0.05F ? (float) relT.dot(right3) / (zt * tanHalfProbe * aspectNow) : 0.0F / 0.0F;
                    float nyT = zt > 0.05F ? (float) relT.dot(up3) / (zt * tanHalfProbe) : 0.0F / 0.0F;
                    LOG.debug(
                            "od_meteor probe t={} ramp={} space={} dist={} scale={} fov={} headZ={} headNdc=({},{}) tailZ={} "
                                    + "tailNdc=({},{}) bend=({},{})",
                            new Object[] {
                                String.format("%.2f", shaderTime),
                                String.format("%.2f", rampUse),
                                EffectSpace.active(player) ? "model" : "world",
                                String.format("%.1f", camDistWorld),
                                String.format("%.3f", scale),
                                String.format("%.1f", 2.0 * Math.toDegrees(Math.atan(tanHalfProbe))),
                                String.format("%.2f", zc),
                                String.format("%.2f", nx),
                                String.format("%.2f", ny),
                                String.format("%.2f", zt),
                                String.format("%.2f", nxT),
                                String.format("%.2f", nyT),
                                String.format("%.2f", slipRight),
                                String.format("%.2f", slipUp)
                            });
                }

                float aspect = (float) Math.max(mc.getWindow().getWidth(), 1)
                        / Math.max(mc.getWindow().getHeight(), 1);
                int sceneW = ContrailRenderer.effectDepthWidth();
                int sceneH = ContrailRenderer.effectDepthHeight();
                float odElapsed =
                        (DabrBoost.stage3WindowTicks() - flight.overdrive().ticksLeft()) / 20.0F
                                + frame.partialTick().getGameTimeDeltaPartialTick(false) / 20.0F;
                float warm = clamp01((odElapsed - 12.0F) / 2.0F);
                float flashAge;
                if (odElapsed >= 17.85F) {
                    long nowMillis = EffectClock.nanos() / 1000000L;
                    if (!exitStarted) {
                        exitStarted = true;
                        exitStartMillis = nowMillis;
                    }

                    flashAge = (float) (nowMillis - exitStartMillis) / 1000.0F;
                } else {
                    exitStarted = false;
                    flashAge = -1.0F;
                }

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
                u[35] = RawMeteorRenderer.holeRadius();
                u[36] = RawMeteorRenderer.holeFeather();
                u[37] = RawMeteorRenderer.holeMin();
                u[40] = sceneW;
                u[41] = sceneH;
                u[42] = lens.m22();
                u[43] = lens.m32();
                try {
                    MachRender.drawFullscreenDepthOverlay(
                            "Superflight OdMeteor", PIPELINE, UBO_NAME, MachRender.packFloats(u), "uDepthTex", null);
                    OdExitRays.setOcclusionDepthView(null);
                    OdExitRays.draw(localHead, localCamPos, camRight, camUp, camForward, flashAge, 1.0F);
                } catch (Throwable error) {
                    // Render failures must not abort frame rendering, and failed skips later passes.
                    failed = true;
                    LOG.error("od meteor pass failed", error);
                }

                if (flashAge > 0.0F && !localExitSoundPlayed) {
                    localExitSoundPlayed = true;
                    playLocalExitBoom(mc);
                } else if (flashAge < 0.0F) {
                    localExitSoundPlayed = false;
                }
            }
        }
    }

    private static void playLocalExitBoom(Minecraft mc) {
        if (FxConfig.SPEC.isLoaded() && FxConfig.ENABLE_SOUND.get() && mc.getSoundManager() != null) {
            double master = Math.max(0.0, Math.min(4.0, FxConfig.MASTER_VOLUME.get()));
            double gain = Math.max(0.0, Math.min(4.0, FxConfig.OD_EXIT_VOLUME.get()));
            EffectEditMode.playSound(
                    mc.getSoundManager(),
                    new SimpleSoundInstance(
                            ModSounds.CUE_OD_EXIT_NEAR.location(),
                            SoundSource.PLAYERS,
                            (float) (1.5 * master * gain),
                            1.0F,
                            RandomSource.create(),
                            false,
                            0,
                            Attenuation.NONE,
                            0.0,
                            0.0,
                            0.0,
                            true));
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
        if (ensureInitialized() && mc != null && mc.level != null) {
            float shakeAmp = (float)
                    (FxConfig.SPEC.isLoaded() && ClientFxHandler.odShakeEnabled()
                            ? FxConfig.OD_METEOR_SHAKE.get()
                            : 0.0);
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
            float warm = clamp01((odElapsed - 12.0F) / 2.0F);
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
                        "Superflight OdMeteor", PIPELINE, UBO_NAME, MachRender.packFloats(u), "uDepthTex", depthCopy);
                OdExitRays.setOcclusionDepthView(depthCopy);
                OdExitRays.draw(localHead, localCamPos, camRight, camUp, camForward, flashAge, rayScale);
            } catch (Throwable error) {
                // Render failures must not abort frame rendering, and failed skips later passes.
                failed = true;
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
