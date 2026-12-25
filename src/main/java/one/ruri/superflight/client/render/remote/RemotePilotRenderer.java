package one.ruri.superflight.client.render.remote;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.flight.elytra.EntitySharedFlags;
import one.ruri.superflight.client.render.gpu.LevelRenderFrame;
import one.ruri.superflight.client.render.meteor.OdMeteorFx;
import one.ruri.superflight.client.render.model.HoverPose;
import one.ruri.superflight.config.client.ManeuverSettings;
import org.joml.Quaternionf;

/** Renders synced remote pilot models with interpolated attitudes and pose state. */
public final class RemotePilotRenderer {

    private static long lastDrivenFrameNanos;
    private static boolean renderingDrivenInternally;
    private static RemotePilot poseProbeDriven;
    private static boolean poseProbeHooked;
    private static long lastRemotePoseLogMs;

    private RemotePilotRenderer() {}

    public static void tickRemotePoseStates() {
        long now = System.currentTimeMillis();

        for (RemotePilot driven : RemotePilots.DRIVEN.values()) {
            if (RemoteHeadSync.isFresh(driven.id) && now - driven.lastMs <= 500L && !driven.entity.isRemoved()) {
                applyRemotePoseState(driven);
            }
        }
    }

    private static void applyRemotePoseState(RemotePilot driven) {
        boolean fallFlying = (driven.flags & 2) != 0;
        boolean hovering = !fallFlying && (driven.flags & 4) != 0;
        driven.entity.setOnGround(!fallFlying && !hovering);
        EntitySharedFlags.setFallFlying(driven.entity, fallFlying);
    }

    public static boolean suppressVanillaRender(Entity entity) {
        if (!renderingDrivenInternally && entity != null) {
            for (RemotePilot driven : RemotePilots.DRIVEN.values()) {
                if (driven.entity == entity && RemoteHeadSync.isFresh(driven.id)) {
                    return true;
                }
            }

            return false;
        } else {
            return false;
        }
    }

    public static boolean shouldReplaceRemotePose(Entity entity) {
        if (renderingDrivenInternally && entity != null && !RemotePilots.DRIVEN.isEmpty()) {
            RemotePilot driven = RemotePilots.DRIVEN.get(entity.getId());
            return driven != null && driven.entity == entity && driven.poseRamp > 0.002F;
        } else {
            return false;
        }
    }

    public static boolean noteRemotePoseHook(Entity entity) {
        if (poseProbeDriven != null && entity != null && entity == poseProbeDriven.entity) {
            poseProbeHooked = true;
            return true;
        } else {
            return false;
        }
    }

