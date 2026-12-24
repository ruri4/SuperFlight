package one.ruri.superflight.mixin;

import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerPlayer;
import one.ruri.superflight.server.world.skip.PilotChunkTrackingInvoker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ChunkMap.class)
public abstract class PilotChunkTrackingMixin implements PilotChunkTrackingInvoker {
    @Invoker("updatePlayerStatus")
    @Override
    public abstract void superflight$updatePlayerStatus(ServerPlayer player, boolean added);
}
