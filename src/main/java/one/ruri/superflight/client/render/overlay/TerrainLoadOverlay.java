package one.ruri.superflight.client.render.overlay;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import one.ruri.superflight.client.camera.CameraController;
import one.ruri.superflight.client.flight.attitude.RealisticFlight;
import one.ruri.superflight.config.client.EffectSettings;

public class TerrainLoadOverlay {

    public static boolean hideVanillaCrosshair() {
        Minecraft mc = Minecraft.getInstance();
        if (CameraController.isActive()) {
            return true;
        }

        boolean hideInFlight = EffectSettings.HIDE_CROSSHAIR_IN_FLIGHT.get();
        return hideInFlight && RealisticFlight.isRealisticFlying(mc.player);
    }

    public static void onRenderCrosshairPre(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {}
}
