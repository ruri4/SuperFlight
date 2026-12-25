package one.ruri.superflight.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.screens.Screen;
import one.ruri.superflight.client.camera.CameraController;
import one.ruri.superflight.client.hud.UiSpecRenderer;
import one.ruri.superflight.client.hud.radar.RadarHudRenderer;
import one.ruri.superflight.client.hud.vanilla.VanillaHudRenderer;
import one.ruri.superflight.client.render.contrail.ContrailRenderer;
import one.ruri.superflight.client.render.overlay.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public class GuiRenderMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void superflight$hudPre(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        DeltaTracker deltaTracker = Minecraft.getInstance().getDeltaTracker();
        TerrainLoadOverlay.onRenderCrosshairPre(graphics, deltaTracker);
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void superflight$hudPost(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        DeltaTracker deltaTracker = mc.getDeltaTracker();
        ContrailRenderer.onRenderHotbarPost(graphics, deltaTracker);
        // Pause menus on servers do not pause the game, so the screen type is checked instead of isPaused().
        Screen screen = mc.gui.screen();
        if (screen != null && screen.isPauseScreen()) {
            return;
        }

        SpeedLinesOverlay.onRenderHotbarPost(graphics, deltaTracker);
        UiSpecRenderer.onRenderHotbarPost(graphics, deltaTracker);
        VanillaHudRenderer.onRenderHotbarPost(graphics, deltaTracker);
        RadarHudRenderer.onRenderGuiPost(graphics, deltaTracker);
        CameraController.onRenderGuiPost(graphics, deltaTracker);
        RingOverlay.onRenderGuiPost(graphics, deltaTracker);
        CountdownOverlay.onRenderGuiPost(graphics, deltaTracker);
    }
}
