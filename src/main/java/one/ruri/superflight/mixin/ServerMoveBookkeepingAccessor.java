package one.ruri.superflight.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerGamePacketListenerImpl.class)
public interface ServerMoveBookkeepingAccessor {
    @Accessor("firstGoodX")
    void superflight$setFirstGoodX(double var1);

    @Accessor("firstGoodY")
    void superflight$setFirstGoodY(double var1);

    @Accessor("firstGoodZ")
    void superflight$setFirstGoodZ(double var1);

    @Accessor("lastGoodX")
    void superflight$setLastGoodX(double var1);

    @Accessor("lastGoodY")
    void superflight$setLastGoodY(double var1);

    @Accessor("lastGoodZ")
    void superflight$setLastGoodZ(double var1);
}
