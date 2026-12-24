package one.ruri.superflight.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/** Flight visual effect event payload types. */
public final class EffectPackets {
    private EffectPackets() {}

    public static final class C2SFxEvent implements CustomPacketPayload {
        public static final Type<EffectPackets.C2SFxEvent> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath("superflight", "contrail/c2s_fx_event"));
        public static final StreamCodec<FriendlyByteBuf, EffectPackets.C2SFxEvent> CODEC =
                StreamCodec.of((buf, msg) -> msg.encode(buf), EffectPackets.C2SFxEvent::decode);
        private final int type;
        private final double x;
        private final double y;
        private final double z;
        private final float ax;
        private final float ay;
        private final float az;
        private final float a;
        private final float b;
        private final float c;

        public C2SFxEvent(
                int type, double x, double y, double z, float ax, float ay, float az, float a, float b, float c) {
            this.type = type;
            this.x = x;
            this.y = y;
            this.z = z;
            this.ax = ax;
            this.ay = ay;
            this.az = az;
            this.a = a;
            this.b = b;
            this.c = c;
        }

        @Override
        public Type<EffectPackets.C2SFxEvent> type() {
            return TYPE;
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeByte(this.type);
            buf.writeDouble(this.x);
            buf.writeDouble(this.y);
            buf.writeDouble(this.z);
            buf.writeFloat(this.ax);
            buf.writeFloat(this.ay);
            buf.writeFloat(this.az);
            buf.writeFloat(this.a);
            buf.writeFloat(this.b);
            buf.writeFloat(this.c);
        }

        public static EffectPackets.C2SFxEvent decode(FriendlyByteBuf buf) {
            int type = buf.readByte() & 255;
            double x = buf.readDouble();
            double y = buf.readDouble();
            double z = buf.readDouble();
            float ax = buf.readFloat();
            float ay = buf.readFloat();
            float az = buf.readFloat();
            float a = buf.readFloat();
            float b = buf.readFloat();
            float c = buf.readFloat();
            return new EffectPackets.C2SFxEvent(type, x, y, z, ax, ay, az, a, b, c);
        }

        public void handleServer(ServerPlayer from) {
            ContrailNetwork.broadcastExcept(
                    from,
                    new S2CFxEvent(
                            from.getId(),
                            this.type,
                            this.x,
                            this.y,
                            this.z,
                            this.ax,
                            this.ay,
                            this.az,
                            this.a,
                            this.b,
                            this.c));
        }
    }

    public record S2CFxEvent(
            int senderId,
            int event,
            double x,
            double y,
            double z,
            float ax,
            float ay,
            float az,
            float a,
            float b,
            float c)
            implements CustomPacketPayload {
        public static final Type<EffectPackets.S2CFxEvent> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath("superflight", "contrail/s2c_fx_event"));
        public static final StreamCodec<FriendlyByteBuf, EffectPackets.S2CFxEvent> CODEC =
                StreamCodec.of((buf, msg) -> msg.encode(buf), EffectPackets.S2CFxEvent::decode);

        @Override
        public Type<EffectPackets.S2CFxEvent> type() {
            return TYPE;
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(this.senderId);
            buf.writeByte(this.event);
            buf.writeDouble(this.x);
            buf.writeDouble(this.y);
            buf.writeDouble(this.z);
            buf.writeFloat(this.ax);
            buf.writeFloat(this.ay);
            buf.writeFloat(this.az);
            buf.writeFloat(this.a);
            buf.writeFloat(this.b);
            buf.writeFloat(this.c);
        }

        public static EffectPackets.S2CFxEvent decode(FriendlyByteBuf buf) {
            int senderId = buf.readVarInt();
            int type = buf.readByte() & 255;
            double x = buf.readDouble();
            double y = buf.readDouble();
            double z = buf.readDouble();
            float ax = buf.readFloat();
            float ay = buf.readFloat();
            float az = buf.readFloat();
            float a = buf.readFloat();
            float b = buf.readFloat();
            float c = buf.readFloat();
            return new EffectPackets.S2CFxEvent(senderId, type, x, y, z, ax, ay, az, a, b, c);
        }
    }
}
