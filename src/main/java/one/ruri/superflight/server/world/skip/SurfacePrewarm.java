package one.ruri.superflight.server.world.skip;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import one.ruri.superflight.ModLog;
import org.slf4j.Logger;

final class SurfacePrewarm {
    private static final Logger LOG = ModLog.forClass(SurfacePrewarm.class);
    private static final long EXPIRY_TICKS = 100L;
    private static final Map<UUID, Prewarm> PREWARMS = new HashMap<>();

    private SurfacePrewarm() {}

    static void request(MinecraftServer server, UUID id, ResourceKey<Level> dimension, double x, double z, long now) {
        if (server != null && id != null && dimension != null) {
            ChunkPos pos = new ChunkPos((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4);
            Prewarm old = PREWARMS.get(id);
            if (old != null && old.dimension.equals(dimension) && old.pos.equals(pos)) {
                old.refreshedAt = now;
            } else {
                if (old != null) {
                    release(server, old);
                }

                Prewarm p = new Prewarm(dimension, pos, now);
                PREWARMS.put(id, p);

                try {
                    ServerLevel level = server.getLevel(dimension);
                    if (level != null) {
                        level.getChunkSource().addTicketWithRadius(TicketType.UNKNOWN, pos, 1);
                        LOG.debug("surface tp: prewarm column {} {}", pos.x() << 4, pos.z() << 4);
                    }
                } catch (RuntimeException error) {
                    LOG.debug(
                            "surface tp: prewarm ticket failed for dimension {}: {}",
                            dimension.identifier(),
                            error.toString());
                }
            }
        }
    }

    private static void release(MinecraftServer server, Prewarm p) {
        if (server != null && p != null) {
            try {
                ServerLevel level = server.getLevel(p.dimension);
                if (level != null) {
                    level.getChunkSource().removeTicketWithRadius(TicketType.UNKNOWN, p.pos, 1);
                }
            } catch (RuntimeException error) {
                LOG.debug("surface tp: prewarm ticket release failed: {}", error.toString());
            }
        }
    }

    static void drop(MinecraftServer server, UUID id) {
        Prewarm p = PREWARMS.remove(id);
        if (p != null) {
            release(server, p);
        }
    }

    static void expire(MinecraftServer server, long now) {
        if (PREWARMS.isEmpty()) {
            return;
        }

        Iterator<Entry<UUID, Prewarm>> pi = PREWARMS.entrySet().iterator();
        while (pi.hasNext()) {
            Prewarm p = pi.next().getValue();
            if (now - p.refreshedAt > EXPIRY_TICKS) {
                release(server, p);
                pi.remove();
            }
        }
    }

    static void clear() {
        PREWARMS.clear();
    }

    private static final class Prewarm {
        final ResourceKey<Level> dimension;
        final ChunkPos pos;
        long refreshedAt;

        Prewarm(ResourceKey<Level> dimension, ChunkPos pos, long refreshedAt) {
            this.dimension = dimension;
            this.pos = pos;
            this.refreshedAt = refreshedAt;
        }
    }
}
