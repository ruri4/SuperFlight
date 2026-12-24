package one.ruri.superflight.client.world;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import org.slf4j.Logger;

public final class DhCompat {
    private static boolean initialised;
    private static long nextInitRetryMs;
    private static long nextColumnRetryMs;
    private static boolean available;
    private static Object terrainRepo;
    private static Object worldProxy;
    private static Method getSinglePlayerLevel;
    private static Method getAllLoadedLevels;
    private static long nextPrimeLogMs;
    private static final Logger LOG = ModLog.forClass(DhCompat.class);
    private static Method raycast;
    private static Method createSoftCache;
    private static Field resultSuccess;
    private static Field resultPayload;
    private static Field hitPos;
    private static Object softCache;
    private static final ThreadLocal<Object> THREAD_SOFT_CACHE = new ThreadLocal<>();
    private static boolean columnTried;
    private static boolean columnReady;
    private static Method getColumnData;
    private static Field blockStateWrapperField;
    private static Method isAirMethod;
    private static Field topYBlockPos;
    private static Field bottomYBlockPos;
    private static Object cachedLevelWrapper;
    private static long cachedLevelWrapperMs;
    private static Level cachedClientLevel;
    private static long dhBusyUntilMs;
    private static final int HEIGHT_CACHE_SIZE = 16384;
    private static final long[] HEIGHT_KEYS = new long[16384];
    private static final double[] HEIGHT_VALUES = new double[16384];
    private static final long[] HEIGHT_TIMES = new long[16384];
    private static final byte[] HEIGHT_USED = new byte[16384];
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
        if (!init()) {
            return null;
        }

        try {
            Object level = cachedLevelWrapper;
            if (level == null) {
                return null;
            }

            Object result = raycast.invoke(
                    terrainRepo,
                    level,
                    eye.x,
                    eye.y,
                    eye.z,
                    (float) direction.x,
                    (float) direction.y,
                    (float) direction.z,
                    (int) Math.max(16.0, maxDistance),
                    softCacheForThread());
            if (result != null && resultSuccess.getBoolean(result)) {
                Object hit = resultPayload.get(result);
                if (hit == null) {
                    return null;
                }

                Object pos = hitPos.get(hit);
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
            available = false;
            LOG.trace("Distant Horizons raycast probe failed: {}", error.toString());
            return null;
        }
    }

    public static boolean isAvailable() {
        return columnInit();
    }

