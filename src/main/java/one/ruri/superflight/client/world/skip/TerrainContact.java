package one.ruri.superflight.client.world.skip;

import java.util.Arrays;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.world.bridge.ServerBridge;
import one.ruri.superflight.client.world.lod.LodTerrain;
import one.ruri.superflight.config.client.ChunkSkipSettings;
import one.ruri.superflight.server.world.skip.PathHeights;
import one.ruri.superflight.server.world.skip.SurfaceRescue;
import org.slf4j.Logger;

final class TerrainContact {
    private static final Logger LOG = ModLog.forClass(TerrainContact.class);
    private static final double MIN_PREFETCH_SPEED = 1.0;
    private static final int LOD_SAMPLES_PER_TICK = 12;
    private static final int PATH_REQUEST_LIMIT = 6;
    private static final double HULL_EYE_OFFSET = 1.0;
    private static final double SCAN_HORIZON_TICKS = 2.0;
    private static final double LOD_CONTACT_MARGIN = 12.0;
    private static final double NETHER_ROOF_MARGIN = 2.0;
    private static final int SCAN_LOG_INTERVAL = 10;
    private static final int MISS_QUERYING = 0;
    private static final int MISS_NO_DATA = 1;
    private static final int MISS_UNKNOWN = 2;

    private TerrainContact() {}

    static void tick(LocalPlayer player, Minecraft mc, ServerBridge bridge) {
        if (player == null || mc == null || mc.level == null || bridge == null) {
            return;
        }
        if (!SkipState.skipping() || !player.isFallFlying() || !lodCollisionEnabled()) {
            return;
        }
        Vec3 motion = player.getDeltaMovement();
        boolean muted = LodHeights.probeMuted();
        if (muted) {
            LodHeights.retryProbe();
        }
        if (motion.length() > MIN_PREFETCH_SPEED && !muted) {
            requestHeightsAhead(player, mc, bridge, motion);
        }
        if (!muted) {
            LodRay.cast(player);
        }
        if (checkHull(player, mc, bridge) || checkRay(player, bridge) || checkNextTick(player, mc, bridge, motion)) {
            return;
        }
        scanPath(player, mc, bridge, motion);
    }

    private static boolean lodCollisionEnabled() {
        return ChunkSkipSettings.SKIP_SMART_LOD_PROBE.get() && LodTerrain.isInstalled();
    }

    private static void requestHeightsAhead(LocalPlayer player, Minecraft mc, ServerBridge bridge, Vec3 motion) {
        LodHeights.requestUrgent(Mth.floor(player.getX()), Mth.floor(player.getZ()));
        LodHeights.requestUrgent(Mth.floor(player.getX() + motion.x), Mth.floor(player.getZ() + motion.z));
        boolean sweep = bridge.canPathHeights() && !isJjtOverworldClient(mc);
        int[] pathX = sweep ? new int[PATH_REQUEST_LIMIT] : null;
        int[] pathZ = sweep ? new int[PATH_REQUEST_LIMIT] : null;
        int pathCount = 0;
        for (int i = 1; i <= LOD_SAMPLES_PER_TICK; i++) {
            double t = 1.0 + SCAN_HORIZON_TICKS * i / LOD_SAMPLES_PER_TICK;
            int pfX = Mth.floor(player.getX() + motion.x * t);
            int pfZ = Mth.floor(player.getZ() + motion.z * t);
            LodHeights.requestUrgent(pfX, pfZ);
            if (pathX != null && pathCount < PATH_REQUEST_LIMIT && PathHeights.get(pfX, pfZ) == Integer.MIN_VALUE) {
                pathX[pathCount] = pfX;
                pathZ[pathCount] = pfZ;
                pathCount++;
            }
        }
        if (pathX != null && pathCount > 0) {
            bridge.requestPathHeights(player, Arrays.copyOf(pathX, pathCount), Arrays.copyOf(pathZ, pathCount));
        }
    }

    private static boolean checkHull(LocalPlayer player, Minecraft mc, ServerBridge bridge) {
        BlockPos hullColumn = player.blockPosition();
        double hullSurface = LodHeights.coarse(player, mc, hullColumn);
        if (!Double.isNaN(hullSurface) && player.getY() + HULL_EYE_OFFSET < hullSurface) {
            startRescue(player, bridge, hullColumn.getX(), hullColumn.getZ());
            return true;
        }
        return false;
    }

    private static boolean checkRay(LocalPlayer player, ServerBridge bridge) {
        if (!LodRay.contact(player)) {
            return false;
        }
        BlockPos hit = LodRay.takeHit();
        if (hit == null) {
            return false;
        }
        startRescue(player, bridge, hit.getX(), hit.getZ());
        return true;
    }

