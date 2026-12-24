package one.ruri.superflight.server.world.skip;

import net.minecraft.server.level.ServerPlayer;

public interface PilotChunkTrackingInvoker {
    void superflight$updatePlayerStatus(ServerPlayer player, boolean added);
}
