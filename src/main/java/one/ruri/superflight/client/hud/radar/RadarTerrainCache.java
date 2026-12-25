package one.ruri.superflight.client.hud.radar;

import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import one.ruri.superflight.client.world.lod.DhCompat;
import one.ruri.superflight.client.world.lod.LodTerrain;

/** Caches and incrementally samples radar terrain heights. */
final class RadarTerrainCache {
    private static final int CACHE_SIZE = 8192;
    private static final int CACHE_MASK = CACHE_SIZE - 1;
    private static final int CACHE_PROBES = 8;
    private static final int DH_MISS_BUDGET_PER_TICK = 24;
    private static final long CHUNK_REFRESH_MS = 1500L;
    private static final long DH_RETRY_MS = 200L;
    private static final int SAMPLE_BUDGET_PER_TICK = 180;
    private static final MutableBlockPos SAMPLE_POS = new MutableBlockPos();
    private static final long[] cacheKeys = new long[CACHE_SIZE];
    private static final float[] cacheHeights = new float[CACHE_SIZE];
    private static final long[] cacheTimes = new long[CACHE_SIZE];
    private static final boolean[] cacheOccupied = new boolean[CACHE_SIZE];
    private static final boolean[] cacheValid = new boolean[CACHE_SIZE];
    private static final boolean[] cacheWater = new boolean[CACHE_SIZE];
    private static final boolean[] cacheFromChunk = new boolean[CACHE_SIZE];
    static int scanRing;
    static int scanIndex;
    static long tickCounter;

    private RadarTerrainCache() {}

    public static final class CellSample {
        public float height;
        public boolean valid;
        public boolean water;
    }

    public static void sampleCached(int worldX, int worldZ, CellSample out) {
        int slot = findSlot(packKey(worldX, worldZ));
        if (slot < 0 || !cacheValid[slot]) {
            out.valid = false;
            out.height = 0.0F;
            out.water = false;
            return;
        }
        out.valid = true;
        out.height = cacheHeights[slot];
        out.water = cacheWater[slot];
    }

    static void sampleTerrain(Minecraft mc, int cellStep) {
        boolean dhActive = LodTerrain.isAvailable();
        if (dhActive && tickCounter % 20L == 0L) DhCompat.primeLevelWrapper();
        int step = cellStep;
        int cx = Math.floorDiv(mc.player.getBlockX(), step) * step + (step >> 1);
        int cz = Math.floorDiv(mc.player.getBlockZ(), step) * step + (step >> 1);
        long nowMs = System.currentTimeMillis();
        int dhMisses = 0;
        for (int budget = SAMPLE_BUDGET_PER_TICK; budget > 0; budget--) {
            int ring = scanRing;
            int ringCount = ring == 0 ? 1 : 8 * ring;
            int index = scanIndex;
            int dx;
            int dz;
            if (ring == 0) {
                dx = 0;
                dz = 0;
            } else if (index <= 2 * ring) {
                dx = index - ring;
                dz = -ring;
            } else if (index <= 4 * ring + 1) {
                dx = index - (3 * ring + 1);
                dz = ring;
            } else {
                int side = index - (4 * ring + 2);
                int half = 2 * ring - 1;
                boolean left = side < half;
                dx = left ? -ring : ring;
                dz = left ? -ring + 1 + side : -ring + 1 + (side - half);
            }
            dhMisses += sampleCell(mc, cx + dx * step, cz + dz * step, dhActive, dhMisses, nowMs);
            scanIndex++;
            if (scanIndex >= ringCount) {
                scanIndex = 0;
                scanRing++;
                if (scanRing > RadarTracker.GRID_RADIUS) scanRing = 0;
            }
        }
    }

    private static int sampleCell(Minecraft mc, int wx, int wz, boolean dhActive, int dhMisses, long nowMs) {
        long key = packKey(wx, wz);
        int existing = findSlot(key);
        LevelChunk chunk = mc.level.getChunkSource().getChunk(wx >> 4, wz >> 4, ChunkStatus.FULL, false);
        if (chunk != null && chunk.getHighestFilledSectionIndex() >= 0) {
            boolean freshChunk = existing >= 0
                    && cacheValid[existing]
                    && cacheFromChunk[existing]
                    && nowMs - cacheTimes[existing] <= CHUNK_REFRESH_MS;
            if (freshChunk) return 0;
            int surfaceY = mc.level.getHeight(Types.WORLD_SURFACE, wx, wz);
            if (surfaceY > mc.level.getMinY() && surfaceY <= mc.level.getMaxY()) {
                SAMPLE_POS.set(wx, surfaceY - 1, wz);
                BlockState topState = chunk.getBlockState(SAMPLE_POS);
                boolean water = !topState.getFluidState().isEmpty();
                int y = surfaceY;
                if (!water) {
                    int solidY = mc.level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, wx, wz);
                    if (solidY > mc.level.getMinY() && solidY <= mc.level.getMaxY()) y = solidY;
                }
                putEntry(key, (float) y, true, water, true, nowMs);
                return 0;
            }
        }
        if (!dhActive) return 0;
        if (existing >= 0) {
            if (cacheValid[existing]) return 0;
            if (nowMs - cacheTimes[existing] < DH_RETRY_MS) return 0;
        }
        if (dhMisses >= DH_MISS_BUDGET_PER_TICK) return 0;
        double lodY = LodTerrain.surfaceHeightAt(wx, wz);
        if (!Double.isNaN(lodY)) {
            putEntry(key, (float) lodY, true, false, false, nowMs);
            return 0;
        }
        putEntry(key, 0.0F, false, false, false, nowMs);
        return 1;
    }

    static void clearCache() {
        Arrays.fill(cacheOccupied, false);
        Arrays.fill(cacheValid, false);
    }

    private static long packKey(int x, int z) {
        return ((long) x << 32) | (z & 0xFFFFFFFFL);
    }

    private static int cacheIndex(long key) {
        long mixed = key * 0x9E3779B97F4A7C15L;
        mixed ^= mixed >>> 32;
        return (int) mixed & CACHE_MASK;
    }

    private static int findSlot(long key) {
        int base = cacheIndex(key);
        for (int i = 0; i < CACHE_PROBES; i++) {
            int slot = (base + i) & CACHE_MASK;
            if (!cacheOccupied[slot]) return -1;
            if (cacheKeys[slot] == key) return slot;
        }
        return -1;
    }

    private static int putSlot(long key) {
        int base = cacheIndex(key);
        int oldest = base;
        long oldestTime = Long.MAX_VALUE;
        for (int i = 0; i < CACHE_PROBES; i++) {
            int slot = (base + i) & CACHE_MASK;
            if (!cacheOccupied[slot]) {
                cacheOccupied[slot] = true;
                cacheKeys[slot] = key;
                return slot;
            }
            if (cacheKeys[slot] == key) return slot;
            if (cacheTimes[slot] < oldestTime) {
                oldestTime = cacheTimes[slot];
                oldest = slot;
            }
        }
        cacheKeys[oldest] = key;
        return oldest;
    }

    private static void putEntry(long key, float height, boolean valid, boolean water, boolean fromChunk, long nowMs) {
        int slot = putSlot(key);
        cacheHeights[slot] = height;
        cacheValid[slot] = valid;
        cacheWater[slot] = water;
        cacheFromChunk[slot] = fromChunk;
        cacheTimes[slot] = nowMs;
    }
}