    public static double lodSurfaceHeightAt(int x, int z) {
        if (!columnInit()) {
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
            clearHeightCache();
        }

        long key = (long) x << 32 ^ z & 4294967295L;
        int slot = findHeightSlot(key);
        if (slot >= 0) {
            double cachedValue = HEIGHT_VALUES[slot];
            if (!Double.isNaN(cachedValue) || System.currentTimeMillis() - HEIGHT_TIMES[slot] < 2000L) {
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
                    Object result = getColumnData.invoke(terrainRepo, levelWrapper, x, z, softCacheForThread());
                    if (result != null
                            && resultSuccess.getBoolean(result)
                            && resultPayload.get(result) instanceof Object[] dataPoints) {
                        int topSolid = -2147483648;
                        int topAirBottom = -2147483648;

                        for (Object point : dataPoints) {
                            if (point != null) {
                                int top = topYBlockPos.getInt(point);
                                int bottom = bottomYBlockPos.getInt(point);
                                boolean air = false;

                                try {
                                    Object wrapper = blockStateWrapperField.get(point);
                                    air = wrapper != null
                                            && isAirMethod != null
                                            && Boolean.TRUE.equals(isAirMethod.invoke(wrapper));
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

            putHeight(key, height);
            return height;
        }
    }

    public static void primeLevelWrapper() {
        if (columnInit()) {
            try {
                Minecraft mc = Minecraft.getInstance();
                if (mc == null || mc.level == null || !mc.isSameThread()) {
                    return;
                }

                Object wrapper = null;

                try {
                    wrapper = getSinglePlayerLevel.invoke(worldProxy);
                } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                    // Single-player level may be unavailable; fall back to all loaded levels.
                    wrapper = null;
                }

                if (wrapper == null && getAllLoadedLevels != null) {
                    try {
                        Object all = getAllLoadedLevels.invoke(worldProxy);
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
                            wrapper == null && getAllLoadedLevels == null ? "no-api" : "queried");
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
        if (!columnInit()) {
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

            Object result = getColumnData.invoke(terrainRepo, levelWrapper, x, z, softCacheForThread());
            if (result != null && resultSuccess.getBoolean(result)) {
                if (!(resultPayload.get(result) instanceof Object[] dataPoints)) {
                    return "no-points";
                } else {
                    StringBuilder b = new StringBuilder();
                    int n = 0;

                    for (Object point : dataPoints) {
                        if (point != null && n < 8) {
                            int top = topYBlockPos.getInt(point);
                            int bottom = bottomYBlockPos.getInt(point);
                            boolean air = false;

                            try {
                                Object wrapper = blockStateWrapperField.get(point);
                                air = wrapper != null
                                        && isAirMethod != null
                                        && Boolean.TRUE.equals(isAirMethod.invoke(wrapper));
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
                cachedLevelWrapper = getSinglePlayerLevel.invoke(worldProxy);
                cachedLevelWrapperMs = now;
                return cachedLevelWrapper;
            } else {
                return null;
            }
        }
    }

    private static int findHeightSlot(long key) {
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

    private static void putHeight(long key, double value) {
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

    private static void clearHeightCache() {
        Arrays.fill(HEIGHT_USED, (byte) 0);
    }

    private static synchronized boolean columnInit() {
        if (columnReady) {
            return true;
        }

        long now = System.currentTimeMillis();
        if (now < nextColumnRetryMs) {
            return false;
        }

        nextColumnRetryMs = now + 1000L;
        columnTried = true;

        try {
            if (!init()) {
                return false;
            }

            Class<?> repo = Class.forName("com.seibel.distanthorizons.api.interfaces.data.IDhApiTerrainDataRepo");
            Class<?> levelWrapper = Class.forName("com.seibel.distanthorizons.api.interfaces.world.IDhApiLevelWrapper");
            Class<?> cacheClass =
                    Class.forName("com.seibel.distanthorizons.api.interfaces.data.IDhApiTerrainDataCache");
            getColumnData = repo.getMethod("getColumnDataAtBlockPos", levelWrapper, int.class, int.class, cacheClass);
            Class<?> pointClass = Class.forName("com.seibel.distanthorizons.api.objects.data.DhApiTerrainDataPoint");
            topYBlockPos = pointClass.getField("topYBlockPos");
            bottomYBlockPos = pointClass.getField("bottomYBlockPos");
            blockStateWrapperField = pointClass.getField("blockStateWrapper");
            Class<?> wrapperClass =
                    Class.forName("com.seibel.distanthorizons.api.interfaces.block.IDhApiBlockStateWrapper");
            isAirMethod = wrapperClass.getMethod("isAir");
            columnReady = true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            // Distant Horizons API is missing or incompatible; retry after the cooldown.
            columnReady = false;
        }

        return columnReady;
    }

    private static Object softCacheForThread() {
        Object cache = THREAD_SOFT_CACHE.get();
        if (cache != null) {
            return cache;
        }

        try {
            if (createSoftCache != null) {
                cache = createSoftCache.invoke(terrainRepo);
                if (cache != null) {
                    THREAD_SOFT_CACHE.set(cache);
                    return cache;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            LOG.trace("Distant Horizons soft cache creation failed: {}", error.toString());
        }

        return softCache;
    }

    private static synchronized boolean init() {
        if (initialised && available) {
            return true;
        }

        long now = System.currentTimeMillis();
        if (now < nextInitRetryMs) {
            return available;
        }

        nextInitRetryMs = now + 1000L;
        initialised = true;

        try {
            if (!FabricLoader.getInstance().isModLoaded("distanthorizons")) {
                return false;
            }

            Class<?> delayed = Class.forName("com.seibel.distanthorizons.api.DhApi$Delayed");
            terrainRepo = delayed.getField("terrainRepo").get(null);
            worldProxy = delayed.getField("worldProxy").get(null);
            if (terrainRepo == null || worldProxy == null) {
                return false;
            }

            Class<?> levelWrapper = Class.forName("com.seibel.distanthorizons.api.interfaces.world.IDhApiLevelWrapper");
            Class<?> cacheClass =
                    Class.forName("com.seibel.distanthorizons.api.interfaces.data.IDhApiTerrainDataCache");
            getSinglePlayerLevel = worldProxy.getClass().getMethod("getSinglePlayerLevel");

            try {
                getAllLoadedLevels = worldProxy.getClass().getMethod("getAllLoadedLevelWrappers");
            } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
                // Older Distant Horizons versions lack the all-levels accessor.
                getAllLoadedLevels = null;
            }

            createSoftCache = terrainRepo.getClass().getMethod("createSoftCache");
            softCache = createSoftCache.invoke(terrainRepo);
            Class<?> resultClass = Class.forName("com.seibel.distanthorizons.api.objects.DhApiResult");
            resultSuccess = resultClass.getField("success");
            resultPayload = resultClass.getField("payload");
            Class<?> hitClass = Class.forName("com.seibel.distanthorizons.api.objects.data.DhApiRaycastResult");
            hitPos = hitClass.getField("pos");
            raycast = terrainRepo
                    .getClass()
                    .getMethod(
                            "raycast",
                            levelWrapper,
                            double.class,
                            double.class,
                            double.class,
                            float.class,
                            float.class,
                            float.class,
                            int.class,
                            cacheClass);
            available = true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            // Distant Horizons API is missing or incompatible; retry after the cooldown.
            available = false;
        }

        return available;
    }
}
