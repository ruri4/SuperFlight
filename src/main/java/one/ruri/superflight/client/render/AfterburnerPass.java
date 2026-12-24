package one.ruri.superflight.client.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.ui.ControlPanelScreen;
import one.ruri.superflight.fabric.client.FabricClientBridge;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Drives the per-frame local afterburner render passes and circle overlay. */
public final class AfterburnerPass {
    private static final double CIRCLE_RADIUS = 0.14;
    private static final BindGroupLayout CIRCLE_UBO = MachPipelines.uboLayout("AbCircleParams");
    private static final RenderPipeline CIRCLE_PIPELINE = MachPipelines.createFullscreenOverlayPipeline(
            "ab_circle", "core/mach_ab_circle", CIRCLE_UBO, MachPipelines.BLEND_ONE_ONE);
    private static final boolean SHOW_MAGIC_CIRCLE = false;
    private static final float MODEL_ANCHOR_LIMIT = (float) Math.toRadians(25.0);
    private static long lastDrawnFrameStamp = -9223372036854775808L;

    private AfterburnerPass() {}

    public static void onRenderAfterEntities(LevelRenderFrame frame) {
        if (!ControlPanelScreen.isOpen()) {
            if (frame != null) {
                Minecraft entityStage = Minecraft.getInstance();
                if (!PilotDepth.pilotDepthReady && entityStage.player != null && entityStage.level != null) {
                    PilotDepth.capturePilotDepth(
                            entityStage, frame.partialTick().getGameTimeDeltaPartialTick(false));
                }
            }
        }
    }

