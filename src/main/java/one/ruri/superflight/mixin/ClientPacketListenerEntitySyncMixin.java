package one.ruri.superflight.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.world.entity.Entity;
import one.ruri.superflight.client.render.remote.RemoteHeadSync;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerEntitySyncMixin {
    @Inject(method = "handleMoveEntity", at = @At("HEAD"), cancellable = true)
    private void superflight$ignoreStaleMove(ClientboundMoveEntityPacket packet, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        // HEAD also runs on the network thread, where level and sync state are unsafe to read.
        if (mc.isSameThread() && mc.level != null) {
            Entity entity = packet.getEntity(mc.level);
            if (RemoteHeadSync.shouldIgnore(entity)) {
                ci.cancel();
            }
        }
    }

    @Inject(method = "handleTeleportEntity", at = @At("HEAD"), cancellable = true)
    private void superflight$ignoreStaleTeleport(ClientboundTeleportEntityPacket packet, CallbackInfo ci) {
        if (Minecraft.getInstance().isSameThread() && RemoteHeadSync.isFresh(packet.id())) {
            ci.cancel();
        }
    }
}
