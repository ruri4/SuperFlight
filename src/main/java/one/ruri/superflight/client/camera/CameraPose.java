package one.ruri.superflight.client.camera;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.flight.attitude.*;
import one.ruri.superflight.config.client.CameraSettings;

/** Computes raw camera poses, line-of-sight clipping, and view basis helpers. */
final class CameraPose {
    static Vec3 chaseSmoothPos;
    static Vec3 chaseSmoothLook;
    private static long lastFrameNanos;

    private CameraPose() {}

    static void clipToLineOfSight(double[] pose, Vec3 eye) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null) {
            Vec3 target = new Vec3(pose[0], pose[1], pose[2]);
            Vec3 delta = target.subtract(eye);
            double length = delta.length();
            if (!(length < 1.0)) {
                BlockHitResult hit = mc.level.clip(new ClipContext(eye, target, Block.COLLIDER, Fluid.NONE, mc.player));
                if (hit.getType() != Type.MISS) {
                    Vec3 safe = hit.getLocation().subtract(delta.scale(0.15 / length));
                    if (!(safe.subtract(eye).length() < 0.4)) {
                        pose[0] = safe.x;
                        pose[1] = safe.y;
                        pose[2] = safe.z;
                    }
                }
            }
        }
    }

    static double[] computeRawCamera(Entity entity, float partialTicks) {
        if (entity instanceof LocalPlayer player && player == Minecraft.getInstance().player) {
            boolean realistic = RealisticFlight.isRealisticFlying(player);
            if (CameraController.mode == 0 && !realistic) {
                return null;
            }

            if (realistic) {
                RenderAttitude.ensureRenderAttitude();
            }

            if (!CameraController.wearingUnit()) {
                return null;
            }

            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) {
                return null;
            }

            if (mc.options.getCameraType().isFirstPerson()) {
                return null;
            }

            Vec3 eye = player.getEyePosition(partialTicks);
            float frameYaw = player.getViewYRot(partialTicks);
            float framePitch = player.getViewXRot(partialTicks);
            Vec3 forward = new Vec3(-Math.sin(Math.toRadians(frameYaw)), 0.0, Math.cos(Math.toRadians(frameYaw)));
            Vec3 right = new Vec3(Math.cos(Math.toRadians(frameYaw)), 0.0, Math.sin(Math.toRadians(frameYaw)));
            Vec3 up = new Vec3(0.0, 1.0, 0.0);
            Vec3 viewBasis = realistic ? FlightAxes.getAircraftForward() : viewDirection(player, framePitch);
            Vec3 rightBasis = realistic ? FlightAxes.getAircraftRight() : right;
            double zoomScale = CameraController.mode != 1 && CameraController.mode != 2 ? 1.0 : CameraZoom.distanceZoom;
            switch (CameraController.mode) {
                case 0:
                    if (!realistic) {
                        return null;
                    }

                    boolean frontView = mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT;
                    Vec3 offsetPos = frontView
                            ? eye.add(FlightAxes.getAircraftForward().scale(4.0))
                            : eye.subtract(FlightAxes.getAircraftForward().scale(4.0));
                    return CameraShake.lookAngles(offsetPos, eye);
                case 1:
                    double distance = CameraSettings.CAMERA_SHOULDER_DISTANCE.get() * CameraZoom.distanceZoom;
                    double side = CameraSettings.CAMERA_SHOULDER_SIDE.get() * CameraZoom.distanceZoom;
                    double height = CameraSettings.CAMERA_SHOULDER_HEIGHT.get() * CameraZoom.distanceZoom;
                    if (FreeLook.isOrbitActive()) {
                        Vec3 dir = FreeLook.freeDirection(
                                player.getYRot(), player.getXRot(), FreeLook.freeYaw, FreeLook.freePitch);
                        Vec3 pos = eye.subtract(dir.scale(distance)).add(up.scale(height));
                        return CameraShake.lookAngles(pos, eye);
                    }

                    Vec3 view = viewBasis;
                    Vec3 shoulderPos = eye.subtract(view.scale(distance))
                            .add(rightBasis.scale(side))
                            .add(up.scale(height));
                    return CameraShake.buzz(
                            new double[] {shoulderPos.x, shoulderPos.y, shoulderPos.z, frameYaw, framePitch});
                case 2:
                    if (onFoot(player)) {
                        chaseSmoothPos = null;
                        chaseSmoothLook = null;
                        double walkDistance = Math.max(2.0, CameraSettings.CAMERA_CHASE_DISTANCE.get() * zoomScale);
                        return groundCamera(mc, eye, viewBasis, walkDistance, 0.0, rightBasis);
                    } else {
                        Vec3 velocity = player.getDeltaMovement();
                        Vec3 dir = velocity.lengthSqr() > 0.01 ? velocity.normalize() : forward;
                        double chaseDistance = (Math.min(CameraSettings.CAMERA_CHASE_DISTANCE.get(), 4.5)
                                        + Math.min(1.5, velocity.length() * 0.25))
                                * zoomScale;
                        double chaseHeight = Math.min(CameraSettings.CAMERA_CHASE_HEIGHT.get(), 1.6) * zoomScale;
                        if (FreeLook.isOrbitActive()) {
                            Vec3 freeDir = FreeLook.freeDirection(
                                    player.getYRot(), player.getXRot(), FreeLook.freeYaw, FreeLook.freePitch);
                            Vec3 pos =
                                    eye.subtract(freeDir.scale(chaseDistance)).add(up.scale(chaseHeight));
                            return CameraShake.lookAngles(pos, eye);
                        } else {
                            Vec3 targetPos =
                                    eye.subtract(dir.scale(chaseDistance)).add(up.scale(chaseHeight));
                            Vec3 targetLook = eye.add(dir.scale(6.0)).add(up.scale(0.8));
                            double smooth = Math.max(0.0, Math.min(1.0, CameraSettings.CAMERA_CHASE_SMOOTH.get()));
                            double dt = frameDelta();
                            double tau = 0.04 + smooth * 0.12;
                            double alpha = smooth >= 0.999 ? 1.0 : 1.0 - Math.exp(-dt / Math.max(0.01, tau));
                            Vec3 targetOffset = targetPos.subtract(eye);
                            Vec3 targetLookOffset = targetLook.subtract(eye);
                            if (chaseSmoothPos != null && chaseSmoothLook != null) {
                                chaseSmoothPos = chaseSmoothPos.add(
                                        targetOffset.subtract(chaseSmoothPos).scale(alpha));
                                chaseSmoothLook = chaseSmoothLook.add(targetLookOffset
                                        .subtract(chaseSmoothLook)
                                        .scale(alpha));
                            } else {
                                chaseSmoothPos = targetOffset;
                                chaseSmoothLook = targetLookOffset;
                            }

                            return CameraShake.lookAngles(eye.add(chaseSmoothPos), eye.add(chaseSmoothLook));
                        }
                    }
                case 3:
                    if (onFoot(player)) {
                        FlybyCamera.flybyPos = null;
                        FlybyCamera.flybyPrevPos = null;
                        double walkDistance = Math.max(2.0, 4.2 * zoomScale);
                        return groundCamera(mc, eye, viewBasis, walkDistance, 0.9 * zoomScale, rightBasis);
                    }

                    if (FlybyCamera.flybyPos == null) {
                        FlybyCamera.beginFlybyFollow(eye, player.getDeltaMovement(), viewDirection(player), right, up);
                    }

                    Vec3 cameraPos = FlybyCamera.flybyPrevPos == null
                            ? FlybyCamera.flybyPos
                            : FlybyCamera.flybyPrevPos.add(FlybyCamera.flybyPos
                                    .subtract(FlybyCamera.flybyPrevPos)
                                    .scale(partialTicks));
                    return CameraShake.lookAngles(FlybyCamera.flybyTerrainSafe(mc, cameraPos), eye);
                default:
                    return null;
            }
        } else {
            return null;
        }
    }

    static Vec3 viewDirection(LocalPlayer player) {
        return viewDirection(player, player.getXRot());
    }

    static Vec3 viewDirection(LocalPlayer player, float pitchDeg) {
        float yaw = (float) Math.toRadians(player.getYRot());
        float pitch = (float) Math.toRadians(pitchDeg);
        return new Vec3(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
    }

    static Vec3 flightAxis(Vec3 velocity, Vec3 fallbackForward) {
        return velocity.lengthSqr() > 0.25 ? velocity.normalize() : fallbackForward;
    }

    static boolean onFoot(LocalPlayer player) {
        return player.onGround() && !player.isFallFlying();
    }

    static double[] groundCamera(Minecraft mc, Vec3 eye, Vec3 view, double distance, double side, Vec3 right) {
        Vec3 pos = eye.subtract(view.scale(distance));
        if (side != 0.0) {
            pos = pos.add(right.scale(side));
        }

        return CameraShake.lookAngles(FlybyCamera.flybyTerrainSafe(mc, pos), eye.add(view.scale(8.0)));
    }

    static double frameDelta() {
        long now = System.nanoTime();
        double dt = lastFrameNanos == 0L ? 0.05 : (now - lastFrameNanos) / 1.0E9;
        lastFrameNanos = now;
        return Math.max(0.001, Math.min(0.2, dt));
    }
}
