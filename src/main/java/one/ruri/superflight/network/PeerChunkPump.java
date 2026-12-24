package one.ruri.superflight.network;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.LevelResource;
import one.ruri.superflight.ModLog;
import org.slf4j.Logger;

/** Pumps queued peer chunk jobs, pushes loaded chunks, and checks region files on disk. */
final class PeerChunkPump {
    private static final Logger LOG = ModLog.forClass(PeerChunkPump.class);
    private static boolean pushProbed;

    private PeerChunkPump() {}

    static void pumpChunks(ServerPlayer player, PeerBridgeServer.PeerState state) {
        int budget = 8;
        ServerLevel level = player.level();

        while (budget-- > 0 && !state.chunks.isEmpty()) {
            int[] job = state.chunks.pollFirst();

            try {
                processChunkJob(player, level, state, job);
            } catch (RuntimeException error) {
                LOG.trace("peer chunk job failed for {}: {}", player.getName().getString(), error.toString());
                PeerBridgeServer.reply(player, job[3], job[0], 0, job[1], job[2], 0);
            }
        }
    }

    private static void processChunkJob(
            ServerPlayer player, ServerLevel level, PeerBridgeServer.PeerState state, int[] job) {
        int op = job[0];
        int chunkX = job[1];
        int chunkZ = job[2];
        int seq = job[3];
        int wait = job[4];
        long key = ChunkPos.pack(chunkX, chunkZ);
        if (op == 5) {
            ChunkPos pos = new ChunkPos(chunkX, chunkZ);
            level.getChunkSource().removeTicketWithRadius(TicketType.FORCED, pos, 0);
            state.forced.remove(key);
            PeerBridgeServer.reply(player, seq, op, 1, chunkX, chunkZ, 0);
        } else if (op == 6) {
            boolean ready = level.getChunkSource().hasChunk(chunkX, chunkZ);
            PeerBridgeServer.reply(player, seq, op, 1, chunkX, chunkZ, ready ? 1 : 0);
        } else if (op == 7) {
            boolean exists = chunkExistsOnDisk(level, chunkX, chunkZ);
            PeerBridgeServer.reply(player, seq, op, 1, chunkX, chunkZ, exists ? 1 : 0);
        } else if (level.getChunkSource().hasChunk(chunkX, chunkZ)) {
            if (op == 2) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                if (chunk != null) {
                    pushChunk(player, level, chunk);
                    if (!pushProbed) {
                        pushProbed = true;
                        LOG.debug(
                                "peer chunk push for {} chunk={},{}",
                                new Object[] {player.getName().getString(), chunkX, chunkZ});
                    }
                }
            }

            PeerBridgeServer.reply(player, seq, op, 1, chunkX, chunkZ, 0);
        } else {
            if (op == 4 && state.forced.add(key)) {
                ChunkPos pos = new ChunkPos(chunkX, chunkZ);
                level.getChunkSource().addTicketWithRadius(TicketType.FORCED, pos, 0);
            } else {
                PeerBridgeServer.ticket(level, chunkX, chunkZ);
            }

            if (wait < 200) {
                job[4] = wait + 1;
                state.chunks.addLast(job);
            }
        }
    }

    private static void pushChunk(ServerPlayer player, ServerLevel level, LevelChunk chunk) {
        try {
            player.connection.send(new ClientboundLevelChunkWithLightPacket(chunk, level.getLightEngine(), null, null));
        } catch (RuntimeException error) {
            LOG.debug("peer chunk push failed for {}: {}", player.getName().getString(), error.toString());
        }
    }

    private static boolean chunkExistsOnDisk(ServerLevel level, int chunkX, int chunkZ) {
        try {
            MinecraftServer server = level.getServer();
            Path root = server.getWorldPath(LevelResource.ROOT);
            String dimensionFolder = dimensionFolder(level.dimension().identifier());
            Path regionDir = dimensionFolder.isEmpty()
                    ? root.resolve("region")
                    : root.resolve(dimensionFolder).resolve("region");
            Path file = regionDir.resolve("r." + (chunkX >> 5) + "." + (chunkZ >> 5) + ".mca");
            if (!Files.exists(file)) {
                return false;
            }

            byte[] header = new byte[4096];

            try (RandomAccessFile raf = new RandomAccessFile(file.toFile(), "r")) {
                raf.readFully(header);
            }

            int index = (chunkX & 31) + (chunkZ & 31) * 32;
            int offset = index * 4;
            int sectorOffset =
                    (header[offset] & 255) << 16 | (header[offset + 1] & 255) << 8 | header[offset + 2] & 255;
            int sectorCount = header[offset + 3] & 255;
            return sectorOffset != 0 && sectorCount != 0;
        } catch (IOException | RuntimeException error) {
            LOG.trace("peer chunk disk check failed for chunk {},{}: {}", chunkX, chunkZ, error.toString());
            return false;
        }
    }

    private static String dimensionFolder(Identifier id) {
        if (id.equals(Level.OVERWORLD.identifier())) {
            return "";
        } else if (id.equals(Level.NETHER.identifier())) {
            return "DIM-1";
        } else {
            return id.equals(Level.END.identifier()) ? "DIM1" : "dimensions/" + id.getNamespace() + "/" + id.getPath();
        }
    }
}
