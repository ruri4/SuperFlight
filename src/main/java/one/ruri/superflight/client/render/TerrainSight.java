package one.ruri.superflight.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.world.lod.LodTerrain;

/** Tests terrain and block line-of-sight occlusion against loaded chunks and LOD data. */
public final class TerrainSight {
    public static int dhQueryBudget;
    private static final double[] OCCLUSION_DISTANCES = new double[] {
        1.0, 2.0, 3.0, 4.0, 5.0, 6.0, 7.0, 8.0, 9.0, 10.0, 12.0, 14.0, 16.0, 18.0, 20.0, 24.0, 28.0, 32.0, 40.0, 48.0,
        56.0, 64.0, 72.0, 80.0, 88.0, 96.0, 112.0, 128.0, 144.0, 160.0, 176.0, 192.0, 208.0, 224.0, 256.0, 288.0, 320.0,
        352.0, 384.0, 416.0, 448.0, 480.0, 512.0, 576.0, 640.0, 704.0, 768.0, 896.0, 1024.0, 1280.0, 1536.0, 1792.0,
        2048.0, 2560.0, 3072.0, 3584.0, 4096.0, 5120.0, 6144.0
    };
    private static final MutableBlockPos OCCLUSION_POS = new MutableBlockPos();

    private TerrainSight() {}

    public static boolean isGroundViewer(Minecraft mc, double camX, double camY, double camZ) {
        if (mc.level == null) {
            return false;
        }

        BlockPos pos = BlockPos.containing(camX, camY, camZ);
        if (!mc.level.hasChunkAt(pos)) {
            return false;
        }

        int ground = mc.level.getHeight(Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
        return camY - ground < 1000.0;
    }

    public static boolean terrainOccluded(
            Level level, double camX, double camY, double camZ, double targetX, double targetY, double targetZ) {
        double dx = targetX - camX;
        double dy = targetY - camY;
        double dz = targetZ - camZ;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist < 8.0) {
            return false;
        }

        double scale = 1.0 / dist;

        for (double along : OCCLUSION_DISTANCES) {
            if (along >= dist) {
                break;
            }

            double t = along * scale;
            double x = camX + dx * t;
            double y = camY + dy * t;
            double z = camZ + dz * t;
            OCCLUSION_POS.set(x, y, z);
            boolean loaded = level.hasChunkAt(OCCLUSION_POS);
            double height = 0.0 / 0.0;
            double margin = 1.0;
            if (loaded) {
                height = level.getHeight(Types.MOTION_BLOCKING, OCCLUSION_POS.getX(), OCCLUSION_POS.getZ());
            }

            if ((!loaded || height <= level.getMinY()) && dhQueryBudget > 0) {
                dhQueryBudget--;
                double dh = LodTerrain.surfaceHeightAt(OCCLUSION_POS.getX(), OCCLUSION_POS.getZ());
                if (!Double.isNaN(dh)) {
                    height = dh;
                    margin = 2.0;
                }
            }

            if (!Double.isNaN(height) && y < height + margin) {
                return true;
            }
        }

        return false;
    }

    public static boolean lineOfSightBlocked(Minecraft mc, Vec3 from, Vec3 to) {
        if (mc != null && mc.level != null && mc.player != null) {
            Vec3 delta = to.subtract(from);
            double dist = delta.length();
            if (dist < 0.25) {
                return false;
            }

            Vec3 end = from.add(delta.scale((dist - 0.15) / dist));
            HitResult hit = mc.level.clip(new ClipContext(from, end, Block.COLLIDER, Fluid.NONE, mc.player));
            return hit.getType() != Type.MISS
                    ? true
                    : terrainOccluded(mc.level, from.x, from.y, from.z, end.x, end.y, end.z);
        } else {
            return false;
        }
    }
}
