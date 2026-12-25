package one.ruri.superflight.survival.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.config.SurvivalConfig;
import one.ruri.superflight.survival.*;
import one.ruri.superflight.survival.operator.OperatorControls;
import one.ruri.superflight.survival.operator.OperatorMessage;
import org.slf4j.Logger;

public final class SurvivalNetwork {
    private static final Logger LOG = ModLog.forClass(SurvivalNetwork.class);

    public static void registerCommon() {
        PayloadTypeRegistry.clientboundPlay().register(SurvivalStateMessage.TYPE, SurvivalStateMessage.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Feedback.TYPE, Feedback.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(OperatorMessage.TYPE, OperatorMessage.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(FlightReport.TYPE, FlightReport.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Action.TYPE, Action.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(
                FlightReport.TYPE,
                (payload, context) -> context.server().execute(() -> payload.handleServer(context.player())));
        ServerPlayNetworking.registerGlobalReceiver(
                Action.TYPE,
                (payload, context) -> context.server().execute(() -> payload.handleServer(context.player())));
    }

    public static void sendFeedback(ServerPlayer player, SurvivalFeedback feedback) {
        if (player != null) {
            try {
                ServerPlayNetworking.send(player, new Feedback(feedback));
            } catch (RuntimeException error) {
                LOG.debug(
                        "survival feedback send failed for {}: {}",
                        player.getName().getString(),
                        error.toString());
            }
        }
    }

    public static void send(ServerPlayer player) {
        if (player != null) {
            try {
                ServerPlayNetworking.send(player, SurvivalStateMessage.of(player));
                if (ServerPlayNetworking.canSend(player, OperatorMessage.TYPE)) {
                    ServerPlayNetworking.send(player, OperatorMessage.of(player));
                }
            } catch (RuntimeException error) {
                LOG.debug(
                        "survival state send failed for {}: {}",
                        player.getName().getString(),
                        error.toString());
            }
        }
    }

    private SurvivalNetwork() {}

    public static final class Action implements CustomPacketPayload {
        public static final Type<SurvivalNetwork.Action> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath("superflight", "survival/action"));
        public static final StreamCodec<FriendlyByteBuf, SurvivalNetwork.Action> CODEC =
                StreamCodec.of((buf, msg) -> msg.encode(buf), SurvivalNetwork.Action::decode);
        private final int action;

        public Action(int action) {
            this.action = action;
        }

        @Override
        public Type<SurvivalNetwork.Action> type() {
            return TYPE;
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(this.action);
        }

        public static SurvivalNetwork.Action decode(FriendlyByteBuf buf) {
            return new SurvivalNetwork.Action(buf.readVarInt());
        }

        public void handleServer(ServerPlayer player) {
            SurvivalFeedback feedback;
            if (OperatorControls.owns(this.action)) {
                feedback = OperatorControls.handle(player, this.action);
            } else if (!SurvivalConfig.survivalEnabled()) {
                feedback = SurvivalFeedback.fail(0);
            } else {
                feedback = switch (this.action) {
                    case 0 -> SurvivalUpgrades.upgradeMk(player).feedback();
                    case 1, 2, 3, 4 ->
                        SurvivalUpgrades.upgradeTrack(player, this.action - 1).feedback();
                    case 5 -> SurvivalUpgrades.chargeFromInventory(player);
                    default -> SurvivalFeedback.fail(14);
                };
            }

            SurvivalNetwork.sendFeedback(player, feedback);
            SurvivalNetwork.send(player);
        }
    }

    public record Feedback(SurvivalFeedback feedback) implements CustomPacketPayload {
        public static final Type<SurvivalNetwork.Feedback> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath("superflight", "survival/feedback"));
        public static final StreamCodec<FriendlyByteBuf, SurvivalNetwork.Feedback> CODEC =
                StreamCodec.of((buf, msg) -> msg.encode(buf), SurvivalNetwork.Feedback::decode);

        @Override
        public Type<SurvivalNetwork.Feedback> type() {
            return TYPE;
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(this.feedback.code());
            buf.writeDouble(this.feedback.a());
            buf.writeDouble(this.feedback.b());
            buf.writeVarInt(this.feedback.index());
            buf.writeUtf(this.feedback.itemId(), 128);
            buf.writeBoolean(this.feedback.success());
        }

        public static SurvivalNetwork.Feedback decode(FriendlyByteBuf buf) {
            return new SurvivalNetwork.Feedback(new SurvivalFeedback(
                    buf.readVarInt(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readVarInt(),
                    buf.readUtf(128),
                    buf.readBoolean()));
        }
    }

    public static final class FlightReport implements CustomPacketPayload {
        public static final Type<SurvivalNetwork.FlightReport> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath("superflight", "survival/flight_report"));
        public static final StreamCodec<FriendlyByteBuf, SurvivalNetwork.FlightReport> CODEC =
                StreamCodec.of((buf, msg) -> msg.encode(buf), SurvivalNetwork.FlightReport::decode);
        private final int stage;
        private final boolean flying;
        private final boolean hover;
        private final double speed;
        private final double altitude;
        private final boolean thrust;
        private final boolean jumpIgnition;
        private final boolean boostIgnition;

        public FlightReport(
                int stage,
                boolean flying,
                boolean hover,
                double speed,
                double altitude,
                boolean thrust,
                boolean jumpIgnition,
                boolean boostIgnition) {
            this.stage = stage;
            this.flying = flying;
            this.hover = hover;
            this.speed = speed;
            this.altitude = altitude;
            this.thrust = thrust;
            this.jumpIgnition = jumpIgnition;
            this.boostIgnition = boostIgnition;
        }

        @Override
        public Type<SurvivalNetwork.FlightReport> type() {
            return TYPE;
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(this.stage);
            buf.writeBoolean(this.flying);
            buf.writeBoolean(this.hover);
            buf.writeDouble(this.speed);
            buf.writeDouble(this.altitude);
            buf.writeBoolean(this.thrust);
            buf.writeBoolean(this.jumpIgnition);
            buf.writeBoolean(this.boostIgnition);
        }

        public static SurvivalNetwork.FlightReport decode(FriendlyByteBuf buf) {
            return new SurvivalNetwork.FlightReport(
                    buf.readVarInt(),
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readBoolean());
        }

        public void handleServer(ServerPlayer player) {
            SurvivalReports.update(
                    player,
                    this.stage,
                    this.flying,
                    this.hover,
                    this.speed,
                    this.altitude,
                    this.thrust,
                    this.jumpIgnition,
                    this.boostIgnition);
        }
    }
}
