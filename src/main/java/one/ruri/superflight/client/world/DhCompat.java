package one.ruri.superflight.client.world;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import org.slf4j.Logger;

public final class DhCompat {
    private static long nextPrimeLogMs;
    private static final Logger LOG = ModLog.forClass(DhCompat.class);
    private static Object cachedLevelWrapper;
    private static long cachedLevelWrapperMs;
    private static Level cachedClientLevel;
    private static long dhBusyUntilMs;
    private static final long HEIGHT_NAN_TTL_MS = 2000L;
    private static final ExecutorService LOD_HEIGHT_LOOKUP = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "superflight-dh-height");
        t.setDaemon(true);
        return t;
    });
    private static final ConcurrentHashMap<Long, Boolean> LOD_HEIGHT_PENDING = new ConcurrentHashMap<>();
    private static final int LOD_HEIGHT_PENDING_LIMIT = 512;

    private DhCompat() {}

    public static Vec3 raycast(Minecraft mc, Vec3 eye, Vec3 direction, double maxDistance) {
        if (!DhReflection.init()) {
            return null;
        }

        try {
            Object level = cachedLevelWrapper;
            if (level == null) {
                return null;
            }

            Object result = DhReflection.raycast.invoke(
                    DhReflection.terrainRepo,
                    level,
                    eye.x,
                    eye.y,
                    eye.z,
                    (float) direction.x,
                    (float) direction.y,
                    (float) direction.z,
                    (int) Math.max(16.0, maxDistance),
                    DhReflection.softCacheForThread());
            if (result != null && DhReflection.resultSuccess.getBoolean(result)) {
                Object hit = DhReflection.resultPayload.get(result);
                if (hit == null) {
                    return null;
                }

                Object pos = DhReflection.hitPos.get(hit);
                if (pos == null) {
                    return null;
                }

                int x = pos.getClass().getField("x").getInt(pos);
                int y = pos.getClass().getField("y").getInt(pos);
                int z = pos.getClass().getField("z").getInt(pos);
                return new Vec3(x + 0.5, y + 0.5, z + 0.5);
            } else {
                return null;
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            DhReflection.available = false;
            LOG.trace("Distant Horizons raycast probe failed: {}", error.toString());
            return null;
        }
    }

    public static boolean isAvailable() {
        return DhReflection.columnInit();
    }

    public static double lodSurfaceHeightAt(int x, int z) {
        if (!DhReflection.columnInit()) {
            return 0.0 / 0.0;
        }

        Minecraft mc = Minecraft.getInstance();
        Level level = mc.level;
        if (level == null) {
            return 0.0 / 0.0;
        }

        if (level != cachedClientLevel) {
            cachedClientLevel = level;
            cachedLevelWrapper = null;
            DhHeightCache.clearHeightCache();
        }

        long key = (long) x << 32 ^ z & 4294967295L;
        int slot = DhHeightCache.findHeightSlot(key);
        if (slot >= 0) {
            double cachedValue = DhHeightCache.HEIGHT_VALUES[slot];
            if (!Double.isNaN(cachedValue) || System.currentTimeMillis() - DhHeightCache.HEIGHT_TIMES[slot] < 2000L) {
                return cachedValue;
            }
        }

        long now = System.currentTimeMillis();
        if (now < dhBusyUntilMs) {
            return 0.0 / 0.0;
        }

        if (mc.isSameThread()) {
            if (LOD_HEIGHT_PENDING.size() < 512 && LOD_HEIGHT_PENDING.putIfAbsent(key, Boolean.TRUE) == null) {
                try {
                    LOD_HEIGHT_LOOKUP.execute(() -> {
                        try {
                            lodSurfaceHeightAt(x, z);
                        } catch (RuntimeException error) {
                            LOG.trace("asynchronous LOD height lookup failed: {}", error.toString());
                        } finally {
                            LOD_HEIGHT_PENDING.remove(key);
                        }
                    });
                } catch (RuntimeException error) {
                    LOG.trace("could not schedule asynchronous LOD height lookup: {}", error.toString());
                    LOD_HEIGHT_PENDING.remove(key);
                }
            }

            return 0.0 / 0.0;
        } else {
            double height = 0.0 / 0.0;

            try {
                Object levelWrapper = resolveLevelWrapper(now);
                if (levelWrapper != null) {
                    Object result = DhReflection.getColumnData.invoke(
                            DhReflection.terrainRepo, levelWrapper, x, z, DhReflection.softCacheForThread());
                    if (result != null
                            && DhReflection.resultSuccess.getBoolean(result)
                            && DhReflection.resultPayload.get(result) instanceof Object[] dataPoints) {
                        int topSolid = -2147483648;
                        int topAirBottom = -2147483648;

                        for (Object point : dataPoints) {
                            if (point != null) {
                                int top = DhReflection.topYBlockPos.getInt(point);
                                int bottom = DhReflection.bottomYBlockPos.getInt(point);
                                boolean air = false;

                                try {
                                    Object wrapper = DhReflection.blockStateWrapperField.get(point);
                                    air = wrapper != null
                                            && DhReflection.isAirMethod != null
                                            && Boolean.TRUE.equals(DhReflection.isAirMethod.invoke(wrapper));
                                } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                                    LOG.trace("block state air probe failed: {}", error.toString());
                                }

                                if (air) {
                                    if (bottom > topAirBottom) {
                                        topAirBottom = bottom;
                                    }
                                } else if (top > topSolid) {
                                    topSolid = top;
                                }
                            }
                        }

                        if (topAirBottom != -2147483648) {
                            height = topAirBottom;
                        } else if (topSolid != -2147483648) {
                            height = topSolid + 1.0;
                        }
                    }
                }
            } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                dhBusyUntilMs = now + 2000L;
                LOG.trace("Distant Horizons column lookup failed: {}", error.toString());
                return 0.0 / 0.0;
            }

            DhHeightCache.putHeight(key, height);
            return height;
        }
    }

    public static void primeLevelWrapper() {
        if (DhReflection.columnInit()) {
            try {
                Minecraft mc = Minecraft.getInstance();
                if (mc == null || mc.level == null || !mc.isSameThread()) {
                    return;
                }

                Object wrapper = null;

                try {
                    wrapper = DhReflection.getSinglePlayerLevel.invoke(DhReflection.worldProxy);
                } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                    // Single-player level may be unavailable; fall back to all loaded levels.
                    wrapper = null;
                }

                if (wrapper == null && DhReflection.getAllLoadedLevels != null) {
                    try {
                        Object all = DhReflection.getAllLoadedLevels.invoke(DhReflection.worldProxy);
                        if (all instanceof Iterable) {
                            for (Object candidate : (Iterable) all) {
                                if (candidate != null) {
                                    wrapper = candidate;
                                    break;
                                }
                            }
                        }
                    } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                        LOG.trace("could not list the loaded Distant Horizons levels: {}", error.toString());
                    }
                }

                cachedLevelWrapper = wrapper;
                cachedLevelWrapperMs = System.currentTimeMillis();
                long stamp = System.currentTimeMillis();
                if (stamp >= nextPrimeLogMs) {
                    nextPrimeLogMs = stamp + 5000L;
                    LOG.debug(
                            "dh prime wrapper={} loadedLevels={}",
                            wrapper == null ? "null" : wrapper.getClass().getSimpleName(),
                            wrapper == null && DhReflection.getAllLoadedLevels == null ? "no-api" : "queried");
                }
            } catch (RuntimeException error) {
                long stamp = System.currentTimeMillis();
                if (stamp >= nextPrimeLogMs) {
                    nextPrimeLogMs = stamp + 5000L;
                    LOG.debug("dh prime failed: {}", error.toString());
                }
            }
        }
    }

    public static String describeColumn(int x, int z) {
        if (!DhReflection.columnInit()) {
            return "dh-unavailable";
        }

        try {
            Minecraft mc = Minecraft.getInstance();
            Level level = mc.level;
            if (level == null) {
                return "no-level";
            }

            Object levelWrapper = resolveLevelWrapper(System.currentTimeMillis());
            if (levelWrapper == null) {
                return "no-wrapper";
            }

            Object result = DhReflection.getColumnData.invoke(
                    DhReflection.terrainRepo, levelWrapper, x, z, DhReflection.softCacheForThread());
            if (result != null && DhReflection.resultSuccess.getBoolean(result)) {
                if (!(DhReflection.resultPayload.get(result) instanceof Object[] dataPoints)) {
                    return "no-points";
                } else {
                    StringBuilder b = new StringBuilder();
                    int n = 0;

                    for (Object point : dataPoints) {
                        if (point != null && n < 8) {
                            int top = DhReflection.topYBlockPos.getInt(point);
                            int bottom = DhReflection.bottomYBlockPos.getInt(point);
                            boolean air = false;

                            try {
                                Object wrapper = DhReflection.blockStateWrapperField.get(point);
                                air = wrapper != null
                                        && DhReflection.isAirMethod != null
                                        && Boolean.TRUE.equals(DhReflection.isAirMethod.invoke(wrapper));
                            } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                                LOG.trace("block state air probe failed: {}", error.toString());
                            }

                            b.append(n == 0 ? "" : " ")
                                    .append(bottom)
                                    .append("..")
                                    .append(top)
                                    .append(air ? "a" : "s");
                            n++;
                        }
                    }

                    return b.length() == 0 ? "empty" : b.toString();
                }
            } else {
                return "no-data";
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            return "error-" + error.getClass().getSimpleName();
        }
    }

    private static Object resolveLevelWrapper(long now) throws ReflectiveOperationException {
        if (cachedLevelWrapper != null) {
            return cachedLevelWrapper;
        } else {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.isSameThread()) {
                cachedLevelWrapper = DhReflection.getSinglePlayerLevel.invoke(DhReflection.worldProxy);
                cachedLevelWrapperMs = now;
                return cachedLevelWrapper;
            } else {
                return null;
            }
        }
    }
}
