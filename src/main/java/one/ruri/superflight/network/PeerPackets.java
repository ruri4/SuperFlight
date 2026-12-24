package one.ruri.superflight.network;

import java.util.Arrays;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import one.ruri.superflight.server.world.skip.PeerBridgeServer;

/** Peer bridge request, reply, and path height payload types. */
public final class PeerPackets {
    private PeerPackets() {}

    public static final class C2SPathHeights implements CustomPacketPayload {
        public static final Type<PeerPackets.C2SPathHeights> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath("superflight", "contrail/c2s_path_heights"));
        public static final StreamCodec<FriendlyByteBuf, PeerPackets.C2SPathHeights> CODEC =
                StreamCodec.of((buf, msg) -> msg.encode(buf), PeerPackets.C2SPathHeights::decode);
        private final int count;
        private final int[] xs;
        private final int[] zs;

        public C2SPathHeights(int[] xs, int[] zs) {
            this.count = Math.min(xs.length, zs.length);
            this.xs = Arrays.copyOf(xs, this.count);
            this.zs = Arrays.copyOf(zs, this.count);
        }

        @Override
        public Type<PeerPackets.C2SPathHeights> type() {
            return TYPE;
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(this.count);

            for (int i = 0; i < this.count; i++) {
                buf.writeVarInt(this.xs[i]);
                buf.writeVarInt(this.zs[i]);
            }
        }

        public static PeerPackets.C2SPathHeights decode(FriendlyByteBuf buf) {
            int count = Math.min(32, Math.max(0, buf.readVarInt()));
            int[] xs = new int[count];
            int[] zs = new int[count];

            for (int i = 0; i < count; i++) {
                xs[i] = buf.readVarInt();
                zs[i] = buf.readVarInt();
            }

            return new PeerPackets.C2SPathHeights(xs, zs);
        }

        public void handleServer(ServerPlayer from) {
            PeerBridgeServer.handlePathHeights(from, this.xs, this.zs);
        }
    }

    public static final class C2SPeerRequest implements CustomPacketPayload {
        public static final Type<PeerPackets.C2SPeerRequest> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath("superflight", "contrail/c2s_peer_request"));
        public static final StreamCodec<FriendlyByteBuf, PeerPackets.C2SPeerRequest> CODEC =
                StreamCodec.of((buf, msg) -> msg.encode(buf), PeerPackets.C2SPeerRequest::decode);
        private final int seq;
        private final int op;
        private final double x;
        private final double y;
        private final double z;
        private final float yaw;
        private final float pitch;
        private final int a;
        private final int b;

        public C2SPeerRequest(int seq, int op, double x, double y, double z, float yaw, float pitch, int a, int b) {
            this.seq = seq;
            this.op = op;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.pitch = pitch;
            this.a = a;
            this.b = b;
        }

        @Override
        public Type<PeerPackets.C2SPeerRequest> type() {
            return TYPE;
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(this.seq);
            buf.writeByte(this.op);
            buf.writeDouble(this.x);
            buf.writeDouble(this.y);
            buf.writeDouble(this.z);
            buf.writeFloat(this.yaw);
            buf.writeFloat(this.pitch);
            buf.writeVarInt(this.a);
            buf.writeVarInt(this.b);
        }

        public static PeerPackets.C2SPeerRequest decode(FriendlyByteBuf buf) {
            return new PeerPackets.C2SPeerRequest(
                    buf.readVarInt(),
                    buf.readByte() & 255,
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readVarInt(),
                    buf.readVarInt());
        }

        public void handleServer(ServerPlayer from) {
            PeerBridgeServer.handleRequest(
                    from, this.seq, this.op, this.x, this.y, this.z, this.yaw, this.pitch, this.a, this.b);
        }
    }

    // Arrays only carry packet data, and this record is never compared or used as a key.
    @SuppressWarnings("ArrayRecordComponent")
    public record S2CPathHeights(int[] xs, int[] zs, int[] hs) implements CustomPacketPayload {
        public static final Type<PeerPackets.S2CPathHeights> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath("superflight", "contrail/s2c_path_heights"));
        public static final StreamCodec<FriendlyByteBuf, PeerPackets.S2CPathHeights> CODEC =
                StreamCodec.of((buf, msg) -> msg.encode(buf), PeerPackets.S2CPathHeights::decode);

        public S2CPathHeights {
            int count = Math.min(Math.min(xs.length, zs.length), hs.length);
            xs = Arrays.copyOf(xs, count);
            zs = Arrays.copyOf(zs, count);
            hs = Arrays.copyOf(hs, count);
        }

        @Override
        public Type<PeerPackets.S2CPathHeights> type() {
            return TYPE;
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(this.xs.length);

            for (int i = 0; i < this.xs.length; i++) {
                buf.writeVarInt(this.xs[i]);
                buf.writeVarInt(this.zs[i]);
                buf.writeVarInt(this.hs[i]);
            }
        }

        public static PeerPackets.S2CPathHeights decode(FriendlyByteBuf buf) {
            int count = Math.min(32, Math.max(0, buf.readVarInt()));
            int[] xs = new int[count];
            int[] zs = new int[count];
            int[] hs = new int[count];

            for (int i = 0; i < count; i++) {
                xs[i] = buf.readVarInt();
                zs[i] = buf.readVarInt();
                hs[i] = buf.readVarInt();
            }

            return new PeerPackets.S2CPathHeights(xs, zs, hs);
        }
    }

    public record S2CPeerReply(int seq, int op, int status, int i1, int i2, int i3) implements CustomPacketPayload {
        public static final Type<PeerPackets.S2CPeerReply> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath("superflight", "contrail/s2c_peer_reply"));
        public static final StreamCodec<FriendlyByteBuf, PeerPackets.S2CPeerReply> CODEC =
                StreamCodec.of((buf, msg) -> msg.encode(buf), PeerPackets.S2CPeerReply::decode);

        @Override
        public Type<PeerPackets.S2CPeerReply> type() {
            return TYPE;
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(this.seq);
            buf.writeByte(this.op);
            buf.writeByte(this.status);
            buf.writeVarInt(this.i1);
            buf.writeVarInt(this.i2);
            buf.writeVarInt(this.i3);
        }

        public static PeerPackets.S2CPeerReply decode(FriendlyByteBuf buf) {
            return new PeerPackets.S2CPeerReply(
                    buf.readVarInt(),
                    buf.readByte() & 255,
                    buf.readByte() & 255,
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt());
        }
    }
}
