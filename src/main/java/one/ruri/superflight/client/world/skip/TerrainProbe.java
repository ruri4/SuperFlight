package one.ruri.superflight.client.world.skip;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class TerrainProbe {
    private static final int MIN_IMPACT_STEPS = 4;
    private static final int MAX_IMPACT_STEPS = 140;
    private static final double[] CENTRE_SAMPLE_YS = {0.15, 0.95, 1.7};
    private static final double[] CORNER_SAMPLE_YS = {0.15, 1.7};
    private static final double[] CORNER_OFFSETS = {-0.3, 0.3};
    private static final double SOLID_TOP_EPSILON = 0.001;
    private static final int SAFE_SPOT_DEPTH = 4;

    private TerrainProbe() {}

    static boolean isNether(Minecraft mc) {
        return mc.level != null && mc.level.dimension() == Level.NETHER;
    }

    static boolean chunkUsable(Minecraft mc, int chunkX, int chunkZ) {
        if (mc.level == null) {
            return false;
        }
        LevelChunk chunk = mc.level.getChunkSource().getChunk(chunkX, chunkZ, ChunkStatus.FULL, false);
        return chunk != null && chunk.getHighestFilledSectionIndex() >= 0;
    }

    static double columnSurface(Minecraft mc, BlockPos feet) {
        if (mc == null || mc.level == null || !mc.level.hasChunkAt(feet)) {
            return Double.NaN;
        }
        if (mc.level.dimension() == Level.NETHER) {
            return Double.NaN;
        }
        int surface = mc.level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, feet.getX(), feet.getZ());
        if (surface <= mc.level.getMinY() || surface > mc.level.getMaxY()) {
            return Double.NaN;
        }
        return mc.level
                        .getBlockState(new BlockPos(feet.getX(), surface - 1, feet.getZ()))
                        .isAir()
                ? Double.NaN
                : surface;
    }

    static double surfaceEstimate(LocalPlayer player, Minecraft mc, BlockPos feet) {
        if (isNether(mc)) {
            return NetherProbe.surface(player, mc, feet);
        }
        if (mc.level != null && mc.level.hasChunkAt(feet)) {
            int surface = mc.level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, feet.getX(), feet.getZ());
            if (surface > mc.level.getMinY()) {
                return surface;
            }
        }
        return Double.NaN;
    }

    public static double radarAltitude(LocalPlayer player) {
        if (player == null || player.level() == null) {
            return Double.NaN;
        }
        Minecraft mc = Minecraft.getInstance();
        BlockPos feet = player.blockPosition();
        double ground = isNether(mc) ? NetherProbe.surface(player, mc, feet) : Double.NaN;
        if (Double.isNaN(ground) && player.level().hasChunkAt(feet)) {
            int height = player.level().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, feet.getX(), feet.getZ());
            if (height > player.level().getMinY()
                    && height <= player.level().getMaxY()
                    && !player.level()
                            .getBlockState(new BlockPos(feet.getX(), height - 1, feet.getZ()))
                            .isAir()) {
                ground = height;
            }
        }
        if (Double.isNaN(ground)) {
            if (player.onGround() && !player.isFallFlying()) {
                return 0.0;
            }
            ground = player.level().getSeaLevel();
        }
        return Math.max(0.0, player.getY() - ground);
    }

    static boolean underFootReady(Minecraft mc, BlockPos feet) {
        if (mc.level == null) {
            return false;
        }
        if (!chunkUsable(mc, feet.getX() >> 4, feet.getZ() >> 4)) {
            return false;
        }
        int minY = mc.level.getMinY();
        for (int y = Math.min(feet.getY(), mc.level.getMaxY() - 1); y > minY; y--) {
            BlockPos pos = new BlockPos(feet.getX(), y, feet.getZ());
            BlockState state = mc.level.getBlockState(pos);
            if (!state.isAir() && !state.getCollisionShape(mc.level, pos).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    static boolean stuckInSolid(LocalPlayer player, Minecraft mc) {
        if (player == null || mc.level == null) {
            return false;
        }
        if (player.isInWall()) {
            return true;
        }
        BlockPos feet = player.blockPosition();
        if (!mc.level.hasChunkAt(feet)) {
            return false;
        }
        BlockState state = player.level().getBlockState(feet);
        VoxelShape shape = state.getCollisionShape(player.level(), feet);
        if (shape.isEmpty() || !state.isCollisionShapeFullBlock(player.level(), feet)) {
            return false;
        }
        double top = feet.getY() + shape.max(Axis.Y);
        return player.getY() < top - SOLID_TOP_EPSILON;
    }

    static boolean safeTeleportSpot(Minecraft mc, double x, double y, double z) {
        if (mc.level == null) {
            return false;
        }
        BlockPos feet = new BlockPos(Mth.floor(x), Mth.floor(y), Mth.floor(z));
        if (!mc.level.getFluidState(feet).isEmpty()
                || !mc.level.getFluidState(feet.above()).isEmpty()
                || !mc.level.getFluidState(feet.below()).isEmpty()) {
            return false;
        }
        for (int dy = 1; dy <= SAFE_SPOT_DEPTH; dy++) {
            if (hasCollision(mc, feet.below(dy))) {
                return true;
            }
        }
        return false;
    }

    static BlockPos impact(LocalPlayer player, Minecraft mc, Vec3 motion, double horizonTicks) {
        if (player == null || mc == null || mc.level == null || motion == null) {
            return null;
        }
        double span = motion.length() * horizonTicks;
        int steps = Math.max(MIN_IMPACT_STEPS, Math.min(MAX_IMPACT_STEPS, (int) Math.ceil(span)));
        int lastChunkX = Integer.MIN_VALUE;
        int lastChunkZ = Integer.MIN_VALUE;
        boolean lastLoaded = false;
        for (int i = 0; i <= steps; i++) {
            double t = horizonTicks * i / steps;
            double px = player.getX() + motion.x * t;
            double py = player.getY() + motion.y * t;
            double pz = player.getZ() + motion.z * t;
            int bx = (int) Math.floor(px);
            int bz = (int) Math.floor(pz);
            int chunkX = bx >> 4;
            int chunkZ = bz >> 4;
            if (chunkX != lastChunkX || chunkZ != lastChunkZ) {
                lastChunkX = chunkX;
                lastChunkZ = chunkZ;
                lastLoaded = chunkUsable(mc, chunkX, chunkZ);
            }
            if (!lastLoaded) {
                continue;
            }
            BlockPos hit = hitAt(mc, px, py, pz, bx, bz);
            if (hit != null) {
                return hit;
            }
        }
        return null;
    }

    private static BlockPos hitAt(Minecraft mc, double px, double py, double pz, int bx, int bz) {
        for (double dy : CENTRE_SAMPLE_YS) {
            BlockPos centre = new BlockPos(bx, (int) Math.floor(py + dy), bz);
            if (hasCollision(mc, centre)) {
                return centre;
            }
        }
        for (double dy : CORNER_SAMPLE_YS) {
            BlockPos corner = cornerHitAt(mc, px, py + dy, pz);
            if (corner != null) {
                return corner;
            }
        }
        return null;
    }

    private static BlockPos cornerHitAt(Minecraft mc, double px, double sampleY, double pz) {
        int by = (int) Math.floor(sampleY);
        for (double ox : CORNER_OFFSETS) {
            BlockPos corner = new BlockPos((int) Math.floor(px + ox), by, (int) Math.floor(pz - ox));
            if (hasCollision(mc, corner)) {
                return corner;
            }
        }
        return null;
    }

    private static boolean hasCollision(Minecraft mc, BlockPos pos) {
        return !mc.level.getBlockState(pos).getCollisionShape(mc.level, pos).isEmpty();
    }
}
