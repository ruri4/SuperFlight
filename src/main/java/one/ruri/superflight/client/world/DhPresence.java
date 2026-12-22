package one.ruri.superflight.client.world;

import net.fabricmc.loader.api.FabricLoader;

public final class DhPresence {
    private DhPresence() {}

    public static boolean isInstalled() {
        try {
            return FabricLoader.getInstance().isModLoaded("distanthorizons");
        } catch (Throwable t) {
            return false;
        }
    }
}
