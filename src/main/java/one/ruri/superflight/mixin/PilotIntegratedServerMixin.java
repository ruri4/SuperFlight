package one.ruri.superflight.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.MinecraftServer;
import one.ruri.superflight.server.world.skip.PilotChunkRadius;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(IntegratedServer.class)
public class PilotIntegratedServerMixin {
    @Redirect(
            method = "tickServer",
            at =
                    @At(
                            value = "INVOKE",
                            ordinal = 0,
                            target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;"))
    private Object superflight$keepSharedViewDistance(OptionInstance<Integer> option) {
        if (PilotChunkRadius.isSuppressIntegratedViewSync()) {
            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            if (server != null) {
                return server.getPlayerList().getViewDistance();
            }
        }

        return option.get();
    }
}
