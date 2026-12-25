package one.ruri.superflight.client.world.bridge;

import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import one.ruri.superflight.client.world.ClientNetwork;
import one.ruri.superflight.client.world.skip.ChunkSkip;
import one.ruri.superflight.network.PeerPackets;

public final class PeerServerBridge implements ServerBridge {
    public static final PeerServerBridge INSTANCE = new PeerServerBridge();

    private static final PeerChunkCache chunkCache = new PeerChunkCache();
    private static final PeerServerStatus serverStatus = new PeerServerStatus();
    private static final ResendGate bodyProtectGate = new ResendGate();
    private static final ResendGate bodyDamageProtectGate = new ResendGate();
    private static Object session;
    private static boolean supported;
    private static boolean allowed;
    private static int serverWorldHash = Integer.MIN_VALUE;
    private static boolean anchorPending;
    private static int anchorSeqSent = -1;
    private static RescueResult rescueResult = RescueResult.NONE;

    private PeerServerBridge() {}

    public static boolean active(Minecraft mc) {
        if (mc == null || mc.getConnection() == null) {
            if (session != null) {
                resetSession();
            }
            return false;
        }
        if (mc.getSingleplayerServer() != null) {
            return false;
        }
        Object connection = mc.getConnection();
        if (connection != session) {
            resetSession();
            session = connection;
            PeerRequests.send(PeerRequests.OP_HELLO, 0, 0);
        }
        return supported && allowed;
    }

