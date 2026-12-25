package one.ruri.superflight.survival.guard;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import one.ruri.superflight.item.MachDriveItem;

public final class ServerAbilitiesGuard {
    private ServerAbilitiesGuard() {}

    public static void onServerTick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.isSpectator() && MachDriveItem.isWorn(player)) {
                if (player.getAbilities().flying) {
                    player.getAbilities().flying = false;
                    player.onUpdateAbilities();
                }
            }
        }
    }
}
