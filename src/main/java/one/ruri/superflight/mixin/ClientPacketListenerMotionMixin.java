package one.ruri.superflight.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import one.ruri.superflight.client.flight.elytra.ElytraPhysics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMotionMixin {
    @Inject(method = "handleSetEntityMotion", at = @At("HEAD"), cancellable = true)
    private void superflight$keepFlightVelocity(ClientboundSetEntityMotionPacket packet, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        // HEAD also runs on the network thread, where the player may not have an ID yet.
        if (!mc.isSameThread()) {
            return;
        }

        LocalPlayer player = mc.player;
        if (player != null && packet.id() == player.getId()) {
            if (ElytraPhysics.isHovering(player) || player.isFallFlying() && ElytraPhysics.wearingUnit(player)) {
                ci.cancel();
            }
        }
    }
}
