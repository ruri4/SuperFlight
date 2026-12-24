package one.ruri.superflight.network;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheRadiusPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.survival.BodyGuard;
import one.ruri.superflight.survival.MachCoreData;
import one.ruri.superflight.survival.PathSurfaceProbe;
import one.ruri.superflight.survival.SurfaceRescue;
import one.ruri.superflight.survival.SurvivalConfig;
import org.slf4j.Logger;

public final class PeerBridgeServer {
    private static final Logger LOG = ModLog.forClass(PeerBridgeServer.class);
    private static final int MAX_CHUNK_QUEUE = 256;
    private static final int MAX_SURFACE_QUEUE = 16;
    private static final int CHUNK_BUDGET_PER_TICK = 8;
    private static final int SURFACE_BUDGET_PER_TICK = 2;
    private static final int JOB_TIMEOUT_TICKS = 200;
    private static final int ANCHOR_TIMEOUT_TICKS = 600;
    private static final int MAX_CHUNK_COORD = 2000000;
    private static final Map<UUID, PeerBridgeServer.PeerState> PEERS = new HashMap<>();
    private static volatile long lastTickEndNs;
    private static volatile long lastTickMs;

    private PeerBridgeServer() {}

    public static void onServerTick(MinecraftServer server) {
        if (server != null) {
            long now = System.nanoTime();
            if (lastTickEndNs != 0L) {
                lastTickMs = Math.min((now - lastTickEndNs) / 1000000L, 5000L);
            } else {
                lastTickMs = 0L;
            }

            lastTickEndNs = now;
            if (!SurvivalConfig.peerChunkSkip()) {
                if (!PEERS.isEmpty()) {
                    PEERS.clear();
                }
            } else if (!PEERS.isEmpty()) {
                for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                    PeerBridgeServer.PeerState state = PEERS.get(player.getUUID());
                    if (state != null) {
                        if (!player.hasDisconnected() && !player.isRemoved()) {
                            try {
                                PeerAnchorPump.pumpResume(player, state);
                                PeerAnchorPump.pumpAnchor(player, state);
                                PeerChunkPump.pumpChunks(player, state);
                                PeerAnchorPump.pumpSurfaces(player, state);
                            } catch (RuntimeException error) {
                                LOG.debug(
                                        "peer pump failed for {}: {}",
                                        player.getName().getString(),
                                        error.toString());
                            }
                        } else {
                            PEERS.remove(player.getUUID());
                        }
                    }
                }
            }
        }
    }

    public static int worldIdentity(MinecraftServer server) {
        if (server == null) {
            return 0;
        }

        String name = server.getWorldData().getLevelName();
        long seed = 0L;

        try {
            if (server.overworld() != null) {
                seed = server.overworld().getSeed();
            }
        } catch (RuntimeException error) {
            LOG.debug("peer world identity seed lookup failed: {}", error.toString());
        }

        return 31 * name.hashCode() + Long.hashCode(seed);
    }

    public static void onLogin(ServerPlayer player) {
        if (player != null) {
            ContrailNetwork.sendPeerHello(
                    player,
                    SurvivalConfig.peerChunkSkip(),
                    worldIdentity(player.level().getServer()));
        }
    }

    public static void onLogout(ServerPlayer player) {
        if (player != null) {
            releaseForced(player.level(), PEERS.remove(player.getUUID()));
        }
    }

    public static void handlePathHeights(ServerPlayer from, int[] xs, int[] zs) {
        if (from != null && !from.hasDisconnected() && xs != null && zs != null && xs.length != 0) {
            if (SurvivalConfig.peerChunkSkip() && MachCoreData.hasCore(from)) {
                int count = Math.min(Math.min(xs.length, zs.length), 12);
                int[] hx = Arrays.copyOf(xs, count);
                int[] hz = Arrays.copyOf(zs, count);
                int[] hs = new int[count];
                ServerLevel level = from.level();

                for (int i = 0; i < count; i++) {
                    hs[i] = PathSurfaceProbe.surfaceAt(level, hx[i], hz[i]);
                }

                ContrailNetwork.sendPathHeights(from, hx, hz, hs);
            }
        }
    }

    public static void handleRequest(
            ServerPlayer from, int seq, int op, double x, double y, double z, float yaw, float pitch, int a, int b) {
        if (from != null && !from.hasDisconnected()) {
            if (op == 0) {
                ContrailNetwork.sendPeerHello(
                        from,
                        SurvivalConfig.peerChunkSkip(),
                        worldIdentity(from.level().getServer()));
            } else if (SurvivalConfig.peerChunkSkip()) {
                if (op == 12) {
                    ContrailNetwork.sendPeerReply(
                            from,
                            seq,
                            op,
                            1,
                            (int) Math.min(2147483647L, lastTickMs),
                            (int) serverTickAgeMs(),
                            pendingTasks(from));
                } else if (op == 10) {
                    try {
                        if (from.isFallFlying()) {
                            from.stopFallFlying();
                        }
                    } catch (RuntimeException error) {
                        LOG.debug(
                                "peer clear glide failed for {}: {}",
                                from.getName().getString(),
                                error.toString());
                    }
                } else if (op == 13) {
                    if (a == 2) {
                        BodyGuard.protectDamageOnly(from, true);
                    } else if (a == -2) {
                        BodyGuard.protectDamageOnly(from, false);
                    } else {
                        BodyGuard.protect(from, a != 0);
                    }
                } else if (MachCoreData.hasCore(from)) {
                    PeerBridgeServer.PeerState state =
                            PEERS.computeIfAbsent(from.getUUID(), key -> new PeerBridgeServer.PeerState());
                    switch (op) {
                        case 1:
                            state.anchorPending = true;
                            state.anchorSeq = seq;
                            state.ax = x;
                            state.ay = y;
                            state.az = z;
                            state.anchorYaw = yaw;
                            state.anchorPitch = pitch;
                            state.anchorWait = 0;
                            break;
                        case 2:
                        case 3:
                        case 4:
                        case 5:
                        case 6:
                        case 7:
                        case 12:
                        case 13:
                        default:
                            if (!validChunk(a, b)) {
                                ContrailNetwork.sendPeerReply(from, seq, op, 0, 0, 0, 0);
                                return;
                            }

                            if (state.chunks.size() >= 256) {
                                state.chunks.pollFirst();
                            }

                            state.chunks.addLast(new int[] {op, a, b, seq, 0});
                            break;
                        case 8:
                            if (validChunk(a >> 4, b >> 4)) {
                                if (state.surfaces.size() >= 16) {
                                    state.surfaces.pollFirst();
                                }

                                state.surfaces.addLast(new int[] {a, b, seq, 0});
                            }
                            break;
                        case 9:
                            from.setYRot(yaw);
                            from.setXRot(pitch);
                            from.setDeltaMovement(0.0, 0.0, 0.0);
                            from.fallDistance = 0.0F;
                            break;
                        case 10:
                            try {
                                if (from.isFallFlying()) {
                                    from.stopFallFlying();
                                }
                            } catch (RuntimeException error) {
                                LOG.debug(
                                        "peer clear glide failed for {}: {}",
                                        from.getName().getString(),
                                        error.toString());
                            }
                            break;
                        case 11:
                            int radius = Math.max(2, Math.min(64, a));

                            try {
                                from.connection.send(new ClientboundSetChunkCacheRadiusPacket(radius));
                            } catch (RuntimeException error) {
                                LOG.debug(
                                        "peer cache radius send failed for {}: {}",
                                        from.getName().getString(),
                                        error.toString());
                            }
                            break;
                        case 14:
                            state.resumePending = true;
                            state.rx = x;
                            state.ry = y;
                            state.rz = z;
                            state.resumeYaw = yaw;
                            state.resumePitch = pitch;
                            state.resumeWait = 0;
                            break;
                        case 15:
                            try {
                                SurfaceRescue.request(
                                        from.level().getServer(),
                                        from.getUUID(),
                                        from.level().dimension(),
                                        x,
                                        y,
                                        z,
                                        a);
                            } catch (RuntimeException error) {
                                LOG.debug(
                                        "peer surface rescue request failed for {}: {}",
                                        from.getName().getString(),
                                        error.toString());
                            }
                            break;
                        case 16:
                            state.anchorPending = false;
                            state.anchorWait = 0;
                    }
                }
            }
        }
    }

    private static void reply(ServerPlayer player, int seq, int op, int status, int chunkX, int chunkZ) {
        ContrailNetwork.sendPeerReply(player, seq, op, status, chunkX, chunkZ, 0);
    }

    static void reply(ServerPlayer player, int seq, int op, int status, int chunkX, int chunkZ, int flag) {
        ContrailNetwork.sendPeerReply(player, seq, op, status, chunkX, chunkZ, flag);
    }

    static void ticket(ServerLevel level, int chunkX, int chunkZ) {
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

    private static boolean validChunk(int chunkX, int chunkZ) {
        return Math.abs((long) chunkX) <= 2000000L && Math.abs((long) chunkZ) <= 2000000L;
    }

    private static long serverTickAgeMs() {
        long last = lastTickEndNs;
        return last == 0L ? 0L : Math.min((System.nanoTime() - last) / 1000000L, 10000L);
    }

    private static int pendingTasks(ServerPlayer player) {
        try {
            return player.level().getChunkSource().getPendingTasksCount();
        } catch (RuntimeException error) {
            LOG.debug("peer pending chunk tasks lookup failed: {}", error.toString());
            return -1;
        }
    }

    private static void releaseForced(ServerLevel level, PeerBridgeServer.PeerState state) {
        if (state != null && !state.forced.isEmpty() && level != null) {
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

    static final class PeerState {
        boolean anchorPending;
        int anchorSeq;
        double ax;
        double ay;
        double az;
        float anchorYaw;
        float anchorPitch;
        int anchorWait;
        boolean resumePending;
        double rx;
        double ry;
        double rz;
        float resumeYaw;
        float resumePitch;
        int resumeWait;
        final ArrayDeque<int[]> chunks = new ArrayDeque<>();
        final ArrayDeque<int[]> surfaces = new ArrayDeque<>();
        final Set<Long> forced = new HashSet<>();
    }
}
