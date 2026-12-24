package one.ruri.superflight.client.world.skip;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

final class ViewCenter {
    private static final int ALIGN_TICKS = 40;

    private static int alignTicks;
    private static boolean wasHeld;

    private ViewCenter() {}

    static void follow(Minecraft mc, LocalPlayer player) {
        align(mc, player);
        alignTicks = ALIGN_TICKS;
    }

    static void tickRelease(Minecraft mc, LocalPlayer player) {
        boolean held = SkipState.positionHeld();
        if (wasHeld && !held) {
            align(mc, player);
            alignTicks = Math.max(alignTicks, ALIGN_TICKS);
        }
        wasHeld = held;
    }

    static void tick(Minecraft mc, LocalPlayer player) {
        if (mc == null || mc.level == null || player == null) {
            return;
        }
        boolean held = SkipState.positionHeld();
        if (held && TerrainLoad.expected()) {
            align(mc, player);
            alignTicks = 0;
            return;
        }
        if (!held && alignTicks > 0) {
            alignTicks--;
            align(mc, player);
        }
    }

    static void clear() {
        alignTicks = 0;
    }

    static void reset() {
        alignTicks = 0;
        wasHeld = false;
    }

    private static void align(Minecraft mc, LocalPlayer player) {
        if (mc == null || mc.level == null || player == null) {
            return;
        }
        mc.level
                .getChunkSource()
                .updateViewCenter(
                        player.blockPosition().getX() >> 4,
                        player.blockPosition().getZ() >> 4);
    }
}
