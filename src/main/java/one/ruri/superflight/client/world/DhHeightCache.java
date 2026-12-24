package one.ruri.superflight.client.world;

import java.util.Arrays;

/** Stores a fixed-size open-addressed cache of LOD surface heights. */
final class DhHeightCache {
    private static final int HEIGHT_CACHE_SIZE = 16384;
    private static final long[] HEIGHT_KEYS = new long[16384];
    static final double[] HEIGHT_VALUES = new double[16384];
    static final long[] HEIGHT_TIMES = new long[16384];
    private static final byte[] HEIGHT_USED = new byte[16384];

    private DhHeightCache() {}

    static int findHeightSlot(long key) {
        int slot = heightSlot(key);

        for (int i = 0; i < 8; i++) {
            int index = slot + i & 16383;
            if (HEIGHT_USED[index] == 0) {
                return -1;
            }

            if (HEIGHT_KEYS[index] == key) {
                return index;
            }
        }

        return -1;
    }

    static void putHeight(long key, double value) {
        int slot = heightSlot(key);

        for (int i = 0; i < 8; i++) {
            int index = slot + i & 16383;
            if (HEIGHT_USED[index] == 0 || HEIGHT_KEYS[index] == key) {
                HEIGHT_USED[index] = 1;
                HEIGHT_KEYS[index] = key;
                HEIGHT_VALUES[index] = value;
                HEIGHT_TIMES[index] = System.currentTimeMillis();
                return;
            }
        }

        int index = slot & 16383;
        HEIGHT_USED[index] = 1;
        HEIGHT_KEYS[index] = key;
        HEIGHT_VALUES[index] = value;
        HEIGHT_TIMES[index] = System.currentTimeMillis();
    }

    private static int heightSlot(long key) {
        long hash = key * -7046029254386353131L;
        hash ^= hash >>> 29;
        hash *= -4658895280553007687L;
        hash ^= hash >>> 32;
        return (int) (hash & 16383L);
    }

    static void clearHeightCache() {
        Arrays.fill(HEIGHT_USED, (byte) 0);
    }
}
