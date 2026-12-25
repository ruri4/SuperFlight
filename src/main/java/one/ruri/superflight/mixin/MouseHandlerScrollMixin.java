package one.ruri.superflight.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import one.ruri.superflight.client.flight.input.BindInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerScrollMixin {
    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void superflight$captureWheel(long window, double xOffset, double yOffset, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.player != null && mc.gui.screen() == null && mc.getWindow() != null) {
            if (window == mc.getWindow().handle()) {
                if (BindInput.onWheel(yOffset)) {
                    ci.cancel();
                }
            }
        }
    }
}
