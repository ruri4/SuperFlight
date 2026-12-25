package one.ruri.superflight.client.world.skip;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.flight.elytra.ElytraPhysics;

public final class LandingFlare {
    private static final double MIN_TRIGGER_DESCENT = 1.0;
    private static final double MIN_WINDOW = 6.0;
    private static final double WINDOW_TICKS = 10.0;
    private static final double MIN_ALLOWED_DESCENT = 0.3;
    private static final double DESCENT_DIVISOR = 5.0;

    private LandingFlare() {}

    public static Vec3 soften(LocalPlayer player, Vec3 next) {
        if (player == null || next.y >= -MIN_TRIGGER_DESCENT || !ElytraPhysics.wearingUnit(player)) {
            return next;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return next;
        }
        double surface = TerrainProbe.surfaceEstimate(player, mc, player.blockPosition());
        if (Double.isNaN(surface)) {
            return next;
        }
        double above = player.getY() - surface;
        if (above <= 0.0) {
            return next;
        }
        BlockPos surfaceBlock =
                new BlockPos(Mth.floor(player.getX()), (int) Math.floor(surface) - 1, Mth.floor(player.getZ()));
        if (!player.level().getFluidState(surfaceBlock).isEmpty()) {
            return next;
        }
        double descent = -next.y;
        double window = Math.max(MIN_WINDOW, descent * WINDOW_TICKS);
        if (above > window) {
            return next;
        }
        double allowed = Math.max(MIN_ALLOWED_DESCENT, Math.min(descent, above / DESCENT_DIVISOR));
        return new Vec3(next.x, -allowed, next.z);
    }
}
