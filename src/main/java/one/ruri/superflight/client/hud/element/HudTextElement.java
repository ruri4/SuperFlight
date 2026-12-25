package one.ruri.superflight.client.hud.element;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.hud.frame.*;
import one.ruri.superflight.client.hud.spec.UiSpec;
import org.slf4j.Logger;

/** Resolves text HUD elements, applies layout and dispatches drawing. */
public final class HudTextElement {
    private static final Logger LOG = ModLog.forClass(HudTextElement.class);
    private static long lastDiagMs = 0L;

    private HudTextElement() {}

    public static void render(
            GuiGraphicsExtractor graphics, Font font, LocalPlayer player, UiSpec.Element element, int w, int h) {
        String text = HudReadouts.resolve(element, player);
        if (text == null || text.isEmpty()) {
            return;
        }

        if (System.currentTimeMillis() - lastDiagMs > 1000L) {
            lastDiagMs = System.currentTimeMillis();
            double scale = Minecraft.getInstance().getWindow().getGuiScale();
            float flow = "msdf_flow".equals(element.effect)
                    ? HudEase.flowAmount(element)
                    : ("msdf_test".equals(element.type) ? 1.0F : 0.0F);
            LOG.debug(
                    "[hud] type={} effect={} bind={} text='{}' size={} flow={} guiScale={} renderEm={} ring={}",
                    new Object[] {
                        element.type,
                        element.effect,
                        element.bind,
                        text,
                        element.size,
                        flow,
                        scale,
                        Math.round(element.size * scale),
                        element.ringThickness
                    });
        }

        if ("msdf_flow".equals(element.effect) && HudStages.drawMsdfFlow(graphics, element, text, w, h)) {
            return;
        }

        if ("stage_fx".equals(element.effect) || "stage_tint".equals(element.effect)) {
            HudStages.drawStageFx(graphics, element, text, w, h, "stage_tint".equals(element.effect));
            return;
        }

        boolean brakeElement = "brake_flash".equals(element.effect);
        float brakeAlpha = brakeElement ? HudFrame.brakeAlpha() : 1.0F;
        if (brakeElement && brakeAlpha <= 0.001F) {
            return;
        }

        HudIdle.IdleSlot idle = HudIdle.idleSlot(element, w, h);
        float formM = HudDepth.hudBootFade();
        if (idle == null && formM <= 0.002F) {
            return;
        }

        float depth = brakeElement ? 1.0F : HudDepth.depthScale(element);
        float pixelSize = element.size * depth * HudDepth.hudDolly();
        float sizeRatio = pixelSize / Math.max(0.001F, element.size);
        float width = HudReadouts.layoutWidth(font, text, pixelSize, element.font);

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
        float specX = anchorX + element.marginX;
        float specY = anchorY + element.marginY;
        float x = HudDepth.dollyPos(specX, w / 2.0F);
        float y = HudDepth.dollyPos(specY, h / 2.0F);

        x += switch (element.align) {
            case "right" -> -width;
            case "center" -> -width / 2.0F;
            default -> 0.0F;
        };
        float odWordLift = "od_state".equals(element.effect) ? 25.0F * HudOverdriveState.odLift : 0.0F;
        float specBaseline = specY + element.size * 0.84F - odWordLift;
        float baseline = HudDepth.dollyPos(specBaseline, h / 2.0F);
        float suffixPixel = element.suffixSize * sizeRatio;
        if (idle != null) {
            float travel = HudDepth.hudTravel();
            float idleWidth = HudReadouts.layoutWidth(font, text, idle.size(), element.font);
            float idleSuffixWidth = 0.0F;
            if (!element.suffix.isEmpty() && idle.suffix() > 0.0F) {
                idleSuffixWidth = 3.0F + HudReadouts.layoutWidth(font, element.suffix, idle.suffix(), element.font);
            }
            float idleX = switch (idle.align()) {
                case "right" -> idle.x() - idleSuffixWidth - idleWidth;
                case "center" -> idle.x() - idleWidth / 2.0F;
                default -> idle.x();
            };
            x = idleX + (x - idleX) * travel;
            baseline = idle.baseline() + (baseline - idle.baseline()) * travel;
            pixelSize = idle.size() + (pixelSize - idle.size()) * travel;
            width = HudReadouts.layoutWidth(font, text, pixelSize, element.font);
            suffixPixel = idle.suffix() > 0.0F ? idle.suffix() + (suffixPixel - idle.suffix()) * travel : suffixPixel;
        }

        boolean machUnitPrefix = "mach".equals(element.name)
                && element.suffix != null
                && element.suffix.trim().equalsIgnoreCase("M");
        float machPrefixWidth = 0.0F;
        if (machUnitPrefix) {
            float machPrefixPixel = element.suffixSize * sizeRatio;
            machPrefixWidth = HudReadouts.layoutWidth(font, "M ", machPrefixPixel, element.font) + 3.0F * sizeRatio;

            x += switch (element.align) {
                case "right" -> -machPrefixWidth;
                case "center" -> -machPrefixWidth / 2.0F;
                default -> 0.0F;
            };
        }

        float alpha = brakeElement ? 1.0F : HudDepth.depthAlpha(element);
        int color = HudTextDraw.resolveColor(element, idle, brakeAlpha, alpha);
        HudTextDraw.Layout layout = new HudTextDraw.Layout(
                x,
                y,
                baseline,
                width,
                pixelSize,
                sizeRatio,
                suffixPixel,
                machPrefixWidth,
                machUnitPrefix,
                brakeElement,
                idle,
                alpha,
                color);
        HudTextDraw.draw(graphics, font, player, element, text, layout, w, h);
    }
}
