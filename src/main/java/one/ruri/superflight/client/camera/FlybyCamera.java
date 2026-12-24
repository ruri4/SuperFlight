package one.ruri.superflight.client.camera;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.FxConfig;

/** Manages flyby camera state, follow initialization, lifetime, and terrain clearance. */
final class FlybyCamera {
    static Vec3 flybyPrevPos;
    static Vec3 flybyPos;
    static Vec3 flybyAxis = new Vec3(0.0, 0.0, 1.0);
    static int flybyTicks;
    static int flybyMaxTicks = 400;
    static boolean flybyPassed;
    static boolean flybyWasBoosting;
    static int flybyPostBoostTicks;

    private FlybyCamera() {}

    static Vec3 flybyTerrainSafe(Minecraft mc, Vec3 cameraPos) {
        if (mc.level == null) {
            return cameraPos;
        }

        int bx = Mth.floor(cameraPos.x);
        int bz = Mth.floor(cameraPos.z);
        BlockPos column = new BlockPos(bx, 0, bz);
        if (!mc.level.hasChunkAt(column)) {
            return cameraPos;
        }

        double surface = isNether(mc)
                ? netherColumnTop(mc, bx, bz, cameraPos.y)
                : mc.level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
        if (Double.isNaN(surface)) {
            return cameraPos;
        }

        double y = cameraPos.y;
        double minY = surface + 1.25;
        if (y < minY) {
            y = minY;
        }

        for (int i = 0; i < 8; i++) {
            BlockPos probe = new BlockPos(bx, Mth.floor(y + 0.2), bz);
            if (mc.level.getBlockState(probe).getCollisionShape(mc.level, probe).isEmpty()) {
                break;
            }

            y += 0.5;
        }

        return new Vec3(cameraPos.x, y, cameraPos.z);
    }

    private static boolean isNether(Minecraft mc) {
        return mc.level != null && mc.level.dimension() == Level.NETHER;
    }

    private static double netherColumnTop(Minecraft mc, int bx, int bz, double fromY) {
        if (mc.level == null) {
            return 0.0 / 0.0;
        }

        int minY = mc.level.getMinY();
        int maxY = mc.level.getMaxY();
        int start = Math.max(minY, Math.min(maxY, Mth.floor(fromY)));

        for (int y = start; y >= minY; y--) {
            BlockPos pos = new BlockPos(bx, y, bz);
            if (!mc.level.getBlockState(pos).getCollisionShape(mc.level, pos).isEmpty()) {
                return y + 1.0;
            }
        }

        return 0.0 / 0.0;
    }

    static void beginFlybyFollow(Vec3 eye, Vec3 velocity, Vec3 forward, Vec3 right, Vec3 up) {
        Vec3 axis = forward;
        Vec3 sideAxis = axis.cross(up);
        if (sideAxis.lengthSqr() < 1.0E-4) {
            sideAxis = right;
        } else {
            sideAxis = sideAxis.normalize();
        }

        double distance = Math.max(16.0, CameraController.config(FxConfig.CAMERA_FLYBY_DISTANCE, 40.0));
        double side = Math.max(6.0, distance * 0.18);
        double height = Math.max(3.0, distance * 0.1);
        flybyAxis = axis;
        flybyPrevPos = eye.add(axis.scale(distance)).add(sideAxis.scale(side)).add(up.scale(height));
        flybyPos = flybyPrevPos;
        flybyTicks = 0;
        flybyPassed = false;
        flybyWasBoosting = false;
        flybyPostBoostTicks = 0;
        CameraLens.fovSmooth = 0.0F / 0.0F;
        CameraLens.fovLastNanos = 0L;
        double slow = Math.max(0.5, Math.min(0.999, CameraController.config(FxConfig.CAMERA_FLYBY_SLOW, 0.97)));
        computeFlybyLifetime(distance, slow);
    }

    private static void computeFlybyLifetime(double distance, double slow) {
        double speed = playerSpeed();
        double relativeSpeed = Math.max(0.4, speed * (1.0 - slow));
        double seconds = (distance + 160.0) / (relativeSpeed * 20.0);
        seconds = Math.max(6.0, Math.min(12.0, seconds));
        flybyMaxTicks = (int) (seconds * 20.0);
    }

    private static double playerSpeed() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player == null ? 0.0 : player.getDeltaMovement().length();
    }
}
