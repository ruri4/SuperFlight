package one.ruri.superflight.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerGamePacketListenerImpl.class)
public interface ServerMoveBookkeepingAccessor {
    @Accessor("firstGoodX")
    void superflight$setFirstGoodX(double value);

    @Accessor("firstGoodY")
    void superflight$setFirstGoodY(double value);

    @Accessor("firstGoodZ")
    void superflight$setFirstGoodZ(double value);

    @Accessor("lastGoodX")
    void superflight$setLastGoodX(double value);

    @Accessor("lastGoodY")
    void superflight$setLastGoodY(double value);

    @Accessor("lastGoodZ")
    void superflight$setLastGoodZ(double value);
}
