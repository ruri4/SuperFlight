package one.ruri.superflight.client.world;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import one.ruri.superflight.client.audio.RemoteAudioCue;
import one.ruri.superflight.client.audio.RemoteSonicBoom;
import one.ruri.superflight.client.render.RemoteFxRenderer;
import one.ruri.superflight.client.render.RemotePilotUpdates;
import one.ruri.superflight.client.render.RemoteTrails;
import one.ruri.superflight.client.survival.ClientFeedback;
import one.ruri.superflight.client.survival.OperatorClientState;
import one.ruri.superflight.client.survival.SurvivalClientState;
import one.ruri.superflight.network.EffectPackets;
import one.ruri.superflight.network.HeadPackets;
import one.ruri.superflight.network.PeerPackets;
import one.ruri.superflight.network.SamplePackets;
import one.ruri.superflight.network.SoundPackets;
import one.ruri.superflight.server.world.skip.PathHeights;
import one.ruri.superflight.survival.OperatorMessage;
import one.ruri.superflight.survival.SurvivalNetwork;

public final class ClientNetwork {
    private ClientNetwork() {}

    public static void register() {
        registerSurvival();
        registerFlightEffects();
        ClientPlayNetworking.registerGlobalReceiver(
                PeerPackets.S2CPeerReply.TYPE,
                (reply, context) -> PeerServerBridge.acceptReply(
                        reply.seq(), reply.op(), reply.status(), reply.i1(), reply.i2(), reply.i3()));
        ClientPlayNetworking.registerGlobalReceiver(
                PeerPackets.S2CPathHeights.TYPE, (heights, context) -> storePathHeights(heights));
    }

    private static void registerSurvival() {
        ClientPlayNetworking.registerGlobalReceiver(
                SurvivalNetwork.StateMessage.TYPE,
                (state, context) -> context.client().execute(() -> SurvivalClientState.update(state)));
        ClientPlayNetworking.registerGlobalReceiver(
                SurvivalNetwork.Feedback.TYPE,
                (message, context) -> context.client().execute(() -> ClientFeedback.set(message.feedback())));
        ClientPlayNetworking.registerGlobalReceiver(
                OperatorMessage.TYPE,
                (message, context) -> context.client()
                        .execute(() ->
                                OperatorClientState.update(message.operator(), message.tuning(), message.cheats())));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(OperatorClientState::clear));
    }

    /** Contrails, effects and sounds of other pilots. */
    private static void registerFlightEffects() {
        ClientPlayNetworking.registerGlobalReceiver(
                SamplePackets.S2CSamples.TYPE,
                (samples, context) -> RemoteTrails.acceptRemoteSamples(
                        samples.senderId(),
                        samples.points(),
                        samples.ages(),
                        samples.count(),
                        samples.senderTime(),
                        samples.lifetimeSeconds()));
        ClientPlayNetworking.registerGlobalReceiver(HeadPackets.S2CHead.TYPE, (head, context) -> applyRemoteHead(head));
        ClientPlayNetworking.registerGlobalReceiver(
                EffectPackets.S2CFxEvent.TYPE,
                (fx, context) -> RemoteFxRenderer.acceptFxEvent(
                        fx.senderId(),
                        fx.event(),
                        fx.x(),
                        fx.y(),
                        fx.z(),
                        fx.ax(),
                        fx.ay(),
                        fx.az(),
                        fx.a(),
                        fx.b(),
                        fx.c()));
        ClientPlayNetworking.registerGlobalReceiver(
                SoundPackets.S2CSonicBoom.TYPE,
                (boom, context) -> RemoteSonicBoom.accept(boom.senderId(), boom.x(), boom.y(), boom.z(), boom.speed()));
        ClientPlayNetworking.registerGlobalReceiver(
                SoundPackets.S2CAudioCue.TYPE,
                (cue, context) -> RemoteAudioCue.play(cue.kind(), cue.x(), cue.y(), cue.z()));
    }

    private static void applyRemoteHead(HeadPackets.S2CHead head) {
        RemotePilotUpdates.applyRemoteHead(
                head.senderId(),
                head.playerId(),
                head.x(),
                head.y(),
                head.z(),
                head.yaw(),
                head.pitch(),
                head.qx(),
                head.qy(),
                head.qz(),
                head.qw(),
                head.flags(),
                head.fxFlags(),
                head.stage(),
                head.throttle(),
                head.plume(),
                head.reveal(),
                head.countdownProgress(),
                head.odElapsed(),
                head.odScale(),
                head.odCamDist());
    }

    private static void storePathHeights(PeerPackets.S2CPathHeights heights) {
        for (int i = 0; i < heights.xs().length; i++) {
            PathHeights.offer(heights.xs()[i], heights.zs()[i], heights.hs()[i]);
        }
    }

    public static void sendToServer(CustomPacketPayload payload) {
        if (Minecraft.getInstance().getConnection() != null && ClientPlayNetworking.canSend(payload.type())) {
            ClientPlayNetworking.send(payload);
        }
    }
}
