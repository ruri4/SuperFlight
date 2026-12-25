package one.ruri.superflight.client.world.skip;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import one.ruri.superflight.client.flight.elytra.ElytraPhysics;

final class TerrainLoad {
    private static final int GRACE_TICKS = 40;
    private static final int MAX_PENDING_TICKS = 1200;
    private static final double ABANDON_HORIZONTAL_SPEED = 4.0;
    private static boolean pending;
    private static int pendingTicks;
    private static int grace;

    private TerrainLoad() {}

    static void expect() {
        pending = true;
        pendingTicks = 0;
        grace = GRACE_TICKS;
    }

    static void tick(LocalPlayer player, Minecraft mc) {
        if (pending) {
            updatePending(player, mc);
        }

        if (grace > 0) {
            grace--;
        }
    }

    private static void updatePending(LocalPlayer player, Minecraft mc) {
        BlockPos feet = player.blockPosition();
        if (TerrainProbe.underFootReady(mc, feet)) {
            pending = false;
            pendingTicks = 0;
            return;
        }

        if (player.isFallFlying()
                && !SkipState.is(SkipPhase.TELEPORTING)
                && player.getDeltaMovement().horizontalDistance() > ABANDON_HORIZONTAL_SPEED) {
            pending = false;
            pendingTicks = 0;
            return;
        }

        if (++pendingTicks > MAX_PENDING_TICKS) {
            pending = false;
            pendingTicks = 0;
        }
    }

    static boolean expected() {
        return pending || grace > 0;
    }

    static boolean wanted(LocalPlayer player) {
        if (SkipState.is(SkipPhase.TELEPORTING) || expected()) {
            return true;
        }

        return player != null && player.onGround() || ElytraPhysics.isHoverActive();
    }

    static void reset() {
        pending = false;
        pendingTicks = 0;
        grace = 0;
    }
}
