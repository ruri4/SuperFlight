package one.ruri.superflight.survival;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public record OperatorMessage(boolean operator, boolean tuning, int cheats) implements CustomPacketPayload {
    public static final Type<OperatorMessage> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("superflight", "survival/operator"));
    public static final StreamCodec<FriendlyByteBuf, OperatorMessage> CODEC =
            StreamCodec.of((buf, msg) -> msg.encode(buf), OperatorMessage::decode);

    static OperatorMessage of(ServerPlayer player) {
        return new OperatorMessage(
                OperatorControls.isOperator(player),
                OperatorControls.canTune(player),
                OperatorControls.cheatMask(player));
    }

    @Override
    public Type<OperatorMessage> type() {
        return TYPE;
    }

    private void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(this.operator);
        buf.writeBoolean(this.tuning);
        buf.writeVarInt(this.cheats);
    }

    private static OperatorMessage decode(FriendlyByteBuf buf) {
        return new OperatorMessage(buf.readBoolean(), buf.readBoolean(), buf.readVarInt());
    }

    public void applyClient() {
        OperatorClientState.update(this.operator, this.tuning, this.cheats);
    }
}
