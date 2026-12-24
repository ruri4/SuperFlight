package one.ruri.superflight.server.world.skip;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import one.ruri.superflight.ModLog;
import org.slf4j.Logger;

final class PeerTickets {
    private static final Logger LOG = ModLog.forClass(PeerTickets.class);

    private PeerTickets() {}

    static void request(ServerLevel level, int chunkX, int chunkZ) {
        try {
            if (level.getChunkSource().hasChunk(chunkX, chunkZ)) {
                return;
            }

            ChunkPos pos = new ChunkPos(chunkX, chunkZ);
            level.getChunkSource().addTicketWithRadius(TicketType.UNKNOWN, pos, 0);
        } catch (RuntimeException error) {
            LOG.debug("peer chunk ticket failed for chunk {},{}: {}", chunkX, chunkZ, error.toString());
        }
    }

    static void releaseForced(ServerLevel level, PeerState state) {
        if (state == null || state.forced.isEmpty() || level == null) {
            return;
        }

        for (long key : state.forced) {
            try {
                ChunkPos pos = ChunkPos.unpack(key);
                level.getChunkSource().removeTicketWithRadius(TicketType.FORCED, pos, 0);
            } catch (RuntimeException error) {
                LOG.debug("peer forced ticket release failed: {}", error.toString());
            }
        }

        state.forced.clear();
    }
}
