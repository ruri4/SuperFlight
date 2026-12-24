package one.ruri.superflight.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import one.ruri.superflight.ModLog;
import org.slf4j.Logger;

public final class ContrailNetwork {
    private static final Logger LOG = ModLog.forClass(ContrailNetwork.class);
    public static final int PEER_OP_HELLO = 0;
    public static final int PEER_OP_ANCHOR = 1;
    public static final int PEER_OP_CHUNK_PUSH = 2;
    public static final int PEER_OP_CHUNK_PREPARE = 3;
    public static final int PEER_OP_CHUNK_FORCE = 4;
    public static final int PEER_OP_CHUNK_UNFORCE = 5;
    public static final int PEER_OP_CHUNK_STATUS = 6;
    public static final int PEER_OP_CHUNK_DISK = 7;
    public static final int PEER_OP_SURFACE = 8;
    public static final int PEER_OP_ROTATION = 9;
    public static final int PEER_OP_CLEAR_GLIDE = 10;
    public static final int PEER_OP_CACHE_RADIUS = 11;
    public static final int PEER_OP_STATUS = 12;
    public static final int PEER_OP_PROTECT = 13;
    public static final int PEER_OP_RESUME = 14;
    public static final int PEER_OP_SURFACE_RESCUE = 15;
    public static final int PEER_OP_ANCHOR_CANCEL = 16;
    public static final int PEER_STATUS_FAIL = 0;
    public static final int PEER_STATUS_OK = 1;
    public static final int FXE_VAPOUR = 1;
    public static final int HEAD_FLAG_REALISTIC = 1;
    public static final int HEAD_FLAG_FALL_FLYING = 2;
    public static final int HEAD_FLAG_HOVER = 4;
    public static final int FX_UNIT = 1;
    public static final int FX_BURNER = 2;
    public static final int FX_OVERDRIVE = 4;
    public static final int FX_COUNTDOWN = 8;
    public static final int FX_JETPACK = 16;

    public static void registerCommon() {
        PayloadTypeRegistry.serverboundPlay().register(SamplePackets.C2SSamples.TYPE, SamplePackets.C2SSamples.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SamplePackets.S2CSamples.TYPE, SamplePackets.S2CSamples.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(HeadPackets.C2SHead.TYPE, HeadPackets.C2SHead.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(HeadPackets.S2CHead.TYPE, HeadPackets.S2CHead.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(EffectPackets.C2SFxEvent.TYPE, EffectPackets.C2SFxEvent.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(EffectPackets.S2CFxEvent.TYPE, EffectPackets.S2CFxEvent.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(SoundPackets.C2SSonicBoom.TYPE, SoundPackets.C2SSonicBoom.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SoundPackets.S2CSonicBoom.TYPE, SoundPackets.S2CSonicBoom.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(SoundPackets.C2SAudioCue.TYPE, SoundPackets.C2SAudioCue.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SoundPackets.S2CAudioCue.TYPE, SoundPackets.S2CAudioCue.CODEC);
        PayloadTypeRegistry.serverboundPlay()
                .register(PeerPackets.C2SPeerRequest.TYPE, PeerPackets.C2SPeerRequest.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(PeerPackets.S2CPeerReply.TYPE, PeerPackets.S2CPeerReply.CODEC);
        PayloadTypeRegistry.serverboundPlay()
                .register(PeerPackets.C2SPathHeights.TYPE, PeerPackets.C2SPathHeights.CODEC);
        PayloadTypeRegistry.clientboundPlay()
                .register(PeerPackets.S2CPathHeights.TYPE, PeerPackets.S2CPathHeights.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(
                SamplePackets.C2SSamples.TYPE, (payload, ctx) -> payload.handleServer(ctx.player()));
        ServerPlayNetworking.registerGlobalReceiver(
                HeadPackets.C2SHead.TYPE, (payload, ctx) -> payload.handleServer(ctx.player()));
        ServerPlayNetworking.registerGlobalReceiver(
                EffectPackets.C2SFxEvent.TYPE, (payload, ctx) -> payload.handleServer(ctx.player()));
        ServerPlayNetworking.registerGlobalReceiver(
                SoundPackets.C2SSonicBoom.TYPE, (payload, ctx) -> payload.handleServer(ctx.player()));
        ServerPlayNetworking.registerGlobalReceiver(
                SoundPackets.C2SAudioCue.TYPE, (payload, ctx) -> payload.handleServer(ctx.player()));
        ServerPlayNetworking.registerGlobalReceiver(
                PeerPackets.C2SPeerRequest.TYPE, (payload, ctx) -> payload.handleServer(ctx.player()));
        ServerPlayNetworking.registerGlobalReceiver(
                PeerPackets.C2SPathHeights.TYPE, (payload, ctx) -> payload.handleServer(ctx.player()));
    }

    static void broadcastExcept(ServerPlayer from, CustomPacketPayload payload) {
        ServerLevel level = from.level();
        for (ServerPlayer other : level.players()) {
            if (other != from) {
                try {
                    ServerPlayNetworking.send(other, payload);
                } catch (RuntimeException error) {
                    LOG.debug("contrail broadcast to other player failed: {}", error.toString());
                }
            }
        }
    }

    public static void sendPeerReply(ServerPlayer to, int seq, int op, int status, int i1, int i2, int i3) {
        if (to != null) {
            try {
                ServerPlayNetworking.send(to, new PeerPackets.S2CPeerReply(seq, op, status, i1, i2, i3));
            } catch (RuntimeException error) {
                LOG.debug("contrail peer reply send failed: {}", error.toString());
            }
        }
    }

    public static void sendPathHeights(ServerPlayer to, int[] xs, int[] zs, int[] hs) {
        if (to != null && xs != null && zs != null && hs != null && xs.length != 0) {
            try {
                ServerPlayNetworking.send(to, new PeerPackets.S2CPathHeights(xs, zs, hs));
            } catch (RuntimeException error) {
                LOG.debug("contrail path heights send failed: {}", error.toString());
            }
        }
    }

    public static void sendPeerHello(ServerPlayer to, boolean allowed, int worldHash) {
        sendPeerReply(to, 0, 0, allowed ? 1 : 0, worldHash, 0, 0);
    }

    private ContrailNetwork() {}
}
