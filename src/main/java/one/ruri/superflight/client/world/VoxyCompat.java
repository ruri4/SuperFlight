package one.ruri.superflight.client.world;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import org.slf4j.Logger;

public final class VoxyCompat {
    private static final Logger LOG = ModLog.forClass(VoxyCompat.class);
    private static final long KNOWN_TTL_MS = 10000L;
    private static final long UNKNOWN_TTL_MS = 2000L;
    private static final int PENDING_LIMIT = 512;
    private static final int CACHE_LIMIT = 16384;
    private static final int COLLISION_LEVEL = 0;
    // Four-block voxels are enough for the radar and contrails, and skip the two most numerous section levels.
    private static final int VISUAL_LEVEL = 2;
    private static final ExecutorService HEIGHT_LOOKUP = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "superflight-voxy-height");
        thread.setDaemon(true);
        return thread;
    });
    private static volatile HeightCache heightCache;

    private record Height(double value, long atMs) {
        private boolean fresh(long nowMs) {
            return nowMs - atMs < (Double.isNaN(value) ? UNKNOWN_TTL_MS : KNOWN_TTL_MS);
        }
    }

    private record HeightCache(Level level, Map<Long, Height> heights, Set<Long> pending) {}

    private static final class Binding {
        private static final VoxyAccess ACCESS = bind();

        private static VoxyAccess bind() {
            try {
                return VoxyAccess.bind();
            } catch (ReflectiveOperationException | LinkageError e) {
                LOG.warn("This Voxy version is not supported, distant terrain collision is off: {}", e.toString());
                return null;
            }
        }
    }

    private VoxyCompat() {}

    public static boolean isInstalled() {
        return FabricLoader.getInstance().isModLoaded("voxy");
    }

    public static boolean isAvailable() {
        return isInstalled() && Binding.ACCESS != null;
    }

    /** Blocks on terrain loads, so call it from a worker thread. */
    public static Vec3 raycast(Level level, Vec3 eye, Vec3 direction, double maxDistance) {
        if (level == null || !isAvailable()) {
            return null;
        }

        try (VoxyCursor cursor = VoxyCursor.open(Binding.ACCESS, level)) {
            return cursor == null
                    ? null
                    : cursor.raycast(eye, direction, maxDistance, level.getMinY(), level.getMaxY());
        } catch (RuntimeException error) {
            LOG.debug("Voxy terrain ray failed: {}", error.toString());
            return null;
        }
    }

    /** Looks the height up directly on a worker thread. The client thread gets the last known value and a background refresh. */
    public static double surfaceHeightAt(int x, int z) {
        Minecraft mc = Minecraft.getInstance();
        Level level = mc.level;
        if (level == null || !isAvailable()) {
            return Double.NaN;
        }

        int fromY = scanStart(level, mc.player);
        return mc.isSameThread() ? cachedHeight(level, x, z, fromY) : queryHeight(level, x, z, fromY, COLLISION_LEVEL);
    }

    /** Under a bedrock roof the topmost block is always the roof, so the scan starts at the player there. */
    private static int scanStart(Level level, LocalPlayer player) {
        if (player == null || !level.dimensionType().hasCeiling()) {
            return level.getMaxY();
        }

        return Math.clamp(Mth.floor(player.getY()), level.getMinY(), level.getMaxY());
    }

    private static double cachedHeight(Level level, int x, int z, int fromY) {
        HeightCache cache = heightCache;
        if (cache == null || cache.level() != level) {
            cache = new HeightCache(level, new ConcurrentHashMap<>(), ConcurrentHashMap.newKeySet());
            heightCache = cache;
        }

        long key = (long) x << 32 | z & 0xFFFFFFFFL;
        Height known = cache.heights().get(key);
        if (known == null || !known.fresh(System.currentTimeMillis())) {
            requestHeight(cache, key, x, z, fromY);
        }

        return known == null ? Double.NaN : known.value();
    }

    private static void requestHeight(HeightCache cache, long key, int x, int z, int fromY) {
        if (cache.pending().size() >= PENDING_LIMIT || !cache.pending().add(key)) {
            return;
        }

        HEIGHT_LOOKUP.execute(() -> {
            try {
                // Requests queued before a level change are stale.
                if (heightCache != cache) {
                    return;
                }

                double height = queryHeight(cache.level(), x, z, fromY, VISUAL_LEVEL);
                if (cache.heights().size() >= CACHE_LIMIT) {
                    cache.heights().clear();
                }

                cache.heights().put(key, new Height(height, System.currentTimeMillis()));
            } finally {
                cache.pending().remove(key);
            }
        });
    }

    private static double queryHeight(Level level, int x, int z, int fromY, int finestLevel) {
        try (VoxyCursor cursor = VoxyCursor.open(Binding.ACCESS, level)) {
            return cursor == null
                    ? Double.NaN
                    : cursor.surface(x, z, fromY, level.getMinY(), level.getMaxY(), finestLevel);
        } catch (RuntimeException error) {
            LOG.debug("Voxy terrain height lookup failed at {} {}: {}", x, z, error.toString());
            return Double.NaN;
        }
    }
}
