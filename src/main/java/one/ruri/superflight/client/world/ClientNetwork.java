package one.ruri.superflight.client.world;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import one.ruri.superflight.network.ContrailNetwork;
import one.ruri.superflight.survival.OperatorClientState;
import one.ruri.superflight.survival.OperatorMessage;
import one.ruri.superflight.survival.SurvivalNetwork;

public final class ClientNetwork {
    private ClientNetwork() {}

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(
                SurvivalNetwork.StateMessage.TYPE,
                (payload, context) -> context.client().execute(payload::applyClient));
        ClientPlayNetworking.registerGlobalReceiver(
                SurvivalNetwork.Feedback.TYPE,
                (payload, context) -> context.client().execute(payload::applyClient));
        ClientPlayNetworking.registerGlobalReceiver(
                OperatorMessage.TYPE, (payload, context) -> context.client().execute(payload::applyClient));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(OperatorClientState::clear));
        ClientPlayNetworking.registerGlobalReceiver(
                ContrailNetwork.S2CSamples.TYPE, (payload, context) -> payload.applyClient());
        ClientPlayNetworking.registerGlobalReceiver(
                ContrailNetwork.S2CHead.TYPE, (payload, context) -> payload.applyClient());
        ClientPlayNetworking.registerGlobalReceiver(
                ContrailNetwork.S2CFxEvent.TYPE, (payload, context) -> payload.applyClient());
        ClientPlayNetworking.registerGlobalReceiver(
                ContrailNetwork.S2CSonicBoom.TYPE, (payload, context) -> payload.applyClient());
        ClientPlayNetworking.registerGlobalReceiver(
                ContrailNetwork.S2CAudioCue.TYPE, (payload, context) -> payload.applyClient());
        ClientPlayNetworking.registerGlobalReceiver(
                ContrailNetwork.S2CPeerReply.TYPE, (payload, context) -> payload.applyClient());
        ClientPlayNetworking.registerGlobalReceiver(
                ContrailNetwork.S2CPathHeights.TYPE, (payload, context) -> payload.applyClient());
    }

    public static void sendToServer(CustomPacketPayload payload) {
        if (Minecraft.getInstance().getConnection() != null && ClientPlayNetworking.canSend(payload.type())) {
            ClientPlayNetworking.send(payload);
        }
    }
}
