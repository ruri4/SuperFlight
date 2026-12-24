package one.ruri.superflight.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/** Contrail sample batch payload types and point list codecs. */
public final class SamplePackets {
    private static void writePoints(FriendlyByteBuf buf, int count, float[] points, float[] ages) {
        buf.writeVarInt(count);

        for (int i = 0; i < count; i++) {
            buf.writeFloat(points[i * 3]);
            buf.writeFloat(points[i * 3 + 1]);
            buf.writeFloat(points[i * 3 + 2]);
            buf.writeFloat(ages == null ? 0.0F : ages[i]);
        }
    }

    private static SamplePackets.Batch readPoints(FriendlyByteBuf buf) {
        int count = Math.max(0, Math.min(2048, buf.readVarInt()));
        float[] points = new float[count * 3];
        float[] ages = new float[count];

        for (int i = 0; i < count; i++) {
            points[i * 3] = buf.readFloat();
            points[i * 3 + 1] = buf.readFloat();
            points[i * 3 + 2] = buf.readFloat();
            ages[i] = buf.readFloat();
        }

        return new SamplePackets.Batch(points, ages, count);
    }

    private SamplePackets() {}

    private static final class Batch {
        final float[] points;
        final float[] ages;
        final int count;

        Batch(float[] points, float[] ages, int count) {
            this.points = points;
            this.ages = ages;
            this.count = count;
        }
    }

    public static final class C2SSamples implements CustomPacketPayload {
        public static final Type<SamplePackets.C2SSamples> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath("superflight", "contrail/c2s_samples"));
        public static final StreamCodec<FriendlyByteBuf, SamplePackets.C2SSamples> CODEC =
                StreamCodec.of((buf, msg) -> msg.encode(buf), SamplePackets.C2SSamples::decode);
        private final int count;
        private final float[] points;
        private final float[] ages;
        private final double senderTime;
        private final float lifetimeSeconds;

        public C2SSamples(int count, float[] points, float[] ages, double senderTime, float lifetimeSeconds) {
            this.count = count;
            this.points = points;
            this.ages = ages;
            this.senderTime = senderTime;
            this.lifetimeSeconds = lifetimeSeconds;
        }

        @Override
        public Type<SamplePackets.C2SSamples> type() {
            return TYPE;
        }

        public void encode(FriendlyByteBuf buf) {
            SamplePackets.writePoints(buf, this.count, this.points, this.ages);
            buf.writeDouble(this.senderTime);
            buf.writeFloat(this.lifetimeSeconds);
        }

        public static SamplePackets.C2SSamples decode(FriendlyByteBuf buf) {
            SamplePackets.Batch batch = SamplePackets.readPoints(buf);
            double senderTime = buf.readDouble();
            float lifetimeSeconds = buf.readFloat();
            return new SamplePackets.C2SSamples(batch.count, batch.points, batch.ages, senderTime, lifetimeSeconds);
        }

        public void handleServer(ServerPlayer from) {
            if (this.count > 0) {
                ContrailNetwork.broadcastExcept(
                        from,
                        new S2CSamples(
                                from.getId(),
                                this.count,
                                this.points,
                                this.ages,
                                this.senderTime,
                                this.lifetimeSeconds));
            }
        }
    }

    // Arrays only carry packet data, and this record is never compared or used as a key.
    @SuppressWarnings("ArrayRecordComponent")
    public record S2CSamples(
            int senderId, int count, float[] points, float[] ages, double senderTime, float lifetimeSeconds)
            implements CustomPacketPayload {
        public static final Type<SamplePackets.S2CSamples> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath("superflight", "contrail/s2c_samples"));
        public static final StreamCodec<FriendlyByteBuf, SamplePackets.S2CSamples> CODEC =
                StreamCodec.of((buf, msg) -> msg.encode(buf), SamplePackets.S2CSamples::decode);

        @Override
        public Type<SamplePackets.S2CSamples> type() {
            return TYPE;
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(this.senderId);
            SamplePackets.writePoints(buf, this.count, this.points, this.ages);
            buf.writeDouble(this.senderTime);
            buf.writeFloat(this.lifetimeSeconds);
        }

        public static SamplePackets.S2CSamples decode(FriendlyByteBuf buf) {
            int senderId = buf.readVarInt();
            SamplePackets.Batch batch = SamplePackets.readPoints(buf);
            double senderTime = buf.readDouble();
            float lifetimeSeconds = buf.readFloat();
            return new SamplePackets.S2CSamples(
                    senderId, batch.count, batch.points, batch.ages, senderTime, lifetimeSeconds);
        }
    }
}
