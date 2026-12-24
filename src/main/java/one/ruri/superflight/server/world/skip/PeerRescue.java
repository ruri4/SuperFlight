package one.ruri.superflight.server.world.skip;

import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.network.ContrailNetwork;
import org.slf4j.Logger;

final class PeerRescue {
    private static final Logger LOG = ModLog.forClass(PeerRescue.class);
    static final int OP = 15;

    private PeerRescue() {}

    static void request(ServerPlayer from, int seq, double x, double y, double z, int reason) {
        MinecraftServer server = from.level().getServer();
        UUID id = from.getUUID();
        if (server == null) {
            reject(from, seq);
            return;
        }

        try {
            SurfaceRescue.request(
                    server, id, from.level().dimension(), x, y, z, reason, landed -> reply(server, id, seq, landed));
        } catch (RuntimeException error) {
            LOG.debug(
                    "peer surface rescue request failed for {}: {}",
                    from.getName().getString(),
                    error.toString());
            reject(from, seq);
        }
    }

    static void reject(ServerPlayer player, int seq) {
        ContrailNetwork.sendPeerReply(player, seq, OP, 0, 0, 0, 0);
    }

    private static void reply(MinecraftServer server, UUID id, int seq, boolean landed) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player != null && !player.hasDisconnected()) {
            ContrailNetwork.sendPeerReply(player, seq, OP, landed ? 1 : 0, 0, 0, 0);
        }
    }
}
