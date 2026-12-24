package one.ruri.superflight.network;

import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/** Flight head pose and state payload types. */
public final class HeadPackets {
    private HeadPackets() {}

    public static final class C2SHead implements CustomPacketPayload {
        public static final Type<HeadPackets.C2SHead> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath("superflight", "contrail/c2s_head"));
        public static final StreamCodec<FriendlyByteBuf, HeadPackets.C2SHead> CODEC =
                StreamCodec.of((buf, msg) -> msg.encode(buf), HeadPackets.C2SHead::decode);
        private final UUID playerId;
        private final double x;
        private final double y;
        private final double z;
        private final float yaw;
        private final float pitch;
        private final float qx;
        private final float qy;
        private final float qz;
        private final float qw;
        private final int flags;
        private final int fxFlags;
        private final int stage;
        private final float throttle;
        private final float plume;
        private final float reveal;
        private final float countdownProgress;
        private final float odElapsed;
        private final float odScale;
        private final float odCamDist;

        public C2SHead(
                UUID playerId,
                double x,
                double y,
                double z,
                float yaw,
                float pitch,
                float qx,
                float qy,
                float qz,
                float qw,
                int flags,
                int fxFlags,
                int stage,
                float throttle,
                float plume,
                float reveal,
                float countdownProgress,
                float odElapsed,
                float odScale,
                float odCamDist) {
            this.playerId = playerId;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.pitch = pitch;
            this.qx = qx;
            this.qy = qy;
            this.qz = qz;
            this.qw = qw;
            this.flags = flags;
            this.fxFlags = fxFlags;
            this.stage = stage;
            this.throttle = throttle;
            this.plume = plume;
            this.reveal = reveal;
            this.countdownProgress = countdownProgress;
            this.odElapsed = odElapsed;
            this.odScale = odScale;
            this.odCamDist = odCamDist;
        }

        @Override
        public Type<HeadPackets.C2SHead> type() {
            return TYPE;
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeUUID(this.playerId);
            buf.writeDouble(this.x);
            buf.writeDouble(this.y);
            buf.writeDouble(this.z);
            buf.writeFloat(this.yaw);
            buf.writeFloat(this.pitch);
            buf.writeFloat(this.qx);
            buf.writeFloat(this.qy);
            buf.writeFloat(this.qz);
            buf.writeFloat(this.qw);
            buf.writeByte(this.flags);
            buf.writeByte(this.fxFlags);
            buf.writeByte(this.stage);
            buf.writeFloat(this.throttle);
            buf.writeFloat(this.plume);
            buf.writeFloat(this.reveal);
            buf.writeFloat(this.countdownProgress);
            buf.writeFloat(this.odElapsed);
            buf.writeFloat(this.odScale);
            buf.writeFloat(this.odCamDist);
        }

        public static HeadPackets.C2SHead decode(FriendlyByteBuf buf) {
            UUID playerId = buf.readUUID();
            double x = buf.readDouble();
            double y = buf.readDouble();
            double z = buf.readDouble();
            float yaw = buf.readFloat();
            float pitch = buf.readFloat();
            float qx = buf.readFloat();
            float qy = buf.readFloat();
            float qz = buf.readFloat();
            float qw = buf.readFloat();
            int flags = buf.readByte() & 255;
            int fxFlags = buf.readByte() & 255;
            int stage = buf.readByte() & 255;
            float throttle = buf.readFloat();
            float plume = buf.readFloat();
            float reveal = buf.readFloat();
            float countdownProgress = buf.readFloat();
            float odElapsed = buf.readFloat();
            float odScale = buf.readFloat();
            float odCamDist = buf.readFloat();
            return new HeadPackets.C2SHead(
                    playerId,
                    x,
                    y,
                    z,
                    yaw,
                    pitch,
                    qx,
                    qy,
                    qz,
                    qw,
                    flags,
                    fxFlags,
                    stage,
                    throttle,
                    plume,
                    reveal,
                    countdownProgress,
                    odElapsed,
                    odScale,
                    odCamDist);
        }

        public void handleServer(ServerPlayer from) {
            ContrailNetwork.broadcastExcept(
                    from,
                    new S2CHead(
                            from.getId(),
                            this.playerId,
                            this.x,
                            this.y,
                            this.z,
                            this.yaw,
                            this.pitch,
                            this.qx,
                            this.qy,
                            this.qz,
                            this.qw,
                            this.flags,
                            this.fxFlags,
                            this.stage,
                            this.throttle,
                            this.plume,
                            this.reveal,
                            this.countdownProgress,
                            this.odElapsed,
                            this.odScale,
                            this.odCamDist));
        }
    }

    public record S2CHead(
            int senderId,
            UUID playerId,
            double x,
            double y,
            double z,
            float yaw,
            float pitch,
            float qx,
            float qy,
            float qz,
            float qw,
            int flags,
            int fxFlags,
            int stage,
            float throttle,
            float plume,
            float reveal,
            float countdownProgress,
            float odElapsed,
            float odScale,
            float odCamDist)
            implements CustomPacketPayload {
        public static final Type<HeadPackets.S2CHead> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath("superflight", "contrail/s2c_head"));
        public static final StreamCodec<FriendlyByteBuf, HeadPackets.S2CHead> CODEC =
                StreamCodec.of((buf, msg) -> msg.encode(buf), HeadPackets.S2CHead::decode);

        @Override
        public Type<HeadPackets.S2CHead> type() {
            return TYPE;
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(this.senderId);
            buf.writeUUID(this.playerId);
            buf.writeDouble(this.x);
            buf.writeDouble(this.y);
            buf.writeDouble(this.z);
            buf.writeFloat(this.yaw);
            buf.writeFloat(this.pitch);
            buf.writeFloat(this.qx);
            buf.writeFloat(this.qy);
            buf.writeFloat(this.qz);
            buf.writeFloat(this.qw);
            buf.writeByte(this.flags);
            buf.writeByte(this.fxFlags);
            buf.writeByte(this.stage);
            buf.writeFloat(this.throttle);
            buf.writeFloat(this.plume);
            buf.writeFloat(this.reveal);
            buf.writeFloat(this.countdownProgress);
            buf.writeFloat(this.odElapsed);
            buf.writeFloat(this.odScale);
            buf.writeFloat(this.odCamDist);
        }

        public static HeadPackets.S2CHead decode(FriendlyByteBuf buf) {
            int senderId = buf.readVarInt();
            UUID playerId = buf.readUUID();
            double x = buf.readDouble();
            double y = buf.readDouble();
            double z = buf.readDouble();
            float yaw = buf.readFloat();
            float pitch = buf.readFloat();
            float qx = buf.readFloat();
            float qy = buf.readFloat();
            float qz = buf.readFloat();
            float qw = buf.readFloat();
            int flags = buf.readByte() & 255;
            int fxFlags = buf.readByte() & 255;
            int stage = buf.readByte() & 255;
            float throttle = buf.readFloat();
            float plume = buf.readFloat();
            float reveal = buf.readFloat();
            float countdownProgress = buf.readFloat();
            float odElapsed = buf.readFloat();
            float odScale = buf.readFloat();
            float odCamDist = buf.readFloat();
            return new HeadPackets.S2CHead(
                    senderId,
                    playerId,
                    x,
                    y,
                    z,
                    yaw,
                    pitch,
                    qx,
                    qy,
                    qz,
                    qw,
                    flags,
                    fxFlags,
                    stage,
                    throttle,
                    plume,
                    reveal,
                    countdownProgress,
                    odElapsed,
                    odScale,
                    odCamDist);
        }
    }
}
