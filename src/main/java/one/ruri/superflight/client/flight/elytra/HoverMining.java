package one.ruri.superflight.client.flight.elytra;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import one.ruri.superflight.item.MachDriveItem;

public final class HoverMining {
    private static final float AIRBORNE_PENALTY = 5.0F;

    public static float adjustBreakSpeed(Player player, float speed) {
        if (player instanceof LocalPlayer local
                && !local.onGround()
                && MachDriveItem.isWorn(local)
                && ElytraPhysics.isHovering(local)) {
            return speed * AIRBORNE_PENALTY;
        }

        return speed;
    }
}
