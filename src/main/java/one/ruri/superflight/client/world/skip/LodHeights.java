package one.ruri.superflight.client.world.skip;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.world.DhCompat;
import one.ruri.superflight.client.world.LodTerrain;
import one.ruri.superflight.config.client.ChunkSkipSettings;
import one.ruri.superflight.server.world.skip.PathHeights;
import org.slf4j.Logger;

final class LodHeights {
    private static final Logger LOG = ModLog.forClass(LodHeights.class);
    private static final long CACHE_TTL_MS = 2000L;
    private static final int CACHE_MAX_SIZE = 4096;
    private static final int PENDING_LIMIT = 48;
    private static final int URGENT_LIMIT = 28;
    private static final int SKIP_BUDGET = 28;
    private static final int NORMAL_BUDGET = 8;
    private static final int POOL_THREADS = 3;
    private static final long PROBE_SILENCE_MS = 2500L;
    private static final long PROBE_RETRY_MS = 2000L;
    private static final int QUERY_LOG_INTERVAL = 40;
    private static final long NANOS_PER_MS = 1_000_000L;
    private static final long LOW_INT_MASK = 0xFFFFFFFFL;
    private static final double NETHER_ROOF_MARGIN = 2.0;

    private static final ConcurrentHashMap<Long, double[]> CACHE = new ConcurrentHashMap<>();
    private static final Set<Long> PENDING = ConcurrentHashMap.newKeySet();
    static final ExecutorService HEIGHT_POOL = newPool("superflight-lod-height");
    private static final ExecutorService URGENT_POOL = newPool("superflight-lod-urgent");
    private static final AtomicInteger URGENT_INFLIGHT = new AtomicInteger();
    private static final AtomicInteger QUERY_COUNT = new AtomicInteger();

    private static int budget;
    private static Level level;
    private static volatile long lastAnswerMs;
    private static volatile long lastQueryDoneMs;
    private static volatile boolean probePaused;
    private static volatile long lastProbeRetryMs;

    private LodHeights() {}

    static void refillBudget() {
        budget = SkipState.skipping() ? SKIP_BUDGET : NORMAL_BUDGET;
    }

    static double cached(int x, int z) {
        double[] entry = CACHE.get(columnKey(x, z));
        if (entry == null) {
            return Double.NaN;
        }
        return isFresh(entry, System.currentTimeMillis()) ? entry[0] : Double.NaN;
    }

    static void requestUrgent(int x, int z) {
        ensureLevel();
        long key = columnKey(x, z);
        double[] entry = CACHE.get(key);
        if (entry != null && isFresh(entry, System.currentTimeMillis())) {
            return;
        }
        if (PENDING.contains(key) || URGENT_INFLIGHT.get() >= URGENT_LIMIT || !PENDING.add(key)) {
            return;
        }
        URGENT_INFLIGHT.incrementAndGet();
        try {
            URGENT_POOL.execute(() -> runUrgent(x, z));
        } catch (RuntimeException error) {
            LOG.trace("lod urgent height query rejected: {}", error.toString());
            PENDING.remove(key);
            URGENT_INFLIGHT.decrementAndGet();
        }
    }

    static double coarse(LocalPlayer player, Minecraft mc, BlockPos feet) {
        double result = Double.NaN;
        if (TerrainProbe.chunkUsable(mc, feet.getX() >> 4, feet.getZ() >> 4)) {
            double client = TerrainProbe.surfaceEstimate(player, mc, feet);
            if (!Double.isNaN(client)) {
                result = client;
            }
        }
        if (Double.isNaN(result) && !probeMuted()) {
            double lod = queryAsync(feet.getX(), feet.getZ());
            if (!Double.isNaN(lod)) {
                result = lod;
            }
        }
        if (TerrainProbe.isNether(mc) && !Double.isNaN(result) && result >= mc.level.getMaxY() - NETHER_ROOF_MARGIN) {
            return Double.NaN;
        }
        return result;
    }

