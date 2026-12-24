package one.ruri.superflight.mixin;

import net.minecraft.world.entity.Entity;
import one.ruri.superflight.client.camera.CameraController;
import one.ruri.superflight.client.flight.BorderDash;
import one.ruri.superflight.client.flight.FlightFeel;
import one.ruri.superflight.client.flight.RealisticFlight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public class EntityTurnMixin {
    @Inject(method = "turn", at = @At("HEAD"), cancellable = true)
    private void superflight$orbitCameraTurn(double yRot, double xRot, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (BorderDash.isLocked()) {
            ci.cancel();
        } else {
            if (CameraController.captureTurn(self, yRot, xRot)
                    || FlightFeel.captureTurn(self, yRot, xRot)
                    || RealisticFlight.captureTurn(self, yRot, xRot)) {
                ci.cancel();
            }
        }
    }
}
