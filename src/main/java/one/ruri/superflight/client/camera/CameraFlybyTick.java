package one.ruri.superflight.client.camera;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.flight.state.FlightState;
import one.ruri.superflight.config.client.CameraSettings;

/** Updates the flyby camera position and re-arm state each client tick. */
final class CameraFlybyTick {
    private CameraFlybyTick() {}

    static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        Vec3 eye = player.getEyePosition(1.0F);
        new Vec3(-Math.sin(Math.toRadians(player.getYRot())), 0.0, Math.cos(Math.toRadians(player.getYRot())));
        Vec3 right =
                new Vec3(Math.cos(Math.toRadians(player.getYRot())), 0.0, Math.sin(Math.toRadians(player.getYRot())));
        Vec3 up = new Vec3(0.0, 1.0, 0.0);
        boolean walking = player.onGround() && !player.isFallFlying();
        if (walking) {
            FlybyCamera.flybyPos = null;
            FlybyCamera.flybyPrevPos = null;
        } else if (FlybyCamera.flybyPos == null) {
            FlybyCamera.beginFlybyFollow(eye, player.getDeltaMovement(), CameraPose.viewDirection(player), right, up);
        } else {
            FlybyCamera.flybyPrevPos = FlybyCamera.flybyPos;
            Vec3 velocity = player.getDeltaMovement();
            double speed = velocity.length();
            double slow = Math.max(0.5, Math.min(0.999, CameraSettings.CAMERA_FLYBY_SLOW.get()));
            double relative = speed * (1.0 - slow);
            double cruise = !(relative >= 0.4) && !(speed <= 0.4) ? 1.0 - 0.4 / speed : slow;
            boolean boosting = FlightState.current().ignitePulseTicks() > 0;
            if (FlybyCamera.flybyWasBoosting && !boosting) {
                FlybyCamera.flybyPostBoostTicks = 20;
            }

            FlybyCamera.flybyWasBoosting = boosting;
            double distanceBefore = FlybyCamera.flybyPos.distanceTo(eye);
            double cameraFactor;
            if (boosting) {
                cameraFactor = distanceBefore > 80.0 ? 1.0 : 0.5;
            } else {
                cameraFactor = cruise;
            }

            FlybyCamera.flybyPos = FlybyCamera.flybyPos.add(velocity.scale(cameraFactor));
            Vec3 safePos = FlybyCamera.flybyTerrainSafe(mc, FlybyCamera.flybyPos);
            FlybyCamera.flybyPos = FlybyCamera.flybyPos.add(
                    safePos.subtract(FlybyCamera.flybyPos).scale(0.6));
            FlybyCamera.flybyTicks++;
            double flybyDistance = FlybyCamera.flybyPos.distanceTo(eye);
            Vec3 axis = CameraPose.flightAxis(velocity, FlybyCamera.flybyAxis);
            FlybyCamera.flybyPassed = axis.dot(eye.subtract(FlybyCamera.flybyPos)) > 0.0;
            boolean expired = FlybyCamera.flybyTicks >= FlybyCamera.flybyMaxTicks;
            boolean receded = !boosting && flybyDistance > 70.0 && FlybyCamera.flybyTicks > 30;
            boolean emergency = flybyDistance > 400.0;
            if (FlybyCamera.flybyPostBoostTicks > 0 && !boosting) {
                FlybyCamera.flybyPostBoostTicks--;
            } else if (!boosting && (expired || receded || emergency)) {
                FlybyCamera.beginFlybyFollow(eye, velocity, CameraPose.viewDirection(player), right, up);
            }
        }
    }
}
