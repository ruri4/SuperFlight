package one.ruri.superflight.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/** Flight audio cue and sonic boom payload types. */
public final class SoundPackets {
    private SoundPackets() {}

    public static final class C2SAudioCue implements CustomPacketPayload {
        public static final Type<SoundPackets.C2SAudioCue> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath("superflight", "contrail/c2s_audio_cue"));
        public static final StreamCodec<FriendlyByteBuf, SoundPackets.C2SAudioCue> CODEC =
                StreamCodec.of((buf, msg) -> msg.encode(buf), SoundPackets.C2SAudioCue::decode);
        private final int kind;
        private final double x;
        private final double y;
        private final double z;

        public C2SAudioCue(int kind, double x, double y, double z) {
            this.kind = kind;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        @Override
        public Type<SoundPackets.C2SAudioCue> type() {
            return TYPE;
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeByte(this.kind);
            buf.writeDouble(this.x);
            buf.writeDouble(this.y);
            buf.writeDouble(this.z);
        }

        public static SoundPackets.C2SAudioCue decode(FriendlyByteBuf buf) {
            return new SoundPackets.C2SAudioCue(
                    buf.readByte() & 255, buf.readDouble(), buf.readDouble(), buf.readDouble());
        }

        public void handleServer(ServerPlayer from) {
            ContrailNetwork.broadcastExcept(from, new S2CAudioCue(from.getId(), this.kind, this.x, this.y, this.z));
        }
    }

    public static final class C2SSonicBoom implements CustomPacketPayload {
        public static final Type<SoundPackets.C2SSonicBoom> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath("superflight", "contrail/c2s_sonic_boom"));
        public static final StreamCodec<FriendlyByteBuf, SoundPackets.C2SSonicBoom> CODEC =
                StreamCodec.of((buf, msg) -> msg.encode(buf), SoundPackets.C2SSonicBoom::decode);
        private final double x;
        private final double y;
        private final double z;
        private final float speed;

        public C2SSonicBoom(double x, double y, double z, float speed) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.speed = speed;
        }

        @Override
        public Type<SoundPackets.C2SSonicBoom> type() {
            return TYPE;
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeDouble(this.x);
            buf.writeDouble(this.y);
            buf.writeDouble(this.z);
            buf.writeFloat(this.speed);
        }

        public static SoundPackets.C2SSonicBoom decode(FriendlyByteBuf buf) {
            return new SoundPackets.C2SSonicBoom(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat());
        }

        public void handleServer(ServerPlayer from) {
            ContrailNetwork.broadcastExcept(from, new S2CSonicBoom(from.getId(), this.x, this.y, this.z, this.speed));
        }
    }

    public record S2CAudioCue(int senderId, int kind, double x, double y, double z) implements CustomPacketPayload {
        public static final Type<SoundPackets.S2CAudioCue> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath("superflight", "contrail/s2c_audio_cue"));
        public static final StreamCodec<FriendlyByteBuf, SoundPackets.S2CAudioCue> CODEC =
                StreamCodec.of((buf, msg) -> msg.encode(buf), SoundPackets.S2CAudioCue::decode);

        @Override
        public Type<SoundPackets.S2CAudioCue> type() {
            return TYPE;
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(this.senderId);
            buf.writeByte(this.kind);
            buf.writeDouble(this.x);
            buf.writeDouble(this.y);
            buf.writeDouble(this.z);
        }

        public static SoundPackets.S2CAudioCue decode(FriendlyByteBuf buf) {
            return new SoundPackets.S2CAudioCue(
                    buf.readVarInt(), buf.readByte() & 255, buf.readDouble(), buf.readDouble(), buf.readDouble());
        }
    }

    public record S2CSonicBoom(int senderId, double x, double y, double z, float speed) implements CustomPacketPayload {
        public static final Type<SoundPackets.S2CSonicBoom> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath("superflight", "contrail/s2c_sonic_boom"));
        public static final StreamCodec<FriendlyByteBuf, SoundPackets.S2CSonicBoom> CODEC =
                StreamCodec.of((buf, msg) -> msg.encode(buf), SoundPackets.S2CSonicBoom::decode);

        @Override
        public Type<SoundPackets.S2CSonicBoom> type() {
            return TYPE;
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(this.senderId);
            buf.writeDouble(this.x);
            buf.writeDouble(this.y);
            buf.writeDouble(this.z);
            buf.writeFloat(this.speed);
        }

        public static SoundPackets.S2CSonicBoom decode(FriendlyByteBuf buf) {
            return new SoundPackets.S2CSonicBoom(
                    buf.readVarInt(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat());
        }
    }
}
