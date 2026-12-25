package one.ruri.superflight.client.hud.element;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.client.flight.boost.BoostFuelGate;
import one.ruri.superflight.client.flight.state.FlightState;
import one.ruri.superflight.client.hud.frame.*;
import one.ruri.superflight.client.hud.shape.HudOd;
import one.ruri.superflight.client.hud.spec.UiSpec;
import one.ruri.superflight.client.hud.text.HudText;
import one.ruri.superflight.client.hud.text.MsdfFont;

/** Status chip frames and boost denial callout rendering. */
public final class HudChips {

    private HudChips() {}

    static void drawStatusChip(
            GuiGraphicsExtractor graphics,
            UiSpec.Element element,
            LocalPlayer player,
            float x,
            float baseline,
            float width,
            float pixelSize,
            float sizeRatio,
            int color,
            int w,
            int h) {
        float halfW = width * 0.5F + 5.0F * sizeRatio;
        float halfH = pixelSize * 0.5F + 2.2F * sizeRatio;
        float centerY = baseline - pixelSize * 0.34F;
        if ("lock_state".equals(element.effect)) {
            for (UiSpec.Element other : UiSpec.elements()) {
                if ("speed_lock_value".equals(other.name) && other.visible) {
                    String valueText = HudReadouts.resolve(other, player);
                    if (valueText != null && !valueText.isEmpty()) {
                        float valuePixel = other.size * HudDepth.depthScale(other) * HudDepth.hudDolly();
                        float valueWidth = Math.max(1.0F, Math.round(MsdfFont.width(valueText, valuePixel)));

                        int valueAnchorY = switch (other.anchor) {
                            case "TOP_LEFT", "TOP_CENTER", "TOP_RIGHT" -> 0;
                            case "BOTTOM_LEFT", "BOTTOM_CENTER", "BOTTOM_RIGHT" -> h;
                            default -> h / 2;
                        };
                        float valueBaseline =
                                HudDepth.dollyPos(valueAnchorY + other.marginY + other.size * 0.84F, h / 2.0F);
                        float top = Math.min(baseline - pixelSize * 0.84F, valueBaseline - valuePixel * 0.84F);
                        float bottom = Math.max(baseline + pixelSize * 0.16F, valueBaseline + valuePixel * 0.16F);
                        centerY = (top + bottom) * 0.5F;
                        halfW = Math.max(width, valueWidth) * 0.5F + 5.0F * sizeRatio;
                        halfH = (bottom - top) * 0.5F + 2.2F * sizeRatio;
                    }
                }
            }
        }

        boolean chunkChip = "chunk_state".equals(element.effect);
        drawChip(
                graphics,
                x + width * 0.5F,
                centerY,
                halfW,
                halfH,
                color,
                1.0F,
                chunkChip,
                chunkChip,
                true,
                chunkChip ? 1.0F : HudDepth.hudBootFade());
    }

    static void drawChip(
            GuiGraphicsExtractor graphics,
            float centerX,
            float centerY,
            float halfW,
            float halfH,
            int color,
            float extraAlpha) {
        drawChip(graphics, centerX, centerY, halfW, halfH, color, extraAlpha, true, true, true);
    }

    static void drawChip(
            GuiGraphicsExtractor graphics,
            float centerX,
            float centerY,
            float halfW,
            float halfH,
            int color,
            float extraAlpha,
            boolean eatFlow,
            boolean eatGlitch,
            boolean eatRed) {
        drawChip(
                graphics,
                centerX,
                centerY,
                halfW,
                halfH,
                color,
                extraAlpha,
                eatFlow,
                eatGlitch,
                eatRed,
                HudDepth.hudBootFade());
    }

    static void drawChip(
            GuiGraphicsExtractor graphics,
            float centerX,
            float centerY,
            float halfW,
            float halfH,
            int color,
            float extraAlpha,
            boolean eatFlow,
            boolean eatGlitch,
            boolean eatRed,
            float formScale) {
        if (HudOd.available() && !(halfW <= 0.0F) && !(halfH <= 0.0F)) {
            int chipColor = HudColors.heatRgb(color);
            float chipAlpha = extraAlpha;
            if (HudFrame.frameHeat > 0.001F) {
                chipColor = 0xFF000000 | chipColor & 16777215;
                chipAlpha = extraAlpha * HudFrame.frameHeatAlpha;
            }

            chipAlpha *= formScale;
            float glitch = eatGlitch ? HudFrame.frameGlitch * 0.45F : 0.0F;
            HudOd.draw(
                    graphics,
                    centerX,
                    centerY,
                    halfW,
                    halfH,
                    chipColor,
                    0,
                    1.2F,
                    3.5F,
                    0.0F,
                    1.0F,
                    chipAlpha,
                    HudFrame.frameShakeX,
                    HudFrame.frameShakeY,
                    eatFlow ? HudFrame.frameFlow : 0.0F,
                    eatRed ? HudFrame.frameRed : 0.0F,
                    glitch,
                    HudFrame.warpGrade,
                    HudEase.seconds());
        }
    }

    public static void drawDenyTag(GuiGraphicsExtractor graphics, int w, int h) {
        FlightState flight = FlightState.current();
        int pulse = flight.refusal().pulseTicks();
        if (pulse > 0) {
            String head = "BOOST DENIED";
            String why = flight.refusal().reason() == 2 ? "HEAT CAPACITY ALMOST FULL" : "NOT ENOUGH FUEL";
            float life = Math.min(1.0F, (float) pulse / Math.max(1, BoostFuelGate.denyPulseLength()));
            float strobe = HudEase.seconds() * 8.0F % 1.0F < 0.5F ? 1.0F : 0.35F;
            int alpha = Math.round(255.0F * life * strobe);
            float dolly = HudDepth.hudDolly();
            float headPixel = 9.0F * dolly;
            float whyPixel = 7.0F * dolly;
            float baseline = h / 2.0F + 26.0F;
            drawDenyLine(graphics, head, w, baseline, headPixel, alpha << 24 | 16726830);
            drawDenyLine(graphics, why, w, baseline + 12.0F * dolly, whyPixel, (int) (alpha * 0.85F) << 24 | 16738890);
        }
    }

    static void drawDenyLine(
            GuiGraphicsExtractor graphics, String text, int w, float baseline, float pixel, int color) {
        float x = w / 2.0F - MsdfFont.width(text, pixel) / 2.0F;
        if (!MsdfFont.drawTintFree(graphics, text, x, baseline, pixel, color)) {
            HudText.drawScaledFont(
                    graphics,
                    Minecraft.getInstance().font,
                    text,
                    Math.round(x),
                    Math.round(baseline - pixel * 0.84F),
                    pixel / 8.0F,
                    color,
                    null);
        }
    }
}
