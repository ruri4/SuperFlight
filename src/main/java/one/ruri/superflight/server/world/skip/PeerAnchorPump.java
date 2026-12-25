package one.ruri.superflight.server.world.skip;

import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.mixin.ServerMoveBookkeepingAccessor;
import one.ruri.superflight.network.ContrailNetwork;
import one.ruri.superflight.survival.guard.PassengerSync;
import org.slf4j.Logger;

/** Pumps peer anchor, resume, and landing surface probes and resets server move bookkeeping. */
final class PeerAnchorPump {
    private static final Logger LOG = ModLog.forClass(PeerAnchorPump.class);
    private static boolean anchorProbed;

    private PeerAnchorPump() {}

    static void pumpAnchor(ServerPlayer player, PeerState state) {
        if (state.anchorPending) {
            if (++state.anchorWait > 600) {
                state.anchorPending = false;
                ContrailNetwork.sendPeerReply(player, state.anchorSeq, 1, 0, 0, 0, 0);
            } else {
                ServerLevel level = player.level();
                int blockX = Mth.floor(state.ax);
                int blockZ = Mth.floor(state.az);
                int chunkX = blockX >> 4;
                int chunkZ = blockZ >> 4;
                LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                if (chunk == null) {
                    PeerTickets.request(level, chunkX, chunkZ);
                } else {
                    int seq = state.anchorSeq;

                    try {
                        int surface = sampleLandingSurface(chunk, blockX, blockZ);
                        state.anchorPending = false;
                        state.anchorWait = 0;
                        player.setPos(state.ax, state.ay, state.az);
                        player.setYRot(state.anchorYaw);
                        player.setXRot(state.anchorPitch);
                        player.setDeltaMovement(0.0, 0.0, 0.0);
                        player.fallDistance = 0.0F;
                        resetMoveBookkeeping(player, state.ax, state.ay, state.az);
                        level.getChunkSource().move(player);
                        PassengerSync.moveWithCarrier(
                                player,
                                level,
                                PassengerSync.snapshot(player),
                                state.ax,
                                state.ay,
                                state.az,
                                state.anchorYaw,
                                state.anchorPitch,
                                false);
                        ContrailNetwork.sendPeerReply(player, seq, 1, 1, surface, 0, 0);
                        if (!anchorProbed) {
                            anchorProbed = true;
                            LOG.debug("peer anchor applied for {} at {},{},{} surface={}", new Object[] {
                                player.getName().getString(),
                                Mth.floor(state.ax),
                                Mth.floor(state.ay),
                                Mth.floor(state.az),
                                surface
                            });
                        }
                    } catch (RuntimeException error) {
                        state.anchorPending = false;
                        ContrailNetwork.sendPeerReply(player, seq, 1, 0, 0, 0, 0);
                        LOG.debug(
                                "peer anchor failed for {}: {}",
                                player.getName().getString(),
                                error.toString());
                    }
                }
            }
        }
    }

    static void pumpResume(ServerPlayer player, PeerState state) {
        if (state.resumePending) {
            if (++state.resumeWait > 600) {
                state.resumePending = false;
                LOG.info(
                        "peer resume gave up for {} (destination chunk never loaded)",
                        player.getName().getString());
            } else {
                ServerLevel level = player.level();
                int chunkX = Mth.floor(state.rx) >> 4;
                int chunkZ = Mth.floor(state.rz) >> 4;
                if (level.getChunkSource().getChunkNow(chunkX, chunkZ) == null) {
                    PeerTickets.request(level, chunkX, chunkZ);
                } else {
                    state.resumePending = false;

                    try {
                        player.setDeltaMovement(0.0, 0.0, 0.0);
                        player.fallDistance = 0.0F;
                        List<Entity> resumePassengers = PassengerSync.snapshot(player);
                        player.connection.teleport(state.rx, state.ry, state.rz, state.resumeYaw, state.resumePitch);
                        PassengerSync.moveWithCarrier(
                                player,
                                level,
                                resumePassengers,
                                state.rx,
                                state.ry,
                                state.rz,
                                state.resumeYaw,
                                state.resumePitch,
                                true);
                        LOG.debug("peer resume teleport for {} to {},{},{}", new Object[] {
                            player.getName().getString(), Mth.floor(state.rx), Mth.floor(state.ry), Mth.floor(state.rz)
                        });
                    } catch (RuntimeException error) {
                        LOG.debug(
                                "peer resume failed for {}: {}",
                                player.getName().getString(),
                                error.toString());
                    }
                }
            }
        }
    }

    static void pumpSurfaces(ServerPlayer player, PeerState state) {
        int budget = 2;
        ServerLevel level = player.level();

        while (budget-- > 0 && !state.surfaces.isEmpty()) {
            int[] probe = state.surfaces.pollFirst();
            int blockX = probe[0];
            int blockZ = probe[1];
            int seq = probe[2];
            int wait = probe[3];
            int chunkX = blockX >> 4;
            int chunkZ = blockZ >> 4;
            LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
            if (chunk == null) {
                PeerTickets.request(level, chunkX, chunkZ);
                if (wait < 200) {
                    probe[3] = wait + 1;
                    state.surfaces.addLast(probe);
                }
            } else {
                int surface = sampleLandingSurface(chunk, blockX, blockZ);
                ContrailNetwork.sendPeerReply(player, seq, 8, surface == -2147483648 ? 0 : 1, blockX, blockZ, surface);
            }
        }
    }

    private static int sampleLandingSurface(LevelChunk chunk, int blockX, int blockZ) {
        int best = -2147483648;
        int minY = chunk.getMinY();

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int height = chunk.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, blockX + dx & 15, blockZ + dz & 15);
                if (height > minY && height > best) {
                    best = height;
                }
            }
        }

        return best;
    }

    private static void resetMoveBookkeeping(ServerPlayer serverPlayer, double x, double y, double z) {
        Object listener = serverPlayer.connection;
        if (listener != null) {
            if (listener instanceof ServerMoveBookkeepingAccessor accessor) {
                accessor.superflight$setFirstGoodX(x);
                accessor.superflight$setFirstGoodY(y);
                accessor.superflight$setFirstGoodZ(z);
                accessor.superflight$setLastGoodX(x);
                accessor.superflight$setLastGoodY(y);
                accessor.superflight$setLastGoodZ(z);
            } else {
                resetMoveField(listener, x, "firstGoodX", "firstGoodX");
                resetMoveField(listener, y, "firstGoodY", "firstGoodY");
                resetMoveField(listener, z, "firstGoodZ", "firstGoodZ");
                resetMoveField(listener, x, "lastGoodX", "lastGoodX");
                resetMoveField(listener, y, "lastGoodY", "lastGoodY");
                resetMoveField(listener, z, "lastGoodZ", "lastGoodZ");
            }
        }
    }

    private static void resetMoveField(Object target, double value, String srg, String official) {
        for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
            for (String name : new String[] {srg, official}) {
                try {
                    Field field = type.getDeclaredField(name);
                    field.setAccessible(true);
                    field.setDouble(target, value);
                    return;
                } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                    LOG.trace("move bookkeeping field {} not found on {}: {}", name, type.getName(), error.toString());
                }
            }
        }
    }
}
