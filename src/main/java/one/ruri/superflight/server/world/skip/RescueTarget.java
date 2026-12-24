package one.ruri.superflight.server.world.skip;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;

final class RescueTarget {
    private static final double END_VOID_LIFT_Y = 200.0;
    private static final int SEARCH_RADIUS = 8;

    private RescueTarget() {}

    static double height(ServerLevel level, int x, int z, int reason) {
        if (level.dimension() == Level.NETHER) {
            return netherHeight(level, x, z);
        }

        if (level.dimension() == Level.END && reason == SurfaceRescue.REASON_VOID) {
            return endLiftY(level);
        }

        double direct = columnHeight(level, x, z);
        if (!Double.isNaN(direct)) {
            return direct;
        }

        for (int radius = 1; radius <= SEARCH_RADIUS; radius++) {
            double found = ringHeight(level, x, z, radius);
            if (!Double.isNaN(found)) {
                return found;
            }
        }

        return level.dimension() == Level.END ? endLiftY(level) : Double.NaN;
    }

    private static double endLiftY(ServerLevel level) {
        return Math.min(END_VOID_LIFT_Y, (level.getMaxY() + 1) - 2.0);
    }

    private static double ringHeight(ServerLevel level, int x, int z, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) {
                    continue;
                }

                double found = columnHeight(level, x + dx, z + dz);
                if (!Double.isNaN(found)) {
                    return found;
                }
            }
        }

        return Double.NaN;
    }

    private static double columnHeight(ServerLevel level, int x, int z) {
        if (!level.hasChunkAt(new BlockPos(x, 0, z))) {
            return Double.NaN;
        }

        int height = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (height <= level.getMinY() + 1 || height >= level.getMaxY() + 1) {
            return Double.NaN;
        }

        return Math.min(height + 1.0, (level.getMaxY() + 1) - 2.0);
    }

    private static double netherHeight(ServerLevel level, int x, int z) {
        if (!level.hasChunkAt(new BlockPos(x, 0, z))) {
            return Double.NaN;
        }

        int min = level.getMinY() + 1;
        int max = (level.getMaxY() + 1) - 3;

        for (int y = max; y >= min; y--) {
            if (hasNetherHeadroom(level, x, y, z)) {
                return y + 0.1;
            }
        }

        return Double.NaN;
    }

    private static boolean hasNetherHeadroom(ServerLevel level, int x, int y, int z) {
        BlockPos below = new BlockPos(x, y - 1, z);
        BlockState belowState = level.getBlockState(below);
        if (belowState.getCollisionShape(level, below).isEmpty()
                || !belowState.getFluidState().isEmpty()) {
            return false;
        }

        BlockPos feet = new BlockPos(x, y, z);
        BlockState feetState = level.getBlockState(feet);
        if (!feetState.getCollisionShape(level, feet).isEmpty()
                || !feetState.getFluidState().isEmpty()) {
            return false;
        }

        BlockPos head = new BlockPos(x, y + 1, z);
        return level.getBlockState(head).getCollisionShape(level, head).isEmpty();
    }
}
