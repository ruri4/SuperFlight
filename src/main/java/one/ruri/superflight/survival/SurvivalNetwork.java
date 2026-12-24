package one.ruri.superflight.survival;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.world.ClientNetwork;
import one.ruri.superflight.engine.survival.SurvivalRules;
import org.slf4j.Logger;

public final class SurvivalNetwork {
    private static final Logger LOG = ModLog.forClass(SurvivalNetwork.class);

    public static void registerCommon() {
        PayloadTypeRegistry.clientboundPlay().register(StateMessage.TYPE, StateMessage.CODEC);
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

    public static void sendAction(int action) {
        ClientNetwork.sendToServer(new Action(action));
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

    public static void sendReport(
            int stage,
            boolean flying,
            boolean hover,
            double speed,
            double altitude,
            boolean thrust,
            boolean jumpIgnition,
            boolean boostIgnition) {
        ClientNetwork.sendToServer(
                new FlightReport(stage, flying, hover, speed, altitude, thrust, jumpIgnition, boostIgnition));
    }

    public static void send(ServerPlayer player) {
        if (player != null) {
            try {
                ServerPlayNetworking.send(player, StateMessage.of(player));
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
                new Type(Identifier.fromNamespaceAndPath("superflight", "survival/action"));
        public static final StreamCodec<FriendlyByteBuf, SurvivalNetwork.Action> CODEC =
                StreamCodec.of((buf, msg) -> msg.encode(buf), SurvivalNetwork.Action::decode);
        private final int action;

        private Action(int action) {
            this.action = action;
        }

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
                    case 0 -> SurvivalEngine.upgradeMk(player).feedback();
                    case 1, 2, 3, 4 ->
                        SurvivalEngine.upgradeTrack(player, this.action - 1).feedback();
                    case 5 -> SurvivalEngine.chargeFromInventory(player);
                    default -> SurvivalFeedback.fail(14);
                };
            }

            SurvivalNetwork.sendFeedback(player, feedback);
            SurvivalNetwork.send(player);
        }
    }

    public static final class Feedback implements CustomPacketPayload {
        public static final Type<SurvivalNetwork.Feedback> TYPE =
                new Type(Identifier.fromNamespaceAndPath("superflight", "survival/feedback"));
        public static final StreamCodec<FriendlyByteBuf, SurvivalNetwork.Feedback> CODEC =
                StreamCodec.of((buf, msg) -> msg.encode(buf), SurvivalNetwork.Feedback::decode);
        private final SurvivalFeedback feedback;

        private Feedback(SurvivalFeedback feedback) {
            this.feedback = feedback;
        }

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

        public void applyClient() {
            ClientFeedback.set(this.feedback);
        }
    }

    public static final class FlightReport implements CustomPacketPayload {
        public static final Type<SurvivalNetwork.FlightReport> TYPE =
                new Type(Identifier.fromNamespaceAndPath("superflight", "survival/flight_report"));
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

        private FlightReport(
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

    public static final class StateMessage implements CustomPacketPayload {
        public static final Type<SurvivalNetwork.StateMessage> TYPE =
                new Type(Identifier.fromNamespaceAndPath("superflight", "survival/state"));
        public static final StreamCodec<FriendlyByteBuf, SurvivalNetwork.StateMessage> CODEC =
                StreamCodec.of((buf, msg) -> msg.encode(buf), SurvivalNetwork.StateMessage::decode);
        private final boolean active;
        private final boolean creative;
        private final int mk;
        private final int heatLevel;
        private final int coolLevel;
        private final int fuelLevel;
        private final int recoveryLevel;
        private final double mileageKm;
        private final boolean hasCore;
        private final double fuel;
        private final double heat;
        private final double tank;
        private final double cap;
        private final boolean offline;
        private final long flightTicks;
        private final double distanceKm;
        private final double maxSpeedKmh;
        private final double maxAltitude;
        private final double fuelCharged;
        private final long firstFlightDay;
        private final long maxSessionTicks;
        private final double fuelBurned;
        private final long[] stageTicks;
        private final long[] counters;

        private StateMessage(
                boolean active,
                boolean creative,
                int mk,
                int heatLevel,
                int coolLevel,
                int fuelLevel,
                int recoveryLevel,
                double mileageKm,
                boolean hasCore,
                double fuel,
                double heat,
                double tank,
                double cap,
                boolean offline,
                long flightTicks,
                double distanceKm,
                double maxSpeedKmh,
                double maxAltitude,
                double fuelCharged,
                long firstFlightDay,
                long maxSessionTicks,
                double fuelBurned,
                long[] stageTicks,
                long[] counters) {
            this.active = active;
            this.creative = creative;
            this.mk = mk;
            this.heatLevel = heatLevel;
            this.coolLevel = coolLevel;
            this.fuelLevel = fuelLevel;
            this.recoveryLevel = recoveryLevel;
            this.mileageKm = mileageKm;
            this.hasCore = hasCore;
            this.fuel = fuel;
            this.heat = heat;
            this.tank = tank;
            this.cap = cap;
            this.offline = offline;
            this.flightTicks = flightTicks;
            this.distanceKm = distanceKm;
            this.maxSpeedKmh = maxSpeedKmh;
            this.maxAltitude = maxAltitude;
            this.fuelCharged = fuelCharged;
            this.firstFlightDay = firstFlightDay;
            this.maxSessionTicks = maxSessionTicks;
            this.fuelBurned = fuelBurned;
            this.stageTicks = stageTicks;
            this.counters = counters;
        }

        public static SurvivalNetwork.StateMessage of(ServerPlayer player) {
            ItemStack core = MachCoreData.wornCore(player);
            int fuelLevel = MachPlayerData.track(player, 2);
            int heatLevel = MachPlayerData.track(player, 0);
            int coolLevel = MachPlayerData.track(player, 1);
            int recoveryLevel = MachPlayerData.track(player, 3);
            boolean worn = !core.isEmpty();
            if (worn) {
                MachCoreData.initialise(core, player);
            }

            boolean free = player.isCreative() || player.isSpectator();
            long[] stageTicks = new long[6];

            for (int i = 0; i < stageTicks.length; i++) {
                stageTicks[i] = MachPlayerData.stageTicks(player, i);
            }

            long[] counters = new long[] {
                MachPlayerData.counter(player, MachPlayerData.Counter.OVERDRIVE),
                MachPlayerData.counter(player, MachPlayerData.Counter.BORDER_JUMP),
                MachPlayerData.counter(player, MachPlayerData.Counter.OVERHEAT),
                MachPlayerData.counter(player, MachPlayerData.Counter.CRASH),
                MachPlayerData.counter(player, MachPlayerData.Counter.UPGRADE),
                MachPlayerData.counter(player, MachPlayerData.Counter.CORE_LOST),
                MachPlayerData.counter(player, MachPlayerData.Counter.CHARGE),
                MachPlayerData.counter(player, MachPlayerData.Counter.FLIGHT)
            };
            return new SurvivalNetwork.StateMessage(
                    SurvivalConfig.survivalEnabled() && !player.isCreative() && !player.isSpectator(),
                    player.isCreative(),
                    MachPlayerData.mk(player),
                    heatLevel,
                    coolLevel,
                    fuelLevel,
                    recoveryLevel,
                    MachPlayerData.mileageKm(player),
                    worn,
                    free ? SurvivalRules.tankMax(fuelLevel) : (worn ? MachCoreData.fuel(core) : 0.0),
                    free ? 0.0 : (worn ? MachCoreData.heat(core) : 0.0),
                    SurvivalRules.tankMax(fuelLevel),
                    SurvivalRules.heatCap(heatLevel),
                    !free && worn && MachCoreData.offline(core),
                    MachPlayerData.flightTicks(player),
                    MachPlayerData.distanceKm(player),
                    MachPlayerData.maxSpeedKmh(player),
                    MachPlayerData.maxAltitude(player),
                    MachPlayerData.fuelCharged(player),
                    MachPlayerData.firstFlightDay(player),
                    MachPlayerData.maxSessionTicks(player),
                    MachPlayerData.fuelBurned(player),
                    stageTicks,
                    counters);
        }

        public Type<SurvivalNetwork.StateMessage> type() {
            return TYPE;
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeBoolean(this.active);
            buf.writeBoolean(this.creative);
            buf.writeVarInt(this.mk);
            buf.writeVarInt(this.heatLevel);
            buf.writeVarInt(this.coolLevel);
            buf.writeVarInt(this.fuelLevel);
            buf.writeVarInt(this.recoveryLevel);
            buf.writeDouble(this.mileageKm);
            buf.writeBoolean(this.hasCore);
            buf.writeDouble(this.fuel);
            buf.writeDouble(this.heat);
            buf.writeDouble(this.tank);
            buf.writeDouble(this.cap);
            buf.writeBoolean(this.offline);
            buf.writeLong(this.flightTicks);
            buf.writeDouble(this.distanceKm);
            buf.writeDouble(this.maxSpeedKmh);
            buf.writeDouble(this.maxAltitude);
            buf.writeDouble(this.fuelCharged);
            buf.writeLong(this.firstFlightDay);
            buf.writeLong(this.maxSessionTicks);
            buf.writeDouble(this.fuelBurned);

            for (long ticks : this.stageTicks) {
                buf.writeLong(ticks);
            }

            for (long counter : this.counters) {
                buf.writeLong(counter);
            }
        }

        public static SurvivalNetwork.StateMessage decode(FriendlyByteBuf buf) {
            return new SurvivalNetwork.StateMessage(
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readDouble(),
                    buf.readBoolean(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readBoolean(),
                    buf.readLong(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readLong(),
                    buf.readLong(),
                    buf.readDouble(),
                    readLongs(buf, 6),
                    readLongs(buf, 8));
        }

        private static long[] readLongs(FriendlyByteBuf buf, int count) {
            long[] values = new long[count];

            for (int i = 0; i < count; i++) {
                values[i] = buf.readLong();
            }

            return values;
        }

        public void applyClient() {
            SurvivalClientState.update(
                    this.active,
                    this.creative,
                    this.mk,
                    this.heatLevel,
                    this.coolLevel,
                    this.fuelLevel,
                    this.recoveryLevel,
                    this.mileageKm,
                    this.hasCore,
                    this.fuel,
                    this.heat,
                    this.tank,
                    this.cap,
                    this.offline,
                    this.flightTicks,
                    this.distanceKm,
                    this.maxSpeedKmh,
                    this.maxAltitude,
                    this.fuelCharged,
                    this.firstFlightDay,
                    this.maxSessionTicks,
                    this.fuelBurned,
                    this.stageTicks,
                    this.counters);
        }
    }
}