    public static void onRenderAfterLevel(LevelRenderFrame frame) {
        if (!ControlPanelScreen.isOpen()) {
            if (frame != null) {
                if (!(AfterburnerFx.draw <= 0.01)
                        || !(AfterburnerFx.plume <= 0.01)
                        || !(AfterburnerFx.reveal <= 0.01)) {
                    Minecraft mc = Minecraft.getInstance();
                    LocalPlayer player = mc.player;
                    if (player != null && mc.level != null) {
                        if (mc.options == null || !mc.options.getCameraType().isFirstPerson()) {
                            if (!FxConfig.SPEC.isLoaded() || FxConfig.ENABLE_SHOCKWAVES.get()) {
                                RenderSystem.assertOnRenderThread();
                                if (ThrusterMesh.ensureInitialized()) {
                                    float partial = frame.partialTick().getGameTimeDeltaPartialTick(false);
                                    double time = (float) mc.level.getGameTime() + partial;
                                    Camera camera = mc.gameRenderer.mainCamera();
                                    Vec3 camPos = camera.position();
                                    Vec3 playerPos = player.getPosition(partial);
                                    boolean modelSpace = EffectSpace.active(player);
                                    Quaternionf localRotation = modelSpace ? EffectSpace.rotation() : null;
                                    Vector3f worldForward = RenderHelper.inverseViewRotation()
                                            .transform(new Vector3f(0.0F, 0.0F, -1.0F));
                                    Vector3f worldUp = RenderHelper.inverseViewRotation()
                                            .transform(new Vector3f(0.0F, 1.0F, 0.0F));
                                    Vector3f worldRight = RenderHelper.inverseViewRotation()
                                            .transform(new Vector3f(1.0F, 0.0F, 0.0F));
                                    if (worldForward.lengthSquared() < 0.5F) {
                                        worldForward = new Vector3f(camera.forwardVector());
                                        worldUp = new Vector3f(camera.upVector());
                                        worldRight = new Vector3f(camera.leftVector()).negate();
                                    }

                                    worldForward.normalize();
                                    worldUp.normalize();
                                    worldRight.normalize();
                                    float viewDot = worldForward.dot(camera.forwardVector());
                                    boolean perspectivePass = Math.abs(FabricClientBridge.lastProjectionMatrix()
                                                    .m11())
                                            > 0.3F;
                                    if (viewDot >= 0.9F || perspectivePass) {
                                        float stampPartial = frame.partialTick().getGameTimeDeltaPartialTick(false);
                                        long frameStamp =
                                                mc.level.getGameTime() * 2000L + (long) (stampPartial * 1000.0F);
                                        // Game time stops while paused, so every paused frame has the same stamp.
                                        if (mc.isPaused() || frameStamp != lastDrawnFrameStamp) {
                                            lastDrawnFrameStamp = frameStamp;
                                            Vec3 frameCamPos;
                                            Vec3 frameOrigin;
                                            Vec3 frameNormal;
                                            Vec3 frameRight;
                                            Vec3 frameUp;
                                            Vector3f camForward;
                                            Vector3f camUp;
                                            Vector3f camRight;
                                            if (modelSpace) {
                                                frameCamPos =
                                                        EffectSpace.toLocal(localRotation, camPos.subtract(playerPos));
                                                frameOrigin = Vec3.ZERO;
                                                frameNormal = new Vec3(0.0, 1.0, 0.0);
                                                frameRight = new Vec3(1.0, 0.0, 0.0);
                                                frameUp = new Vec3(0.0, 0.0, 1.0);
                                                camForward = toVector(EffectSpace.toLocal(
                                                        localRotation,
                                                        new Vec3(worldForward.x, worldForward.y, worldForward.z)));
                                                camUp = toVector(EffectSpace.toLocal(
                                                        localRotation, new Vec3(worldUp.x, worldUp.y, worldUp.z)));
                                                camRight = toVector(EffectSpace.toLocal(
                                                        localRotation,
                                                        new Vec3(worldRight.x, worldRight.y, worldRight.z)));
                                            } else {
                                                Vec3 motion = player.getDeltaMovement();
                                                Vec3 head = motion.lengthSqr() > 1.0E-4
                                                        ? motion.normalize()
                                                        : player.getLookAngle().normalize();
                                                Vec3 helper = Math.abs(head.y) > 0.95
                                                        ? new Vec3(1.0, 0.0, 0.0)
                                                        : new Vec3(0.0, 1.0, 0.0);
                                                Vec3 right = head.cross(helper);
                                                if (right.lengthSqr() < 1.0E-6) {
                                                    right = new Vec3(1.0, 0.0, 0.0);
                                                }

                                                right = right.normalize();
                                                Vec3 up = head.cross(right).normalize();
                                                frameCamPos = Vec3.ZERO;
                                                frameOrigin = playerPos.subtract(camPos);
                                                frameNormal = head;
                                                frameRight = right;
                                                frameUp = up;
                                                camForward = worldForward;
                                                camUp = worldUp;
                                                camRight = worldRight;
                                            }

                                            if (modelSpace) {
                                                Quaternionf anchorDelta = modelAnchorDelta(camRight, camUp, camForward);
                                                if (anchorDelta != null) {
                                                    frameRight = rotateVec(frameRight, anchorDelta);
                                                    frameNormal = rotateVec(frameNormal, anchorDelta);
                                                    frameUp = rotateVec(frameUp, anchorDelta);
                                                }
                                            }

                                            Vec3 afterburnerOffset = EffectOffsets.raw("afterburner");
                                            Vec3 plumeOrigin = frameOrigin
                                                    .add(frameRight.scale(afterburnerOffset.x))
                                                    .add(frameNormal.scale(afterburnerOffset.y))
                                                    .add(frameUp.scale(afterburnerOffset.z));
                                            float worldLight =
                                                    ThrusterRenderer.worldLight(Minecraft.getInstance(), player);
                                            float timeOfDay = (float)
                                                    (((mc.level.getDefaultClockTime() + partial) % 24000.0) / 24000.0);
                                            double sunAngle = timeOfDay * 3.141592653589793 * 2.0;
                                            Vec3 sunWorld = new Vec3(
                                                            Math.sin(sunAngle), Math.max(Math.cos(sunAngle), 0.22), 0.0)
                                                    .normalize();
                                            Vec3 skyWorld = new Vec3(0.0, 1.0, 0.0);
                                            if (modelSpace) {
                                                ThrusterRenderer.passLightDir =
                                                        EffectSpace.toLocal(localRotation, sunWorld);
                                                ThrusterRenderer.passSkyDir =
                                                        EffectSpace.toLocal(localRotation, skyWorld);
                                            } else {
                                                ThrusterRenderer.passLightDir = sunWorld;
                                                ThrusterRenderer.passSkyDir = skyWorld;
                                            }

                                            Vec3 packOffset = EffectOffsets.raw("thruster");
                                            Vec3 bodySpine = frameOrigin
                                                    .add(frameRight.scale(packOffset.x))
                                                    .add(frameNormal.scale(packOffset.y))
                                                    .add(frameUp.scale(packOffset.z - 0.16));
                                            Vec3 bodyHip = bodySpine.add(frameNormal.scale(-0.2));
                                            Vec3 bodyChest = bodySpine.add(frameNormal.scale(0.55));
                                            Vec3 legFoot = bodySpine.add(frameNormal.scale(-1.1));
                                            Vec3 legKnee = bodySpine.add(frameNormal.scale(-0.2));
                                            try {
                                                PlumeRenderer.passDepthView = SceneCopies.copyMainDepth();
                                                PilotDepth.bodyDepthScreenW = Math.max(
                                                        1, mc.getWindow().getWidth());
                                                PilotDepth.bodyDepthScreenH = Math.max(
                                                        1, mc.getWindow().getHeight());
                                                boolean terrainBlocked = TerrainSight.lineOfSightBlocked(
                                                        mc, camPos, player.getEyePosition(partial));
                                                if (!terrainBlocked
                                                        && AfterburnerFx.reveal > 0.01
                                                        && ThrusterMesh.thrusterSolidVerts > 0
                                                        && !WornPack.drew(player.getId())) {
                                                    Vec3 thrusterOffset = EffectOffsets.raw("thruster");
                                                    Vec3 thrusterOrigin = frameOrigin
                                                            .add(frameRight.scale(thrusterOffset.x))
                                                            .add(frameNormal.scale(thrusterOffset.y))
                                                            .add(frameUp.scale(thrusterOffset.z));
                                                    ThrusterRenderer.drawThruster(
                                                            frameCamPos,
                                                            thrusterOrigin,
                                                            frameNormal.scale(-1.0),
                                                            frameRight,
                                                            frameUp,
                                                            camForward,
                                                            camUp,
                                                            camRight,
                                                            time,
                                                            worldLight,
                                                            bodyHip,
                                                            bodyChest,
                                                            legFoot,
                                                            legKnee);
                                                }

                                                if (!terrainBlocked && AfterburnerFx.plume > 0.01) {
                                                    double halfSpacing = EffectOffsets.spacing("afterburner") * 0.5;
                                                    Vec3 sideOffset = frameRight.scale(halfSpacing);
                                                    PlumeRenderer.drawPlume(
                                                            frameCamPos,
                                                            plumeOrigin.subtract(sideOffset),
                                                            frameNormal.scale(-1.0),
                                                            frameRight,
                                                            frameUp,
                                                            camForward,
                                                            camUp,
                                                            camRight,
                                                            time,
                                                            bodyHip,
                                                            bodyChest,
                                                            legFoot,
                                                            legKnee,
                                                            AfterburnerFx.plume);
                                                    PlumeRenderer.drawPlume(
                                                            frameCamPos,
                                                            plumeOrigin.add(sideOffset),
                                                            frameNormal.scale(-1.0),
                                                            frameRight,
                                                            frameUp,
                                                            camForward,
                                                            camUp,
                                                            camRight,
                                                            time,
                                                            bodyHip,
                                                            bodyChest,
                                                            legFoot,
                                                            legKnee,
                                                            AfterburnerFx.plume);
                                                }

                                                if (!terrainBlocked && AfterburnerFx.draw > 0.01) {
                                                    drawCircle(
                                                            frameCamPos,
                                                            plumeOrigin,
                                                            frameNormal,
                                                            frameRight,
                                                            frameUp,
                                                            camForward,
                                                            camUp,
                                                            camRight,
                                                            time);
                                                }
                                            } finally {
                                                PlumeRenderer.passDepthView = null;
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static void drawCircle(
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

    static Vector3f toVector(Vec3 vector) {
        return new Vector3f((float) vector.x, (float) vector.y, (float) vector.z);
    }

    private static Quaternionf modelAnchorDelta(Vector3f camRight, Vector3f camUp, Vector3f camForward) {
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

    static Vec3 rotateVec(Vec3 vector, Quaternionf rotation) {
        Vector3f v = new Vector3f((float) vector.x, (float) vector.y, (float) vector.z);
        v.rotate(rotation);
        return new Vec3(v.x, v.y, v.z);
    }
}
