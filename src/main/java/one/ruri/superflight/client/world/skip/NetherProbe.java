package one.ruri.superflight.client.world.skip;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

final class NetherProbe {
    private static final double DEFAULT_ROOF_FLOOR = 128.0;

    private NetherProbe() {}

    static double surface(LocalPlayer player, Minecraft mc, BlockPos feet) {
        if (mc.level == null || !mc.level.hasChunkAt(feet)) {
            return Double.NaN;
        }
        int minY = mc.level.getMinY();
        int maxY = mc.level.getMaxY();
        int startY = Math.max(minY, Math.min(maxY, Mth.floor(player.getY())));
        if (blocked(mc, feet, startY)) {
            int y = startY;
            while (y < maxY && blocked(mc, feet, y + 1)) {
                y++;
            }
            return y + 1.0;
        }
        for (int y = startY; y >= minY; y--) {
            if (blocked(mc, feet, y) || fluid(mc, feet, y)) {
                return y + 1.0;
            }
        }
        for (int y = minY + 1; y < maxY; y++) {
            if (blocked(mc, feet, y - 1) && !blocked(mc, feet, y) && !blocked(mc, feet, y + 1) && !fluid(mc, feet, y)) {
                return y;
            }
        }
        return Double.NaN;
    }

    static double roofFloor(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            return DEFAULT_ROOF_FLOOR;
        }
        BlockPos feet = mc.player.blockPosition();
        int minY = mc.level.getMinY();
        int maxY = mc.level.getMaxY();
        for (int y = maxY; y >= minY; y--) {
            if (blocked(mc, feet, y)) {
                return y + 1.0;
            }
        }
        return DEFAULT_ROOF_FLOOR;
    }

    private static boolean blocked(Minecraft mc, BlockPos column, int y) {
        BlockPos pos = new BlockPos(column.getX(), y, column.getZ());
        return !mc.level.getBlockState(pos).getCollisionShape(mc.level, pos).isEmpty();
    }

    private static boolean fluid(Minecraft mc, BlockPos column, int y) {
        BlockPos pos = new BlockPos(column.getX(), y, column.getZ());
        return !mc.level.getBlockState(pos).getFluidState().isEmpty();
    }
}