    static boolean probeMuted() {
        if (!SkipState.skipping()) {
            probePaused = false;
            return false;
        }
        if (!smartProbeEnabled() || probePaused) {
            return true;
        }
        long now = System.currentTimeMillis();
        long lastSeen = Math.max(lastAnswerMs, lastQueryDoneMs);
        if (lastSeen != 0L && now - lastSeen > PROBE_SILENCE_MS && PENDING.isEmpty()) {
            probePaused = true;
            lastProbeRetryMs = now;
            return true;
        }
        return false;
    }

    static void retryProbe() {
        if (!SkipState.skipping() || !smartProbeEnabled() || !probePaused) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastProbeRetryMs < PROBE_RETRY_MS) {
            return;
        }
        lastProbeRetryMs = now;
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.player != null) {
            requestUrgent(Mth.floor(mc.player.getX()), Mth.floor(mc.player.getZ()));
        }
    }

    static void restartProbe() {
        long now = System.currentTimeMillis();
        lastAnswerMs = now;
        lastQueryDoneMs = now;
        probePaused = false;
        lastProbeRetryMs = 0L;
    }

    static String evidence(int x, int z) {
        long key = columnKey(x, z);
        double[] entry = CACHE.get(key);
        if (entry != null && isFresh(entry, System.currentTimeMillis())) {
            return Double.isNaN(entry[0]) ? "nd" : "ok";
        }
        return PENDING.contains(key) ? "q" : "?";
    }

    private static ExecutorService newPool(String name) {
        return Executors.newFixedThreadPool(POOL_THREADS, runnable -> {
            Thread thread = new Thread(runnable, name);
            thread.setDaemon(true);
            return thread;
        });
    }

    private static long columnKey(int x, int z) {
        return (long) x << 32 ^ z & LOW_INT_MASK;
    }

    private static boolean isFresh(double[] entry, long now) {
        return now - (long) entry[1] < CACHE_TTL_MS;
    }

    private static boolean smartProbeEnabled() {
        return ChunkSkipSettings.SKIP_SMART_LOD_PROBE.get() && LodTerrain.isInstalled();
    }

    private static void ensureLevel() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.level != level) {
            level = mc.level;
            CACHE.clear();
            PENDING.clear();
            PathHeights.clear();
        }
    }

    private static void runUrgent(int x, int z) {
        try {
            query(x, z);
        } finally {
            URGENT_INFLIGHT.decrementAndGet();
        }
    }

    private static double queryAsync(int x, int z) {
        ensureLevel();
        long key = columnKey(x, z);
        double[] entry = CACHE.get(key);
        if (entry != null && isFresh(entry, System.currentTimeMillis())) {
            return entry[0];
        }
        if (budget > 0 && PENDING.size() < PENDING_LIMIT && PENDING.add(key)) {
            budget--;
            try {
                HEIGHT_POOL.execute(() -> query(x, z));
            } catch (RuntimeException error) {
                LOG.trace("lod height query rejected: {}", error.toString());
                PENDING.remove(key);
            }
        }
        return entry == null ? Double.NaN : entry[0];
    }

    private static void query(int x, int z) {
        long key = columnKey(x, z);
        double height = Double.NaN;
        long startNs = System.nanoTime();
        try {
            height = LodTerrain.surfaceHeightAt(x, z);
        } catch (RuntimeException | LinkageError error) {
            LOG.debug("lod surface height lookup failed at {} {}", x, z, error);
        }
        long queryMs = (System.nanoTime() - startNs) / NANOS_PER_MS;
        long doneMs = System.currentTimeMillis();
        CACHE.put(key, new double[] {height, doneMs});
        lastQueryDoneMs = doneMs;
        if (!Double.isNaN(height)) {
            lastAnswerMs = doneMs;
            probePaused = false;
        }
        if (QUERY_COUNT.incrementAndGet() % QUERY_LOG_INTERVAL == 0) {
            LOG.debug(
                    "lod column {} {} height={} took={}ms pending={} points={}",
                    x,
                    z,
                    String.format("%.1f", height),
                    queryMs,
                    PENDING.size(),
                    DhCompat.describeColumn(x, z));
        }
        PENDING.remove(key);
        if (CACHE.size() > CACHE_MAX_SIZE) {
            CACHE.clear();
        }
    }
}