    public static void renderDrivenModelsInline(LevelRenderFrame frame) {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.level != null && frame != null) {
            renderDrivenModels(mc, frame);
        }
    }

    public static void renderDrivenModels(Minecraft mc, LevelRenderFrame frame) {
        if (!RemotePilots.DRIVEN.isEmpty() && mc.level != null) {
            Vec3 camera = frame.camera().position();
            float partialTicks = frame.partialTick().getGameTimeDeltaPartialTick(false);
            SubmitNodeCollector submitCollector = frame.submitNodeCollector();
            if (submitCollector == null) {
                return;
            }
            EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
            CameraRenderState cameraState = frame.cameraRenderState() != null
                    ? frame.cameraRenderState()
                    : mc.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
            renderingDrivenInternally = true;

            try {
                long nowMs = System.currentTimeMillis();
                long frameNanos = System.nanoTime();
                float frameDt = lastDrivenFrameNanos == 0L
                        ? 0.016F
                        : Math.min(0.12F, Math.max(0.001F, (float) (frameNanos - lastDrivenFrameNanos) / 1.0E9F));
                lastDrivenFrameNanos = frameNanos;

                for (RemotePilot driven : RemotePilots.DRIVEN.values()) {
                    if (RemoteHeadSync.isFresh(driven.id) && !driven.entity.isRemoved()) {
                        boolean hostModelHidden =
                                OdMeteorFx.shown() && ((driven.fxFlags & 4) != 0 || driven.fxCountdownProgress >= 1.0F);
                        if (!hostModelHidden) {
                            double smoothX = driven.entity.getX();
                            double smoothY = driven.entity.getY();
                            double smoothZ = driven.entity.getZ();
                            float smoothYaw = driven.entity.getViewYRot(partialTicks);
                            if (driven.hasMotion) {
                                double t;
                                if (driven.curMs <= driven.prevMs) {
                                    t = 1.0;
                                } else {
                                    t = (double) (nowMs - driven.curMs) / (driven.curMs - driven.prevMs);
                                }

                                if (t < 0.0) {
                                    t = 0.0;
                                } else if (t > 1.0) {
                                    t = 1.0;
                                }

                                smoothX = driven.prevX + (driven.curX - driven.prevX) * t;
                                smoothY = driven.prevY + (driven.curY - driven.prevY) * t;
                                smoothZ = driven.prevZ + (driven.curZ - driven.prevZ) * t;
                                float deltaYaw = (driven.curYaw - driven.prevYaw + 540.0F) % 360.0F - 180.0F;
                                smoothYaw = driven.prevYaw + deltaYaw * (float) t;
                            }

                            double dx = smoothX - camera.x;
                            double dy = smoothY - camera.y;
                            double dz = smoothZ - camera.z;
                            Quaternionf poseQuat = driven.sampleAttitude(smoothYaw, frameDt);
                            boolean replacePose = poseQuat != null;
                            Entity entity = driven.entity;
                            float savedYBodyRot = 0.0F;
                            float savedYBodyRotO = 0.0F;
                            float savedYHeadRot = 0.0F;
                            float savedYHeadRotO = 0.0F;
                            float savedXRot = 0.0F;
                            float savedXRotO = 0.0F;
                            if (replacePose) {
                                EntityRenderer<?, ?> renderer = dispatcher.getRenderer(entity);
                                if (!(renderer instanceof AvatarRenderer<?>)) {
                                    poseQuat = null;
                                    replacePose = false;
                                }
                            }

                            float bodyYaw = driven.updateBodyYaw(smoothYaw, frameDt);
                            if (replacePose) {
                                bodyYaw = smoothYaw;
                            }

                            frame.poseStack().pushPose();
                            LivingEntity livingModel = null;

                            try {
                                if (entity instanceof LivingEntity living) {
                                    livingModel = living;
                                    savedYBodyRot = living.yBodyRot;
                                    savedYBodyRotO = living.yBodyRotO;
                                    savedYHeadRot = living.yHeadRot;
                                    savedYHeadRotO = living.yHeadRotO;
                                    savedXRot = living.getXRot();
                                    savedXRotO = living.xRotO;
                                    living.yBodyRot = bodyYaw;
                                    living.yBodyRotO = bodyYaw;
                                    living.yHeadRot = smoothYaw;
                                    living.yHeadRotO = smoothYaw;
                                }

                                if (replacePose) {
                                    frame.poseStack().translate(dx, dy, dz);
                                    float pivot = driven.customPosePath
                                            ? 0.0F
                                            : HoverPose.pivotHeight(entity) * (1.0F - driven.poseRamp);
                                    frame.poseStack().rotateAround(poseQuat, 0.0F, pivot, 0.0F);
                                    frame.poseStack().translate(-dx, -dy, -dz);
                                    if (livingModel != null) {
                                        float headLimit = ManeuverSettings.MANEUVER_HEAD_PITCH_LIMIT
                                                .get()
                                                .floatValue();
                                        if (headLimit < 89.0F) {
                                            livingModel.setXRot(
                                                    Math.clamp(livingModel.getXRot(), -headLimit, headLimit));
                                            livingModel.xRotO = Math.clamp(livingModel.xRotO, -headLimit, headLimit);
                                        }
                                    }
                                }

                                applyRemotePoseState(driven);
                                poseProbeDriven = driven;
                                poseProbeHooked = false;
                                EntityRenderState renderState = dispatcher.extractEntity(entity, partialTicks);
                                dispatcher.submit(
                                        renderState, cameraState, dx, dy, dz, frame.poseStack(), submitCollector);
                            } finally {
                                if (livingModel != null) {
                                    livingModel.yBodyRot = savedYBodyRot;
                                    livingModel.yBodyRotO = savedYBodyRotO;
                                    livingModel.yHeadRot = savedYHeadRot;
                                    livingModel.yHeadRotO = savedYHeadRotO;
                                    livingModel.setXRot(savedXRot);
                                    livingModel.xRotO = savedXRotO;
                                }

                                frame.poseStack().popPose();
                                driven.customPosePath = !poseProbeHooked;
                                poseProbeDriven = null;
                            }

                            posePerFrameProbe(driven, smoothYaw, bodyYaw, poseQuat, replacePose);
                        }
                    }
                }

            } catch (RuntimeException error) {
                RemoteSyncLog.syncLog(
                        "render driven ERROR " + error.getClass().getSimpleName() + ": " + error.getMessage());
            } finally {
                renderingDrivenInternally = false;
            }
        }
    }

    private static void posePerFrameProbe(
            RemotePilot driven, float smoothYaw, float bodyYaw, Quaternionf poseQuat, boolean replacePose) {
        long now = System.currentTimeMillis();
        if (now - lastRemotePoseLogMs >= 1000L) {
            lastRemotePoseLogMs = now;
            String quat = poseQuat == null
                    ? "none"
                    : String.format(Locale.ROOT, "%.2f,%.2f,%.2f,%.2f", poseQuat.x, poseQuat.y, poseQuat.z, poseQuat.w);
            String text = "remote_pose sender=" + driven.id + " src=" + (driven.isGhost ? "GHOST" : "REAL") + " path="
                    + (driven.customPosePath ? "CUSTOM" : "VANILLA") + " ramp="
                    + String.format(Locale.ROOT, "%.2f", driven.poseRamp)
                    + " replace=" + replacePose + " att=" + driven.hasAttitude + " flag=" + driven.attitudeFlag
                    + " fly=" + ((driven.flags & 2) != 0) + " hover=" + ((driven.flags & 4) != 0) + " ground="
                    + driven.entity.onGround()
                    + " yaw=" + String.format(Locale.ROOT, "%.1f", smoothYaw) + " body="
                    + String.format(Locale.ROOT, "%.1f", bodyYaw)
                    + " lead=" + String.format(Locale.ROOT, "%.1f", Mth.wrapDegrees(smoothYaw - bodyYaw)) + " hspeed="
                    + String.format(
                            Locale.ROOT,
                            "%.2f",
                            Math.sqrt((double) driven.fxVelX * driven.fxVelX + (double) driven.fxVelZ * driven.fxVelZ))
                    + " quat=" + quat;
            RemoteSyncLog.syncLog(text);
        }
    }
}
