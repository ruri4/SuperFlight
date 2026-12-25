package one.ruri.superflight.client.world.skip;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.flight.elytra.ElytraFlightControl;
import org.slf4j.Logger;

final class RoofCatch {
    private static final Logger LOG = ModLog.forClass(RoofCatch.class);
    private static final int GRACE_TICKS = 240;
    private static final double ARM_OFFSET = 2.0;
    private static final double CATCH_BELOW_OFFSET = 1.5;
    private static final double CATCH_MIN_FALL_SPEED = -4.0;
    private static final double LAND_OFFSET = 1.2;
    private static int roofFloorGrace;

    private RoofCatch() {}

    static boolean tick(LocalPlayer player, Minecraft mc) {
        if (!SkipState.positionHeld()) {
            roofFloorGrace = 0;
            return false;
        }

        if (!TerrainProbe.isNether(mc)) {
            return false;
        }

        double roofFloor = NetherProbe.roofFloor(mc);
        if (player.getY() >= roofFloor + ARM_OFFSET) {
            roofFloorGrace = GRACE_TICKS;
        } else if (roofFloorGrace > 0) {
            roofFloorGrace--;
        }

        if (roofFloorGrace <= 0
                || player.getY() >= roofFloor - CATCH_BELOW_OFFSET
                || player.getDeltaMovement().y >= CATCH_MIN_FALL_SPEED) {
            return false;
        }

        double from = player.getY();
        player.setPos(player.getX(), roofFloor + LAND_OFFSET, player.getZ());
        player.setDeltaMovement(0.0, 0.0, 0.0);
        player.fallDistance = 0.0F;
        ElytraFlightControl.endFlight(player, "roof floor");
        roofFloorGrace = 0;
        if (ElytraFlightControl.hoverAvailable() && !player.isSpectator()) {
            ElytraFlightControl.requestHover();
        }

        LOG.debug("chunk skip: caught the aircraft on the nether roof floor from y={}", String.format("%.1f", from));
        SkipState.enter(SkipPhase.COASTING, "nether roof");
        return true;
    }

    static void reset() {
        roofFloorGrace = 0;
    }
}
