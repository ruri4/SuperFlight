package one.ruri.superflight.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import one.ruri.superflight.survival.guard.FloatingGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerFloatingGuardMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void superflight$noFloatingKickForTheUnit(CallbackInfo ci) {
        FloatingGuard.resetIfWearingCore(this);
    }
}
