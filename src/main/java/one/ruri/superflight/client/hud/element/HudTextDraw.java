package one.ruri.superflight.client.hud.element;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.client.hud.HudFx;
import one.ruri.superflight.client.hud.frame.*;
import one.ruri.superflight.client.hud.spec.UiSpec;
import one.ruri.superflight.client.hud.text.HudText;
import one.ruri.superflight.client.hud.text.MsdfFont;
import one.ruri.superflight.client.theme.Theme;

/** Resolves text element colors and draws chips, affixes, bars and text glyphs. */
final class HudTextDraw {
    record Layout(
            float x,
            float y,
            float baseline,
            float width,
            float pixelSize,
            float sizeRatio,
            float suffixPixel,
            float machPrefixWidth,
            boolean machUnitPrefix,
            boolean brakeElement,
            HudIdle.IdleSlot idle,
            float alpha,
            int color) {}

    private HudTextDraw() {}

    static int resolveColor(UiSpec.Element element, HudIdle.IdleSlot idle, float brakeAlpha, float alpha) {
        int color = idle != null
                ? HudDepth.withDepthAlphaKeep(Theme.remap(element.color), alpha * brakeAlpha)
                : HudDepth.withDepthAlpha(Theme.remap(element.color), alpha * brakeAlpha);
        if ("charge_state".equals(element.effect)) {
            color = HudDepth.withDepthAlpha(HudColors.chargeColor(), 1.0F);
        }

        if ("vertical_state".equals(element.effect)) {
            color = HudDepth.withDepthAlpha(HudColors.verticalColor(), 1.0F);
        }

        if ("terrain_warning".equals(element.effect)) {
            color = HudDepth.withDepthAlpha(HudColors.terrainWarningColor(), 1.0F);
        }

        if ("chunk_state".equals(element.effect)) {
            color = HudDepth.withDepthAlphaKeep(HudColors.chunkColor(), 1.0F);
        }

        if ("lock_state".equals(element.effect)) {
            color = HudDepth.withDepthAlpha(HudColors.lockColor(), 1.0F);
        }

        if ("od_state".equals(element.effect)) {
            color = HudDepth.withDepthAlpha(HudColors.odColor(), 1.0F);
        }

        if ("fuel_warning".equals(element.effect)) {
            color = HudDepth.withDepthAlpha(HudColors.fuelWarningColor(), 1.0F);
        }

        if (idle == null
                && (element.bind.startsWith("fuel.")
                        || element.bind.startsWith("attitude.heading")
                        || element.bind.startsWith("attitude.slip"))) {
            color = HudDepth.withDepthAlpha(color, HudDepth.instrumentFade());
        }

        if ("fuel.percent".equals(element.bind)) {
            int fuelLevel = HudColors.fuelLevelRgb();
            if (fuelLevel != 0) {
                color = HudDepth.withDepthAlphaKeep(0xFF000000 | fuelLevel, alpha);
            }
        }

        return color;
    }

    static void draw(
            GuiGraphicsExtractor graphics,
            Font font,
            LocalPlayer player,
            UiSpec.Element element,
            String text,
            Layout layout,
            int w,
            int h) {
        float x = layout.x();
        float y = layout.y();
        float baseline = layout.baseline();
        float width = layout.width();
        float pixelSize = layout.pixelSize();
        float sizeRatio = layout.sizeRatio();
        float suffixPixel = layout.suffixPixel();
        float machPrefixWidth = layout.machPrefixWidth();
        boolean machUnitPrefix = layout.machUnitPrefix();
        boolean brakeElement = layout.brakeElement();
        HudIdle.IdleSlot idle = layout.idle();
        float alpha = layout.alpha();
        int color = layout.color();

        if ("od_state".equals(element.effect)) {
            HudOverdrive.drawOdChip(graphics, x, baseline, width, pixelSize, sizeRatio);
        } else if (("brake_flash".equals(element.effect)
                || "chunk_state".equals(element.effect)
                || "vertical_state".equals(element.effect)
                || "fuel_warning".equals(element.effect)
                || "terrain_warning".equals(element.effect)
                || "lock_state".equals(element.effect) && !"speed_lock_value".equals(element.name))) {
            HudChips.drawStatusChip(graphics, element, player, x, baseline, width, pixelSize, sizeRatio, color, w, h);
        }

        if (machUnitPrefix) {
            float machPrefixPixel = element.suffixSize * sizeRatio;
            int machPrefixColor = idle != null
                    ? HudDepth.withDepthAlphaKeep(Theme.remap(element.suffixColor), alpha)
                    : HudDepth.withDepthAlpha(Theme.remap(element.suffixColor), alpha);
            if (!MsdfFont.draw(graphics, "M ", x, baseline, machPrefixPixel, machPrefixColor)) {
                HudText.drawScaledFont(
                        graphics,
                        font,
                        "M ",
                        Math.round(x),
                        Math.round(baseline - machPrefixPixel * 0.84F),
                        machPrefixPixel / 8.0F,
                        machPrefixColor,
                        element.font);
            }

            x += machPrefixWidth;
        }

        HudReadouts.EDIT_BOXES.put(element, new float[] {x, y, width, pixelSize, baseline});
        if (!element.suffix.isEmpty() && !machUnitPrefix) {
            float sx = x + width + 3.0F * sizeRatio;
            String suffixText = HudReadouts.unitSuffix(element.suffix);
            int suffixColor = idle != null
                    ? HudDepth.withDepthAlphaKeep(Theme.remap(element.suffixColor), alpha)
                    : HudDepth.withDepthAlpha(Theme.remap(element.suffixColor), alpha);
            if (!MsdfFont.draw(graphics, suffixText, sx, baseline, suffixPixel, suffixColor)) {
                float suffixScale = suffixPixel / 8.0F;
                HudText.drawScaledFont(
                        graphics,
                        font,
                        suffixText,
                        Math.round(sx),
                        Math.round(baseline - suffixPixel * 0.84F),
                        suffixScale,
                        suffixColor,
                        element.font);
            }
        }

        if (element.type.equals("rect")) {
            int rw = Math.round(element.width);
            int rh = Math.round(pixelSize);
            HudReadouts.EDIT_BOXES.put(element, new float[] {x, y, width, rh, y + rh});
            graphics.fill(Math.round(x), Math.round(y), Math.round(x) + rw, Math.round(y) + rh, HudFx.fill(color));
        } else if (element.type.equals("bar")) {
            graphics.fill(
                    (int) x,
                    (int) y,
                    (int) (x + width + element.width),
                    (int) (y + Math.max(1.0F, pixelSize / 4.0F)),
                    HudFx.fill(color));
        } else {
            boolean tintFree = brakeElement
                    || "charge_state".equals(element.effect)
                    || "vertical_state".equals(element.effect)
                    || "terrain_warning".equals(element.effect)
                    || "lock_state".equals(element.effect)
                    || "fuel_warning".equals(element.effect);
            boolean flowFree = "od_state".equals(element.effect);
            boolean drawn = tintFree
                    ? MsdfFont.drawTintFree(graphics, text, x, baseline, pixelSize, color)
                    : (flowFree
                            ? MsdfFont.drawFlowFree(graphics, text, x, baseline, pixelSize, color)
                            : MsdfFont.draw(graphics, text, x, baseline, pixelSize, color));
            if (!drawn) {
                HudText.drawScaledFont(
                        graphics, font, text, Math.round(x), Math.round(y), pixelSize / 8.0F, color, element.font);
            }
        }
    }
}
