package one.ruri.superflight.client.world.lod;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Distant terrain from the installed LOD mods. Distant Horizons answers first, Voxy covers whatever it does not know. */
public final class LodTerrain {
    private LodTerrain() {}

    public static boolean isInstalled() {
        return DhPresence.isInstalled() || VoxyCompat.isInstalled();
    }

    public static boolean isAvailable() {
        return DhCompat.isAvailable() || VoxyCompat.isAvailable();
    }

    /** Returns the first terrain hit, or null. Call it from a worker thread. */
    public static Vec3 raycast(Minecraft mc, Vec3 eye, Vec3 direction, double maxDistance) {
        Vec3 hit = DhCompat.raycast(mc, eye, direction, maxDistance);
        return hit != null ? hit : VoxyCompat.raycast(mc.level, eye, direction, maxDistance);
    }

    /** Returns NaN when the height is unknown or still being looked up. */
    public static double surfaceHeightAt(int x, int z) {
        double height = DhCompat.lodSurfaceHeightAt(x, z);
        return Double.isNaN(height) ? VoxyCompat.surfaceHeightAt(x, z) : height;
    }
}
