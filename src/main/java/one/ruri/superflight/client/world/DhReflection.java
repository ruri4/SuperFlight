package one.ruri.superflight.client.world;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.fabricmc.loader.api.FabricLoader;
import one.ruri.superflight.ModLog;
import org.slf4j.Logger;

/** Resolves and caches Distant Horizons reflection handles and soft caches. */
final class DhReflection {
    private static boolean initialised;
    private static long nextInitRetryMs;
    private static long nextColumnRetryMs;
    static boolean available;
    static Object terrainRepo;
    static Object worldProxy;
    static Method getSinglePlayerLevel;
    static Method getAllLoadedLevels;
    private static final Logger LOG = ModLog.forClass(DhReflection.class);
    static Method raycast;
    private static Method createSoftCache;
    static Field resultSuccess;
    static Field resultPayload;
    static Field hitPos;
    private static Object softCache;
    private static final ThreadLocal<Object> THREAD_SOFT_CACHE = new ThreadLocal<>();
    private static boolean columnTried;
    private static boolean columnReady;
    static Method getColumnData;
    static Field blockStateWrapperField;
    static Method isAirMethod;
    static Field topYBlockPos;
    static Field bottomYBlockPos;

    private DhReflection() {}

    static synchronized boolean columnInit() {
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

    static Object softCacheForThread() {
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

    static synchronized boolean init() {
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
