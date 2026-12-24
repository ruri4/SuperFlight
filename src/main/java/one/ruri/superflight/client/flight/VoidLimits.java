package one.ruri.superflight.client.flight;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.config.client.ChunkSkipSettings;

public final class VoidLimits {
    private static final double DEFAULT_OFFSET = 1.0;

    private VoidLimits() {}

    public static double catchLine(Minecraft mc) {
        double bottom = mc != null && mc.level != null ? mc.level.getMinY() : -64.0;
        double offset = ChunkSkipSettings.VOID_FLOOR_OFFSET.get();
        return bottom + Math.max(0.0, offset);
    }

    public static boolean voidFall(LocalPlayer player, Minecraft mc) {
        return player != null && player.getY() <= catchLine(mc);
    }

    public static boolean atOrBelowBottom(LocalPlayer player, Minecraft mc) {
        return voidFall(player, mc);
    }
}
