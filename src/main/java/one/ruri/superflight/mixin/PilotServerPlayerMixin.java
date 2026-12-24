package one.ruri.superflight.mixin;

import net.minecraft.server.level.ServerPlayer;
import one.ruri.superflight.server.world.skip.PilotServerPlayerAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerPlayer.class)
public abstract class PilotServerPlayerMixin implements PilotServerPlayerAccess {
    @Accessor("requestedViewDistance")
    @Override
    public abstract int superflight$getRequestedViewDistance();

    @Accessor("requestedViewDistance")
    @Override
    public abstract void superflight$setRequestedViewDistance(int distance);
}
