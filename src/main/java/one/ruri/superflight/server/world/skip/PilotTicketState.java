package one.ruri.superflight.server.world.skip;

import java.util.Set;
import net.minecraft.world.level.ChunkPos;

public final class PilotTicketState {
    public final Set<ChunkPos> chunks;
    public final ChunkPos tickChunk;
    public int tickLevel;

    public PilotTicketState(Set<ChunkPos> chunks, ChunkPos tickChunk, int tickLevel) {
        this.chunks = chunks;
        this.tickChunk = tickChunk;
        this.tickLevel = tickLevel;
    }
}
