package one.ruri.superflight.client.world.lod;

import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Walks Voxy's terrain from coarse to fine. A coarse voxel is air only when every block inside it is air, so open space is crossed
 * in large steps. Holds one section per detail level until closed. Section loads can block, so never use it on the client thread.
 */
final class VoxyCursor implements AutoCloseable {
    private static final int SOLID = -1;
    private static final int SECTION_BITS = 5;
    private static final int SECTION_MASK = 31;
    private static final double EDGE_STEP = 0.001;
    private final VoxyAccess access;
    private final Object engine;
    private final Slot[] slots;

    private static final class Slot {
        private boolean resolved;
        private int x;
        private int y;
        private int z;
        private Object section;
        private long[] voxels;
    }

    VoxyCursor(VoxyAccess access, Object engine) {
        this.access = access;
        this.engine = engine;
        this.slots = new Slot[access.coarsestLevel() + 1];
        for (int level = 0; level < slots.length; level++) {
            slots[level] = new Slot();
        }

        // Keeps Voxy from closing the storage in the middle of a query.
        access.retainEngine(engine);
    }

    /** Returns null while Voxy has no terrain open for the level. */
    static VoxyCursor open(VoxyAccess access, Level level) {
        Object engine = access.engineFor(level);
        return engine == null ? null : new VoxyCursor(access, engine);
    }

    /** Returns the centre of the first solid block on the ray, or null. The direction must be normalised. */
    Vec3 raycast(Vec3 eye, Vec3 direction, double maxDistance, int minY, int maxY) {
        double floor = minY;
        double ceiling = maxY + 1.0;
        double travelled = 0.0;
        double end = maxDistance;
        if (direction.y != 0.0) {
            double toFloor = (floor - eye.y) / direction.y;
            double toCeiling = (ceiling - eye.y) / direction.y;
            travelled = Math.max(travelled, Math.min(toFloor, toCeiling));
            end = Math.min(end, Math.max(toFloor, toCeiling));
        } else if (eye.y < floor || eye.y >= ceiling) {
            return null;
        }

        while (travelled <= end) {
            double px = eye.x + direction.x * travelled;
            double py = eye.y + direction.y * travelled;
            double pz = eye.z + direction.z * travelled;
            int x = Mth.floor(px);
            int y = Mth.floor(py);
            int z = Mth.floor(pz);
            int shift = emptyShift(x, y, z, 0);
            if (shift == SOLID) {
                return new Vec3(x + 0.5, y + 0.5, z + 0.5);
            }

            double exit = Math.min(
                    exitDistance(px, x, direction.x, shift),
                    Math.min(exitDistance(py, y, direction.y, shift), exitDistance(pz, z, direction.z, shift)));
            travelled += Math.max(0.0, exit) + EDGE_STEP;
        }

        return null;
    }

    /**
     * Returns the first surface at or below {@code fromY}, or the top of the ground when {@code fromY} is inside it. NaN when the
     * column holds no terrain. {@code finestLevel} trades accuracy for fewer section loads: a level is 2^level blocks per voxel.
     */
    double surface(int x, int z, int fromY, int minY, int maxY, int finestLevel) {
        int y = fromY;
        if (emptyShift(x, y, z, finestLevel) == SOLID) {
            while (y <= maxY && emptyShift(x, y, z, finestLevel) == SOLID) {
                y = cellEnd(y, finestLevel);
            }

            return y;
        }

        while (y >= minY) {
            int shift = emptyShift(x, y, z, finestLevel);
            if (shift == SOLID) {
                return cellEnd(y, finestLevel);
            }

            y = cellStart(y, shift) - 1;
        }

        return Double.NaN;
    }

    /** Returns the size, as a power of two, of an empty cell containing the block, or SOLID. */
    private int emptyShift(int x, int y, int z, int finestLevel) {
        for (int level = access.coarsestLevel(); level >= finestLevel; level--) {
            int vx = x >> level;
            int vy = y >> level;
            int vz = z >> level;
            long[] voxels = voxelsAt(level, vx >> SECTION_BITS, vy >> SECTION_BITS, vz >> SECTION_BITS);
            if (voxels == null) {
                return level + SECTION_BITS;
            }

            if (access.isAir(voxels, vx & SECTION_MASK, vy & SECTION_MASK, vz & SECTION_MASK)) {
                return level;
            }
        }

        return SOLID;
    }

    private long[] voxelsAt(int level, int x, int y, int z) {
        Slot slot = slots[level];
        if (slot.resolved && slot.x == x && slot.y == y && slot.z == z) {
            return slot.voxels;
        }

        release(slot);
        slot.section = access.acquireSection(engine, level, x, y, z);
        slot.voxels = slot.section == null ? null : access.voxels(slot.section);
        slot.x = x;
        slot.y = y;
        slot.z = z;
        slot.resolved = true;
        return slot.voxels;
    }

    private void release(Slot slot) {
        Object section = slot.section;
        slot.section = null;
        slot.voxels = null;
        slot.resolved = false;
        if (section != null) {
            access.releaseSection(section);
        }
    }

    @Override
    public void close() {
        try {
            for (Slot slot : slots) {
                release(slot);
            }
        } finally {
            access.releaseEngine(engine);
        }
    }

    private static int cellStart(int block, int shift) {
        return (block >> shift) << shift;
    }

    private static int cellEnd(int block, int shift) {
        return ((block >> shift) + 1) << shift;
    }

    private static double exitDistance(double position, int block, double direction, int shift) {
        if (direction == 0.0) {
            return Double.POSITIVE_INFINITY;
        }

        int edge = direction > 0.0 ? cellEnd(block, shift) : cellStart(block, shift);
        return (edge - position) / direction;
    }
}
