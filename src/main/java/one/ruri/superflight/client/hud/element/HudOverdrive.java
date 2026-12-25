package one.ruri.superflight.client.hud.element;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import one.ruri.superflight.client.hud.frame.*;
import one.ruri.superflight.client.hud.shape.HudOd;
import one.ruri.superflight.client.hud.spec.UiSpec;
import one.ruri.superflight.client.theme.Theme;

/** Overdrive charge bar and status chip rendering. */
public final class HudOverdrive {
    private HudOverdrive() {}

    public static void renderOd(GuiGraphicsExtractor graphics, UiSpec.Element element, int w, int h) {
        if (HudOd.available() && !(HudOverdriveState.odOpen <= 0.002F)) {
            int anchorX = switch (element.anchor) {
                case "TOP_LEFT", "LEFT_CENTER", "BOTTOM_LEFT" -> 0;
                case "TOP_RIGHT", "RIGHT_CENTER", "BOTTOM_RIGHT" -> w;
                default -> w / 2;
            };

            int anchorY = switch (element.anchor) {
                case "TOP_LEFT", "TOP_CENTER", "TOP_RIGHT" -> 0;
                case "BOTTOM_LEFT", "BOTTOM_CENTER", "BOTTOM_RIGHT" -> h;
                default -> h / 2;
            };
            float cx = HudDepth.dollyPos(anchorX + element.marginX, w / 2.0F);
            float cy = HudDepth.dollyPos(anchorY + element.marginY, h / 2.0F);
            float dolly = HudDepth.hudDolly();
            float halfW = Math.max(3.0F, (element.width > 0.0F ? element.width : 116.0F) * 0.5F * dolly);
            float halfH = Math.max(3.0F, (element.size > 0.0F ? element.size : 20.0F) * 0.5F * dolly);
            int rgb = HudColors.odRgb();

            HudOd.draw(
                    graphics,
                    cx,
                    cy,
                    halfW,
                    halfH,
                    HudDepth.withDepthAlpha(0xFF000000 | rgb, HudDepth.hudBootFade()),
                    HudDepth.withDepthAlpha(
                            switch (HudOverdriveState.odState) {
                                case 2 -> {
                                    int specRgb = Theme.remap(element.ringColor != 0 ? element.ringColor : 8374783)
                                            & 16777215;
                                    yield -1711276032 | specRgb;
                                }
                                case 3 -> -1476395008 | Theme.remap(-1) & 16777215;
                                case 4 -> Math.round(224.0F * HudOverdriveState.odBlink) << 24 | 16734490;
                                case 5 -> Math.round(160.0F * HudOverdriveState.odBlink) << 24 | 16747068;
                                default -> 1711276032 | Theme.remap(-1) & 16777215;
                            },
                            HudDepth.hudBootFade()),
                    element.borderWidth > 0.0F ? element.borderWidth : 1.2F,
                    4.0F,
                    HudOverdriveState.odFill,
                    HudOverdriveState.odOpen,
                    HudOverdriveState.odBlink,
                    HudFrame.frameShakeX,
                    HudFrame.frameShakeY,
                    0.0F,
                    HudFrame.frameRed,
                    HudFrame.frameGlitch,
                    HudFrame.warpGrade,
                    HudEase.seconds());
        }
    }

    static void drawOdChip(
            GuiGraphicsExtractor graphics, float x, float baseline, float width, float pixelSize, float sizeRatio) {
        if (HudOd.available() && HudOverdriveState.odState != 0 && !(width <= 0.0F)) {
            float halfW = width * 0.5F + 5.0F * sizeRatio;
            float halfH = pixelSize * 0.5F + 2.2F * sizeRatio;
            int chipColor = HudColors.odColor();
            float chipAlpha = 1.0F;
            if (HudOverdriveState.odState == 4) {
                chipColor = -42726;
                chipAlpha = 1.0F;
            }

            HudChips.drawChip(
                    graphics,
                    x + width * 0.5F,
                    baseline - pixelSize * 0.34F,
                    halfW,
                    halfH,
                    chipColor,
                    chipAlpha,
                    false,
                    true,
                    true);
        }
    }
}
