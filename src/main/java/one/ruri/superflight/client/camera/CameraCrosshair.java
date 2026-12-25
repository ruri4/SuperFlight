package one.ruri.superflight.client.camera;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import one.ruri.superflight.client.hud.UiScale;
import one.ruri.superflight.client.hud.UiSkin;
import one.ruri.superflight.client.hud.shape.HudRing;
import one.ruri.superflight.config.client.EffectSettings;

/** Draws the shoulder-view crosshair or aim ring on the HUD. */
final class CameraCrosshair {
    private static final Identifier CROSSHAIR_SPRITE = Identifier.fromNamespaceAndPath("minecraft", "hud/crosshair");

    private CameraCrosshair() {}

    static void draw(GuiGraphicsExtractor graphics, Minecraft mc) {
        if (CameraController.mode == 1) {
            if (mc.player != null && mc.gui != null && !mc.gui.hud.isHidden() && mc.gui.screen() == null) {
                if (mc.player.isFallFlying()) {
                    boolean hideInFlight = EffectSettings.HIDE_CROSSHAIR_IN_FLIGHT.get();
                    if (hideInFlight) {
                        return;
                    }
                }

                GuiGraphicsExtractor hud = graphics;
                int width = mc.getWindow().getGuiScaledWidth();
                int height = mc.getWindow().getGuiScaledHeight();
                double[] aim = AimReticle.aimScreenPoint(mc, width, height);
                int aimX = (int) Math.round(Math.max(8.0, Math.min(width - 9.0, aim[0])));
                int aimY = (int) Math.round(Math.max(8.0, Math.min(height - 9.0, aim[1])));
                float hudScale = UiScale.hud(width, height);
                float originX = (width - 854.0F * hudScale) * 0.5F;
                float originY = height - 480.0F * hudScale;
                float stageX = (aimX - originX) / hudScale;
                float stageY = (aimY - originY) / hudScale;
                UiScale.pushHud(hud, width, height);
                if (UiSkin.vanilla()) {
                    hud.blitSprite(
                            GuiPipeline.CROSSHAIR,
                            CROSSHAIR_SPRITE,
                            Math.round(stageX) - 7,
                            Math.round(stageY) - 7,
                            15,
                            15);
                } else if (HudRing.available()) {
                    int color = 0xFF000000 | UiSkin.textRgb() & 16777215;
                    HudRing.draw(
                            hud, stageX - 3.5F, stageY - 3.5F, 7.0F, 7.0F, 3.0F, 0.9F, color, 1.0F, 0.0F, 0.0F, 0.0F);
                } else {
                    AimReticle.drawAimCircle(hud, Math.round(stageX), Math.round(stageY), 3);
                }

                UiScale.popHud(hud);
            }
        }
    }
}