    public static void acceptReply(int seq, int op, int status, int i1, int i2, int i3) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getConnection() == null) {
            return;
        }
        if (session != mc.getConnection()) {
            resetSession();
            session = mc.getConnection();
        }
        boolean ok = status == 1;
        switch (op) {
            case PeerRequests.OP_HELLO -> {
                supported = true;
                allowed = ok;
                serverWorldHash = i1;
            }
            case PeerRequests.OP_ANCHOR -> {
                if (seq != anchorSeqSent || !anchorPending) {
                    return;
                }
                anchorPending = false;
            }
            case PeerRequests.OP_PUSH_CHUNK, PeerRequests.OP_REQUEST_CHUNK ->
                chunkCache.storeReply(ChunkPos.pack(i1, i2), ok);
            case PeerRequests.OP_CHUNK_STATUS -> chunkCache.storeReply(ChunkPos.pack(i1, i2), i3 == 1);
            case PeerRequests.OP_STATUS -> serverStatus.store(i1, i2);
            case PeerRequests.OP_SURFACE_RESCUE -> rescueResult = ok ? RescueResult.LANDED : RescueResult.FAILED;
            default -> {}
        }
    }

    public static int currentWorldHash() {
        return serverWorldHash;
    }

    private static void resetSession() {
        session = null;
        supported = false;
        allowed = false;
        PeerRequests.reset();
        serverWorldHash = Integer.MIN_VALUE;
        anchorPending = false;
        anchorSeqSent = -1;
        bodyProtectGate.clear();
        bodyDamageProtectGate.clear();
        rescueResult = RescueResult.NONE;
        chunkCache.clear();
        serverStatus.clear();
    }

    private static boolean clientHasChunk(LocalPlayer player, int chunkX, int chunkZ) {
        return player.level().getChunkSource().getChunk(chunkX, chunkZ, ChunkStatus.FULL, false) != null;
    }

    @Override
    public boolean local() {
        return false;
    }

    @Override
    public boolean canReanchor() {
        return supported && allowed;
    }

    @Override
    public boolean hasChunk(LocalPlayer player, BlockPos pos) {
        if (player == null || player.level() == null) {
            return false;
        }
        int chunkX = pos.getX() >> 4;
        int chunkZ = pos.getZ() >> 4;
        if (clientHasChunk(player, chunkX, chunkZ)) {
            return true;
        }
        return chunkCache.isKnownReady(ChunkPos.pack(chunkX, chunkZ));
    }

    @Override
    public void requestChunk(LocalPlayer player, BlockPos pos) {
        PeerRequests.send(PeerRequests.OP_REQUEST_CHUNK, pos.getX() >> 4, pos.getZ() >> 4);
    }

    @Override
    public void pushChunk(LocalPlayer player, int chunkX, int chunkZ) {
        if (chunkCache.tryMarkQuery(ChunkPos.pack(chunkX, chunkZ))) {
            PeerRequests.send(PeerRequests.OP_PUSH_CHUNK, chunkX, chunkZ);
        }
    }

    @Override
    public boolean serverChunkReady(LocalPlayer player, int chunkX, int chunkZ) {
        long key = ChunkPos.pack(chunkX, chunkZ);
        long now = System.nanoTime();
        Boolean fresh = chunkCache.freshReady(key, now);
        if (fresh != null) {
            return fresh;
        }
        if (chunkCache.canSendQuery(key, now)) {
            chunkCache.markBudgetedQuery(key, now);
            PeerRequests.send(PeerRequests.OP_CHUNK_STATUS, chunkX, chunkZ);
        }
        return false;
    }

    @Override
    public boolean syncPlayer(LocalPlayer player) {
        if (player == null) {
            return false;
        }
        int seq = PeerRequests.send(
                PeerRequests.OP_ANCHOR,
                player.getX(),
                player.getY(),
                player.getZ(),
                player.getYRot(),
                player.getXRot(),
                0,
                0);
        if (seq < 0) {
            return false;
        }
        anchorSeqSent = seq;
        anchorPending = true;
        return true;
    }

    @Override
    public boolean syncPending() {
        return anchorPending;
    }

    @Override
    public void cancelPendingSync() {
        if (anchorPending) {
            PeerRequests.send(PeerRequests.OP_CANCEL_ANCHOR, 0, 0);
        }
        anchorPending = false;
        anchorSeqSent = -1;
    }

    @Override
    public void syncRotation(LocalPlayer player) {
        if (player != null) {
            PeerRequests.send(PeerRequests.OP_ROTATION, 0.0, 0.0, 0.0, player.getYRot(), player.getXRot(), 0, 0);
        }
    }

    @Override
    public void setBodyDamageProtected(LocalPlayer player, boolean protect) {
        if (bodyDamageProtectGate.pass(protect)) {
            PeerRequests.send(PeerRequests.OP_BODY_GUARD, protect ? 2 : -2, 0);
        }
    }

    @Override
    public void setBodyProtected(LocalPlayer player, boolean protect) {
        if (bodyProtectGate.pass(protect)) {
            PeerRequests.send(PeerRequests.OP_BODY_GUARD, protect ? 1 : 0, 0);
        }
    }

    @Override
    public boolean beginSurfaceRescue(LocalPlayer player, double x, double y, double z, int reason) {
        if (!supported || !allowed) {
            return false;
        }
        PeerRequests.send(PeerRequests.OP_SURFACE_RESCUE, x, y, z, 0.0F, 0.0F, reason, 0);
        return true;
    }

    @Override
    public RescueResult takeRescueResult() {
        RescueResult result = rescueResult;
        rescueResult = RescueResult.NONE;
        return result;
    }

    @Override
    public boolean canPathHeights() {
        return supported && allowed;
    }

    @Override
    public void requestPathHeights(LocalPlayer player, int[] xs, int[] zs) {
        if (!supported || !allowed || xs == null || zs == null || xs.length == 0) {
            return;
        }
        int count = Math.min(Math.min(xs.length, zs.length), 6);
        if (count > 0) {
            ClientNetwork.sendToServer(
                    new PeerPackets.C2SPathHeights(Arrays.copyOf(xs, count), Arrays.copyOf(zs, count)));
        }
    }

    @Override
    public boolean resumeFlightAt(LocalPlayer player, double x, double y, double z, float yaw, float pitch) {
        PeerRequests.send(PeerRequests.OP_RESUME, x, y, z, yaw, pitch, 0, 0);
        return true;
    }

    @Override
    public boolean clearServerGlide(LocalPlayer player) {
        PeerRequests.send(PeerRequests.OP_CLEAR_GLIDE, 0, 0);
        return true;
    }

    @Override
    public long observedServerTickMs() {
        return serverStatus.tickMs();
    }

    @Override
    public long observedServerTickAgeMs() {
        return serverStatus.tickAgeMs();
    }

    @Override
    public int viewDistance() {
        Minecraft mc = Minecraft.getInstance();
        return mc.options == null ? -1 : Math.max(2, mc.options.getEffectiveRenderDistance());
    }

    @Override
    public int trackingViewDistance() {
        return this.viewDistance();
    }

    @Override
    public boolean setViewDistance(int distance) {
        return false;
    }

    @Override
    public void sample(Minecraft mc) {
        chunkCache.refillBudget();
        if (mc == null || mc.getConnection() == null) {
            if (session != null) {
                resetSession();
            }
            return;
        }
        if (!active(mc)) {
            return;
        }
        LocalPlayer player = mc.player;
        boolean flying = player != null && (player.isFallFlying() || ChunkSkip.isSkipping());
        if (serverStatus.due(flying)) {
            PeerRequests.send(PeerRequests.OP_STATUS, 0, 0);
        }
        chunkCache.expireQueries(System.nanoTime());
    }
}
