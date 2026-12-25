package one.ruri.superflight.survival.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import one.ruri.superflight.config.SurvivalConfig;
import one.ruri.superflight.engine.survival.SurvivalRules;
import one.ruri.superflight.survival.player.MachCoreData;
import one.ruri.superflight.survival.player.MachPlayerData;

/** Carries synchronized survival state from server to client. */
// Arrays only carry packet data, and this record is never compared or used as a key.
@SuppressWarnings("ArrayRecordComponent")
public record SurvivalStateMessage(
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
        long[] counters)
        implements CustomPacketPayload {
    public static final Type<SurvivalStateMessage> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("superflight", "survival/state"));
    public static final StreamCodec<FriendlyByteBuf, SurvivalStateMessage> CODEC =
            StreamCodec.of((buf, msg) -> msg.encode(buf), SurvivalStateMessage::decode);

    public static SurvivalStateMessage of(ServerPlayer player) {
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
        return new SurvivalStateMessage(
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

    @Override
    public Type<SurvivalStateMessage> type() {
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

    public static SurvivalStateMessage decode(FriendlyByteBuf buf) {
        return new SurvivalStateMessage(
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
}
