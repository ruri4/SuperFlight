package one.ruri.superflight.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import one.ruri.superflight.client.render.overlay.TerrainLoadOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public class GuiCrosshairMixin {
    @Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
    private void superflight$hideVanillaCrosshair(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (TerrainLoadOverlay.hideVanillaCrosshair()) {
            ci.cancel();
        }
    }
}
