package one.ruri.superflight.server.world.skip;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;

public final class PilotViewDistanceServer {
    private static final Map<ServerPlayer, Integer> ORIGINAL_REQUEST =
            Collections.synchronizedMap(new IdentityHashMap<>());

    private PilotViewDistanceServer() {}

    public static void set(ServerPlayer player, int radius) {
        if (player != null) {
            if (player.level().getChunkSource().chunkMap instanceof PilotChunkTrackingInvoker invoker
                    && player instanceof PilotServerPlayerAccess access) {
                invoker.superflight$updatePlayerStatus(player, false);
                if (radius <= 0) {
                    PilotChunkRadius.clear(player);
                    Integer previous = ORIGINAL_REQUEST.remove(player);
                    if (previous != null) {
                        access.superflight$setRequestedViewDistance(previous);
                    }
                } else {
                    if (!ORIGINAL_REQUEST.containsKey(player)) {
                        ORIGINAL_REQUEST.put(player, access.superflight$getRequestedViewDistance());
                    }

                    PilotChunkRadius.set(player, radius);
                    access.superflight$setRequestedViewDistance(radius);
                }

                invoker.superflight$updatePlayerStatus(player, true);
            }
        }
    }
}
