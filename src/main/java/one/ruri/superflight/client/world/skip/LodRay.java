package one.ruri.superflight.client.world.skip;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.world.lod.LodTerrain;
import org.slf4j.Logger;

final class LodRay {
    private static final Logger LOG = ModLog.forClass(LodRay.class);
    private static final double MIN_CAST_SPEED = 0.05;
    private static final double EYE_OFFSET_Y = 1.0;
    private static final double MIN_RAY_DISTANCE = 64.0;
    private static final double MAX_RAY_DISTANCE = 512.0;
    private static final double BASE_RAY_DISTANCE = 48.0;
    private static final double RAY_SPEED_SCALE = 3.0;
    private static final int RAY_LOG_INTERVAL = 10;
    private static final long NANOS_PER_MS = 1_000_000L;
    private static final long HIT_TTL_MS = 800L;
    private static final double MIN_CONTACT_MARGIN = 8.0;
    private static final double CONTACT_MARGIN_SPEED_SCALE = 1.2;
    private static final double CONTACT_PAST_SPEED_SCALE = 2.0;
    private static final double MIN_CONTACT_REACH = 10.0;
    private static final double CONTACT_REACH_OFFSET = 6.0;

    private static final AtomicInteger RAY_COUNT = new AtomicInteger();

    private static volatile double hitX = Double.NaN;
    private static volatile double hitY = Double.NaN;
    private static volatile double hitZ = Double.NaN;
    private static volatile double hitDist = Double.NaN;
    private static volatile double castX = Double.NaN;
    private static volatile double castY = Double.NaN;
    private static volatile double castZ = Double.NaN;
    private static volatile long hitAtMs;
    private static volatile boolean pending;

    private LodRay() {}

    static void cast(LocalPlayer player) {
        if (pending) {
            return;
        }
        Vec3 motion = player.getDeltaMovement();
        double speed = motion.length();
        if (speed < MIN_CAST_SPEED || Double.isNaN(speed)) {
            return;
        }
        double eyeX = player.getX();
        double eyeY = player.getY() + EYE_OFFSET_Y;
        double eyeZ = player.getZ();
        Vec3 origin = new Vec3(eyeX, eyeY, eyeZ);
        Vec3 direction = new Vec3(motion.x / speed, motion.y / speed, motion.z / speed);
        int maxDistance = (int)
                Math.max(MIN_RAY_DISTANCE, Math.min(MAX_RAY_DISTANCE, BASE_RAY_DISTANCE + speed * RAY_SPEED_SCALE));
        castX = eyeX;
        castY = eyeY;
        castZ = eyeZ;
        pending = true;
        LodHeights.HEIGHT_POOL.execute(() -> runCast(origin, direction, speed, maxDistance));
    }

    static boolean contact(LocalPlayer player) {
        if (Double.isNaN(hitX) || System.currentTimeMillis() - hitAtMs > HIT_TTL_MS) {
            return false;
        }
        double speed = player.getDeltaMovement().length();
        double dxCast = player.getX() - castX;
        double dyCast = player.getY() + EYE_OFFSET_Y - castY;
        double dzCast = player.getZ() - castZ;
        double travelled = Math.sqrt(dxCast * dxCast + dyCast * dyCast + dzCast * dzCast);
        double remaining = hitDist - travelled;
        double margin = Math.max(MIN_CONTACT_MARGIN, speed * CONTACT_MARGIN_SPEED_SCALE + MIN_CONTACT_MARGIN);
        if (remaining <= margin && remaining > -speed * CONTACT_PAST_SPEED_SCALE) {
            return true;
        }
        double dx = player.getX() - hitX;
        double dy = player.getY() - hitY;
        double dz = player.getZ() - hitZ;
        double reach = Math.max(MIN_CONTACT_REACH, speed + CONTACT_REACH_OFFSET);
        return dx * dx + dy * dy + dz * dz <= reach * reach;
    }

    static BlockPos takeHit() {
        double x = hitX;
        if (Double.isNaN(x)) {
            return null;
        }
        int bx = Mth.floor(x);
        int by = Mth.floor(hitY);
        int bz = Mth.floor(hitZ);
        hitX = Double.NaN;
        return new BlockPos(bx, by, bz);
    }

    private static void runCast(Vec3 origin, Vec3 direction, double speed, int maxDistance) {
        try {
            long startNs = System.nanoTime();
            Vec3 hit = LodTerrain.raycast(Minecraft.getInstance(), origin, direction, maxDistance);
            if (RAY_COUNT.incrementAndGet() % RAY_LOG_INTERVAL == 0) {
                LOG.debug(
                        "lod ray speed={} maxD={} hit={} took={}ms",
                        String.format("%.1f", speed),
                        maxDistance,
                        hit == null ? "null" : String.format("%.1f,%.1f,%.1f", hit.x, hit.y, hit.z),
                        (System.nanoTime() - startNs) / NANOS_PER_MS);
            }
            if (hit != null) {
                hitY = hit.y;
                hitZ = hit.z;
                hitDist = hit.distanceTo(origin);
                hitAtMs = System.currentTimeMillis();
                hitX = hit.x;
            }
        } catch (RuntimeException | LinkageError error) {
            LOG.debug("lod ray probe failed: {}", error.toString());
        } finally {
            pending = false;
        }
    }
}
