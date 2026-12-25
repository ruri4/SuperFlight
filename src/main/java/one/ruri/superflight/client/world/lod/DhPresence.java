package one.ruri.superflight.client.world.lod;

import net.fabricmc.loader.api.FabricLoader;

public final class DhPresence {
    private DhPresence() {}

    public static boolean isInstalled() {
        try {
            return FabricLoader.getInstance().isModLoaded("distanthorizons");
        } catch (RuntimeException error) {
            // A failed mod lookup is treated as the optional mod being absent.
            return false;
        }
    }
}
