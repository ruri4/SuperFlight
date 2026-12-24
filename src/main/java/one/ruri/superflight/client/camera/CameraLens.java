package one.ruri.superflight.client.camera;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.world.phys.Vec3;

/** Adjusts fog distances and dynamic field of view for custom camera modes. */
public final class CameraLens {
    static float fovSmooth = 0.0F / 0.0F;
    private static float fovLastApplied = 0.0F / 0.0F;
    static long fovLastNanos;
    static double lastFov = 70.0;

    private CameraLens() {}

    public static void adjustFog(Camera camera, float partialTick, FogData fog) {
        if (CameraController.mode != 0) {
            double distance = CameraController.lastCameraDistance;
            if (!(distance < 16.0)) {
                float near = fog.environmentalStart;
                float far = fog.environmentalEnd;
                float wantedNear = (float) Math.max(near, distance - 8.0);
                float wantedFar = (float) Math.max(far, distance + 48.0);
                if (wantedNear > near) {
                    near = wantedNear;
                    fog.environmentalStart = near;
                    fog.renderDistanceStart = Math.max(fog.renderDistanceStart, near);
                }

                if (wantedFar > far) {
                    far = wantedFar;
                    fog.environmentalEnd = far;
                    fog.renderDistanceEnd = Math.max(fog.renderDistanceEnd, far);
                    fog.skyEnd = Math.max(fog.skyEnd, far);
                }
            }
        }
    }

    public static double computeFov(Camera camera, float partialTick, double fov) {
        CameraZoom.tickZoomSmoothing();
        lastFov = fov;
        if (CameraController.mode == 3) {
            Minecraft pausedCheck = Minecraft.getInstance();
            if (!pausedCheck.isPaused() && pausedCheck.gui.screen() == null) {
                LocalPlayer player = pausedCheck.player;
                if (player != null) {
                    Vec3 cameraPos = camera.position();
                    Vec3 eye = player.getEyePosition(partialTick);
                    double distance = cameraPos.distanceTo(eye);
                    if (!(distance < 0.5)) {
                        if (!player.onGround() || player.isFallFlying()) {
                            Vec3 velocity = player.getDeltaMovement();
                            Vec3 axis = CameraController.flightAxis(velocity, FlybyCamera.flybyAxis);
                            double axial = axis.dot(cameraPos.subtract(eye));
                            boolean zoomPhase = axial < 18.0;
                            double base = fov;
                            double target = base;
                            if (zoomPhase) {
                                double fraction = 0.22;
                                double telephoto = Math.toDegrees(2.0 * Math.atan(1.8 / (2.0 * distance * fraction)));
                                target = Math.max(12.0, Math.min(base, telephoto));
                            }

                            long now = System.nanoTime();
                            double dt = fovLastNanos == 0L ? 0.05 : (now - fovLastNanos) / 1.0E9;
                            fovLastNanos = now;
                            dt = Math.max(0.001, Math.min(0.2, dt));
                            if (Float.isNaN(fovSmooth)) {
                                fovSmooth = (float) target;
                            } else {
                                double alpha = 1.0 - Math.exp(-dt / 0.45);
                                fovSmooth = fovSmooth + (float) ((target - fovSmooth) * alpha);
                            }

                            float applied = (float) Math.max(12.0, Math.min(base, fovSmooth));
                            fovLastApplied = applied;
                            return applied;
                        }
                    }
                }
            } else {
                if (!Float.isNaN(fovLastApplied)) {
                    return fovLastApplied;
                }
            }
        }

        return fov;
    }
}
