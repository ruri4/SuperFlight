package one.ruri.superflight.client.world.skip;

import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/** Paces the view distance increase after a flight so a landing does not request every chunk at once. */
final class GroundViewRamp {
    static final int STEP_CHUNKS = 2;
    private static final int MIN_STEP_TICKS = 10;
    /** Slow terrain generation must not hold the view distance down indefinitely. */
    private static final int MAX_STEP_TICKS = 100;

    private boolean active;
    private int serverSetting;
    private int stepTicks;

    void start(int serverSetting) {
        if (!this.active) {
            this.active = true;
            this.serverSetting = serverSetting;
            this.stepTicks = 0;
        }
    }

    void cancel() {
        this.active = false;
    }

    boolean active() {
        return this.active;
    }

    /** A changed server setting means the server already resized itself. */
    boolean outdated(int serverSetting) {
        return this.serverSetting != serverSetting;
    }

    /** Counts one tick and returns true once the current radius has loaded or timed out. */
    boolean stepDue(ClientChunkCache chunks, ChunkPos center, int radius) {
        this.stepTicks++;
        if (this.stepTicks < MIN_STEP_TICKS || this.stepTicks < MAX_STEP_TICKS && !loaded(chunks, center, radius)) {
            return false;
        }

        this.stepTicks = 0;
        return true;
    }

    private static boolean loaded(ClientChunkCache chunks, ChunkPos center, int radius) {
        for (int x = center.x() - radius; x <= center.x() + radius; x++) {
            for (int z = center.z() - radius; z <= center.z() + radius; z++) {
                if (ChunkTrackingView.isInViewDistance(center.x(), center.z(), radius, x, z)
                        && chunks.getChunk(x, z, ChunkStatus.FULL, false) == null) {
                    return false;
                }
            }
        }

        return true;
    }
}
