package one.ruri.superflight.client.hud.element;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import one.ruri.superflight.client.hud.frame.HudReadouts;
import one.ruri.superflight.client.hud.shape.HudShape;
import one.ruri.superflight.client.hud.spec.UiSpec;
import one.ruri.superflight.client.theme.Theme;

/** Renders rounded HUD shape elements and records their edit bounds. */
public final class HudShapeElement {
    private HudShapeElement() {}

    public static void render(GuiGraphicsExtractor graphics, UiSpec.Element element, int w, int h) {
        float shapeWidth = element.width > 0.0F ? element.width : 120.0F;
        float shapeHeight = element.size > 0.0F ? element.size : 40.0F;

        int shapeAnchorX = switch (element.anchor) {
            case "TOP_LEFT", "LEFT_CENTER", "BOTTOM_LEFT" -> 0;
            case "TOP_RIGHT", "RIGHT_CENTER", "BOTTOM_RIGHT" -> w;
            default -> w / 2;
        };

        int shapeAnchorY = switch (element.anchor) {
            case "TOP_LEFT", "TOP_CENTER", "TOP_RIGHT" -> 0;
            case "BOTTOM_LEFT", "BOTTOM_CENTER", "BOTTOM_RIGHT" -> h;
            default -> h / 2;
        };
        float shapeX = shapeAnchorX + element.marginX;
        float shapeY = shapeAnchorY + element.marginY;

        shapeX += switch (element.align) {
            case "right" -> -shapeWidth;
            case "center" -> -shapeWidth / 2.0F;
            default -> 0.0F;
        };
        float shapeSeconds = (float) (System.currentTimeMillis() % 1000000L) / 1000.0F;
        float shapeProgress = element.progress;
        if (!element.progressBind.isEmpty()) {
            float max = element.progressMax > 1.0E-4F ? element.progressMax : 1000.0F;
            shapeProgress = (float) Math.max(0.0, Math.min(1.0, HudReadouts.numericValue(element.progressBind) / max));
        }

        HudReadouts.EDIT_BOXES.put(element, new float[] {shapeX, shapeY, shapeWidth, shapeHeight, shapeY});
        HudShape.roundedBox(
                graphics,
                shapeX,
                shapeY,
                shapeWidth,
                shapeHeight,
                element.ringRadius,
                Theme.remap(element.fillColor),
                Theme.remap(element.strokeColor),
                element.strokeThickness,
                Theme.remap(element.glowColor),
                element.glowWidth,
                shapeProgress,
                element.sweepAmount,
                element.ringSpeed,
                element.ringTail,
                shapeSeconds);
    }
}
