package one.ruri.superflight.survival;

import one.ruri.superflight.item.MachDriveItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class HoverMiningServer {
    private static final float AIRBORNE_PENALTY = 5.0F;

    private HoverMiningServer() {}

    public static float adjustBreakSpeed(Player player, float speed) {
        if (player instanceof ServerPlayer serverPlayer && !player.onGround() && MachDriveItem.isWorn(player)) {
            SurvivalReports.Report report = SurvivalReports.get(serverPlayer);
            if (report != null && report.hover()) {
                return speed * AIRBORNE_PENALTY;
            }
        }

        return speed;
    }
}
