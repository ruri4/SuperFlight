package one.ruri.superflight.client.render.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.camera.CameraController;
import one.ruri.superflight.client.flight.attitude.*;
import one.ruri.superflight.client.flight.elytra.ElytraPhysics;
import one.ruri.superflight.client.flight.state.FlightState;
import one.ruri.superflight.client.render.gpu.*;
import one.ruri.superflight.client.world.skip.ChunkSkip;
import one.ruri.superflight.client.world.skip.MovementHold;
import one.ruri.superflight.config.client.ManeuverSettings;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.slf4j.Logger;

public class SelfModelFallback {
    private static final Logger LOG = ModLog.forClass(SelfModelFallback.class);
    private static boolean renderingInternally;
    private static boolean takeoverLatched;
    private static boolean logged;

    public static boolean isRenderingLocalModel() {
        return renderingInternally;
    }

    public static boolean suppressVanillaRender(Entity entity) {
        FlightState flight = FlightState.current();
        if (renderingInternally) {
            return false;
        } else {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || entity != mc.player) {
                return false;
            } else if (mc.options.getCameraType().isFirstPerson()) {
                return false;
            } else if (flight.overdrive().burning()) {
                return true;
            } else {
                return flight.overdrive().charging() ? true : shouldTakeOver(mc);
            }
        }
    }

    private static boolean shouldTakeOver(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player != null && mc.level != null) {
            boolean chunkMissing = !clientChunkUsable(
                    mc,
                    player.blockPosition().getX() >> 4,
                    player.blockPosition().getZ() >> 4);
            Vec3 cameraPos = mc.gameRenderer.mainCamera().position();
            boolean culled = !player.shouldRender(cameraPos.x, cameraPos.y, cameraPos.z);
            boolean unitFlight = ElytraPhysics.wearingUnit(player)
                    && (player.isFallFlying() || FlightState.current().hovering());
            boolean flightish = unitFlight || ChunkSkip.isSkipping() || MovementHold.suppressed();
            boolean farCamera = CameraController.farCameraActive();
            if (flightish || chunkMissing || culled || farCamera) {
                takeoverLatched = true;
            } else if (player.onGround() && !player.isFallFlying()) {
                takeoverLatched = false;
                SelfModelPoseBlend.reset();
            }

            return takeoverLatched || chunkMissing || culled || farCamera;
        } else {
            return false;
        }
    }

    public static void onRenderAfterLevel(LevelRenderFrame frame) {
        if (SelfModelWire.hasGeometry()) {
            Minecraft mc = Minecraft.getInstance();
            float partialTick = frame.partialTick().getGameTimeDeltaPartialTick(false);
            SelfModelWire.draw(partialTick, mc.level == null ? 0.0 : mc.level.getGameTime());
        }
    }

    public static void onRenderAfterEntities(LevelRenderFrame frame) {
        if (!frame.drivenModelsInline()) {
            renderSelfModel(frame, false);
        }
    }

    public static void renderSelfModelInline(LevelRenderFrame frame) {
        renderSelfModel(frame, true);
    }

    private static void renderSelfModel(LevelRenderFrame frame, boolean inlinePass) {
        {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (player != null && mc.level != null && mc.options != null) {
                if (!mc.options.getCameraType().isFirstPerson()) {
                    float wire = ModelDissolve.progress(frame.partialTick().getGameTimeDeltaPartialTick(false));
                    boolean disintegrating = wire >= 0.0F;
                    if (disintegrating
                            || !ModelDissolve.hidden(frame.partialTick().getGameTimeDeltaPartialTick(false))) {
                        if (suppressVanillaRender(player)) {
                            Vec3 camera = frame.camera().position();
                            Vec3 position =
                                    player.getPosition(frame.partialTick().getGameTimeDeltaPartialTick(false));
                            PoseStack poseStack = frame.poseStack();
                            EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
                            float partialTick = frame.partialTick().getGameTimeDeltaPartialTick(false);
                            double dx = position.x - camera.x;
                            double dy = position.y - camera.y;
                            double dz = position.z - camera.z;
                            Quaternionf appliedQuat = null;
                            float bodyYawSmooth = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
                            boolean realisticNow = RealisticFlight.isRealisticFlying(player);
                            if (realisticNow) {
                                if (YsmModelPose.isYsmModelHandled()) {
                                    appliedQuat = YsmModelPose.getYsmModelRotation(bodyYawSmooth);
                                } else {
                                    appliedQuat = FlightAxes.getRenderModelRotation();
                                }

                                if (appliedQuat != null) {
                                    SelfModelPoseBlend.lastFlightQuat.set(appliedQuat);
                                    SelfModelPoseBlend.hasLastFlightQuat = true;
                                    SelfModelPoseBlend.flightPoseHoldUntil =
                                            (mc.level == null ? 0L : mc.level.getGameTime()) + 4L;
                                }
                            } else if (SelfModelPoseBlend.hasLastFlightQuat
                                    && SelfModelPoseBlend.flightPoseRamp > 0.002F
                                    && ElytraPhysics.ownsLimbAnimation(player)
                                    && (mc.level == null ? 0L : mc.level.getGameTime())
                                            < SelfModelPoseBlend.flightPoseHoldUntil) {
                                appliedQuat = new Quaternionf(SelfModelPoseBlend.lastFlightQuat);
                            }

                            if (disintegrating) {
                                Matrix3f viewToWorld = RenderHelper.inverseViewRotation();
                                Quaternionf worldToModel =
                                        appliedQuat == null ? null : new Quaternionf(appliedQuat).conjugate();
                                Vector3f modelUp = new Vector3f(0.0F, 1.0F, 0.0F);
                                if (appliedQuat != null) {
                                    modelUp.rotate(appliedQuat);
                                }

                                SelfModelWire.begin(wire, viewToWorld, worldToModel, modelUp, dx, dy, dz);
                            }

                            SubmitNodeCollector submitCollector = frame.submitNodeCollector();
                            if (submitCollector == null) {
                                SelfModelWire.endCapture();
                                return;
                            }
                            CameraRenderState cameraState = frame.cameraRenderState() != null
                                    ? frame.cameraRenderState()
                                    : mc.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
                            renderingInternally = true;

                            try {
                                Quaternionf flightQuat = appliedQuat;
                                if (flightQuat == null
                                        && SelfModelPoseBlend.hasLastFlightQuat
                                        && SelfModelPoseBlend.flightPoseRamp > 0.002F) {
                                    flightQuat = SelfModelPoseBlend.lastFlightQuat;
                                }

                                Quaternionf hoverQuat = YsmModelPose.isYsmModelHandled()
                                        ? new Quaternionf()
                                        : new Quaternionf().rotationY((float) Math.toRadians(180.0F - bodyYawSmooth));
                                hoverQuat.mul(HoverPose.lean(player, bodyYawSmooth));
                                boolean proneTip = !YsmModelPose.isYsmModelHandled() || YsmModelPose.isYsmPronePose();
                                Quaternionf endQuat = flightQuat;
                                if (flightQuat != null && proneTip) {
                                    endQuat = new Quaternionf(flightQuat).mul(Axis.XP.rotationDegrees(-90.0F));
                                }

                                boolean poseVisible = flightQuat != null && SelfModelPoseBlend.flightPoseRamp > 0.002F;
                                Quaternionf poseQuat = poseVisible
                                        ? new Quaternionf(hoverQuat).slerp(endQuat, SelfModelPoseBlend.flightPoseRamp)
                                        : null;
                                poseStack.pushPose();
                                if (poseQuat != null) {
                                    poseStack.translate(dx, dy, dz);
                                    poseStack.rotateAround(
                                            poseQuat,
                                            0.0F,
                                            HoverPose.pivotHeight(player) * (1.0F - SelfModelPoseBlend.flightPoseRamp),
                                            0.0F);
                                    poseStack.translate(-dx, -dy, -dz);
                                }

                                float savedXRot = player.getXRot();
                                float savedXRotOld = player.xRotO;
                                float savedHeadYaw = player.yHeadRot;
                                float savedHeadYawOld = player.yHeadRotO;
                                float savedBodyYaw = player.yBodyRot;
                                float savedBodyYawOld = player.yBodyRotO;
                                boolean fieldsPatched = false;
                                if (RealisticFlight.isRealisticFlying(player)) {
                                    float bodyYawNow = Float.isNaN(bodyYawSmooth)
                                            ? Mth.rotLerp(
                                                    frame.partialTick().getGameTimeDeltaPartialTick(false),
                                                    player.yBodyRotO,
                                                    player.yBodyRot)
                                            : bodyYawSmooth;
                                    player.yBodyRot = bodyYawNow;
                                    player.yBodyRotO = bodyYawNow;
                                    if (ManeuverSettings.MANEUVER_HEAD_FREEZE_YAW.get()) {
                                        player.yHeadRot = bodyYawNow;
                                        player.yHeadRotO = bodyYawNow;
                                    }

                                    double headLimit = ManeuverSettings.MANEUVER_HEAD_PITCH_LIMIT.get();
                                    if (headLimit < 89.0) {
                                        float lim = (float) headLimit;
                                        player.setXRot(Math.clamp(player.getXRot(), -lim, lim));
                                        player.xRotO = Math.clamp(player.xRotO, -lim, lim);
                                    }

                                    fieldsPatched = true;
                                }

                                try {
                                    EntityRenderState renderState = dispatcher.extractEntity(player, partialTick);
                                    dispatcher.submit(renderState, cameraState, dx, dy, dz, poseStack, submitCollector);
                                } finally {
                                    if (fieldsPatched) {
                                        player.setXRot(savedXRot);
                                        player.xRotO = savedXRotOld;
                                        player.yHeadRot = savedHeadYaw;
                                        player.yHeadRotO = savedHeadYawOld;
                                        player.yBodyRot = savedBodyYaw;
                                        player.yBodyRotO = savedBodyYawOld;
                                    }
                                }

                                poseStack.popPose();
                            } finally {
                                renderingInternally = false;
                                SelfModelWire.endCapture();
                            }

                            if (!inlinePass) {
                                PilotDepth.capturePilotDepth(mc, partialTick);
                            }

                            if (!logged) {
                                logged = true;
                                LOG.debug("model takeover engaged");
                            }
                        }
                    }
                }
            }
        }
    }

    private static boolean clientChunkUsable(Minecraft mc, int chunkX, int chunkZ) {
        LevelChunk chunk = mc.level.getChunkSource().getChunk(chunkX, chunkZ, ChunkStatus.FULL, false);
        return chunk != null && chunk.getHighestFilledSectionIndex() >= 0;
    }
}