    private static boolean checkNextTick(LocalPlayer player, Minecraft mc, ServerBridge bridge, Vec3 motion) {
        int bx = Mth.floor(player.getX() + motion.x);
        int bz = Mth.floor(player.getZ() + motion.z);
        boolean chunkUsable = TerrainProbe.chunkUsable(mc, bx >> 4, bz >> 4);
        double surface = chunkUsable ? TerrainProbe.columnSurface(mc, new BlockPos(bx, 0, bz)) : Double.NaN;
        int serverHeight = PathHeights.get(bx, bz);
        if (Double.isNaN(surface) && serverHeight != Integer.MIN_VALUE) {
            surface = serverHeight;
        }
        if (Double.isNaN(surface) && !chunkUsable) {
            surface = LodHeights.cached(bx, bz);
        }
        surface = dropNetherRoof(mc, surface);
        if (!Double.isNaN(surface) && player.getY() + motion.y * SCAN_HORIZON_TICKS <= surface + LOD_CONTACT_MARGIN) {
            startRescue(player, bridge, bx, bz);
            return true;
        }
        return false;
    }

    private static void scanPath(LocalPlayer player, Minecraft mc, ServerBridge bridge, Vec3 motion) {
        int known = 0;
        int[] misses = new int[3];
        double minGap = Double.MAX_VALUE;
        for (int i = 1; i <= LOD_SAMPLES_PER_TICK; i++) {
            double t = SCAN_HORIZON_TICKS * i / LOD_SAMPLES_PER_TICK;
            double py = player.getY() + motion.y * t;
            int bx = Mth.floor(player.getX() + motion.x * t);
            int bz = Mth.floor(player.getZ() + motion.z * t);
            double surface;
            if (TerrainProbe.chunkUsable(mc, bx >> 4, bz >> 4)) {
                surface = TerrainProbe.columnSurface(mc, new BlockPos(bx, 0, bz));
                if (Double.isNaN(surface)) {
                    continue;
                }
            } else {
                int serverHeight = PathHeights.get(bx, bz);
                surface = serverHeight != Integer.MIN_VALUE ? serverHeight : LodHeights.cached(bx, bz);
                if (serverHeight == Integer.MIN_VALUE && Double.isNaN(surface)) {
                    recordMiss(misses, bx, bz);
                }
            }
            surface = dropNetherRoof(mc, surface);
            if (Double.isNaN(surface)) {
                continue;
            }
            known++;
            double gap = py - surface;
            if (gap < minGap) {
                minGap = gap;
            }
            if (!(py > surface + LOD_CONTACT_MARGIN)) {
                startRescue(player, bridge, bx, bz);
                return;
            }
        }
        if (player.tickCount % SCAN_LOG_INTERVAL == 0) {
            LOG.debug(
                    "seg scan known={}/{} querying={} noData={} unknown={} minGap={} y={} vy={} spd={}",
                    known,
                    LOD_SAMPLES_PER_TICK,
                    misses[MISS_QUERYING],
                    misses[MISS_NO_DATA],
                    misses[MISS_UNKNOWN],
                    minGap == Double.MAX_VALUE ? "none" : String.format("%.1f", minGap),
                    String.format("%.1f", player.getY()),
                    String.format("%.2f", motion.y),
                    String.format("%.1f", motion.length()));
        }
    }

    private static void recordMiss(int[] misses, int bx, int bz) {
        String evidence = LodHeights.evidence(bx, bz);
        if ("q".equals(evidence)) {
            misses[MISS_QUERYING]++;
        } else if ("nd".equals(evidence)) {
            misses[MISS_NO_DATA]++;
        } else {
            misses[MISS_UNKNOWN]++;
        }
    }

    private static double dropNetherRoof(Minecraft mc, double surface) {
        if (TerrainProbe.isNether(mc) && !Double.isNaN(surface) && surface >= mc.level.getMaxY() - NETHER_ROOF_MARGIN) {
            return Double.NaN;
        }
        return surface;
    }

    private static void startRescue(LocalPlayer player, ServerBridge bridge, int bx, int bz) {
        SurfaceTeleport.begin(player, bridge, bx + 0.5, bz + 0.5, SurfaceRescue.REASON_SURFACE);
    }

    private static boolean isJjtOverworldClient(Minecraft mc) {
        try {
            return FabricLoader.getInstance().isModLoaded("jjthunder_to_the_max")
                    && mc != null
                    && mc.level != null
                    && mc.level.dimension() == Level.OVERWORLD;
        } catch (RuntimeException error) {
            LOG.trace("jjthunder check failed: {}", error.toString());
            return false;
        }
    }
}
