package one.ruri.superflight.client.hud.element;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import one.ruri.superflight.client.hud.frame.*;
import one.ruri.superflight.client.hud.shape.HudRing;
import one.ruri.superflight.client.hud.spec.UiSpec;
import one.ruri.superflight.client.hud.text.*;
import one.ruri.superflight.client.theme.Theme;

/** Stage label transitions, brake indicator, and flowing MSDF text rendering. */
final class HudStages {

    private static String stageSwapFrom;
    private static String stageSwapText;
    private static long stageSwapStart;

    private HudStages() {}

    static void drawStageFx(
            GuiGraphicsExtractor graphics, UiSpec.Element element, String text, int w, int h, boolean soft) {
        if (HudFrame.brakeHeld) {
            drawBrakeStage(graphics, element, w, h);
        } else {
            boolean onGround = HudFrame.stageTargetLast < 0;
            float pixelSize = element.size * HudDepth.depthScale(element) * HudDepth.hudDolly();
            int color = HudDepth.withDepthAlpha(
                    Theme.remap(element.color), HudDepth.depthAlpha(element) * HudFrame.gearDim);
            float width = Math.max(1.0F, Math.round(MsdfFont.width(text, pixelSize)));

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
            float specY = anchorY + element.marginY - 38.0F * HudFrame.stickProgress;
            float anchoredX = HudDepth.dollyPos(specX, w / 2.0F);

            float x = anchoredX
                    - switch (element.align) {
                        case "right" -> width;
                        case "center" -> width / 2.0F;
                        default -> 0.0F;
                    };
            float baseline = HudDepth.dollyPos(specY + element.size * 0.84F, h / 2.0F);
            float stageRatio = pixelSize / Math.max(0.001F, element.size);
            HudChips.drawChip(
                    graphics,
                    x + width * 0.5F,
                    baseline - pixelSize * 0.34F,
                    width * 0.5F + 5.0F * stageRatio,
                    pixelSize * 0.5F + 2.2F * stageRatio,
                    color,
                    1.0F);
            if (onGround) {
                MsdfFont.draw(
                        graphics,
                        text,
                        x,
                        baseline,
                        pixelSize,
                        HudDepth.withDepthAlpha(Theme.remap(-1), HudDepth.depthAlpha(element)));
                stageSwapFrom = null;
            } else {
                if (!soft) {
                    if (stageSwapText == null) {
                        stageSwapText = text;
                    } else if (!text.equals(stageSwapText)) {
                        stageSwapFrom = stageSwapText;
                        stageSwapStart = System.currentTimeMillis();
                        stageSwapText = text;
                    }

                    long elapsed = System.currentTimeMillis() - stageSwapStart;
                    if (stageSwapFrom != null && elapsed < 200L) {
                        float progress = Math.min(1.0F, (float) elapsed / 200.0F);
                        float outP = Math.min(1.0F, progress / 0.4F);
                        if (outP < 1.0F) {
                            float flash = (float) Math.sin(outP * 3.141592653589793);
                            float oldWidth = Math.max(1.0F, Math.round(MsdfFont.width(stageSwapFrom, pixelSize)));
                            anchoredX = HudDepth.dollyPos(specX, w / 2.0F);

                            float oldX = anchoredX
                                    - switch (element.align) {
                                        case "right" -> oldWidth;
                                        case "center" -> oldWidth / 2.0F;
                                        default -> 0.0F;
                                    };
                            MsdfEffects.setWipe(Math.max(0.001F, 1.0F - outP), flash, oldX, oldX + oldWidth);
                            MsdfStage.drawStage(
                                    graphics,
                                    stageSwapFrom,
                                    oldX,
                                    baseline,
                                    pixelSize,
                                    color,
                                    HudFrame.stageLevelSmooth,
                                    HudFrame.stagePulse,
                                    soft);
                        }

                        float inP = Math.max(0.0F, (progress - 0.26F) / 0.74F);
                        if (inP > 0.0F) {
                            float flash = (float) Math.sin(Math.min(1.0F, inP) * 3.141592653589793) * 0.9F;
                            MsdfEffects.setWipe(Math.max(0.001F, inP), flash, x, x + width);
                            MsdfStage.drawStage(
                                    graphics,
                                    text,
                                    x,
                                    baseline,
                                    pixelSize,
                                    color,
                                    HudFrame.stageLevelSmooth,
                                    HudFrame.stagePulse,
                                    soft);
                        }

                        MsdfEffects.resetWipe();
                        return;
                    }

                    stageSwapFrom = null;
                }

                MsdfStage.drawStage(
                        graphics,
                        text,
                        x,
                        baseline,
                        pixelSize,
                        color,
                        HudFrame.stageLevelSmooth,
                        HudFrame.stagePulse,
                        soft);
            }
        }
    }

    static void drawBrakeStage(GuiGraphicsExtractor graphics, UiSpec.Element element, int w, int h) {
        String word = "BRAKE";
        float pixelSize = element.size * HudDepth.depthScale(element) * HudDepth.hudDolly();
        int color = HudColors.brakeStageColor();
        float width = Math.max(1.0F, Math.round(MsdfFont.width(word, pixelSize)));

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
        float specY = anchorY + element.marginY - 38.0F * HudFrame.stickProgress;
        float anchoredX = HudDepth.dollyPos(specX, w / 2.0F);

        float x = anchoredX
                - switch (element.align) {
                    case "right" -> width;
                    case "center" -> width / 2.0F;
                    default -> 0.0F;
                };
        float baseline = HudDepth.dollyPos(specY + element.size * 0.84F, h / 2.0F);
        float stageRatio = pixelSize / Math.max(0.001F, element.size);
        HudChips.drawChip(
                graphics,
                x + width * 0.5F,
                baseline - pixelSize * 0.34F,
                width * 0.5F + 5.0F * stageRatio,
                pixelSize * 0.5F + 2.2F * stageRatio,
                color,
                1.0F,
                false,
                false,
                false);
        MsdfFont.drawTintFree(
                graphics, word, x, baseline, pixelSize, HudDepth.withDepthAlpha(color, HudDepth.hudBootFade()));
        stageSwapFrom = null;
    }

    static boolean drawMsdfFlow(GuiGraphicsExtractor g, UiSpec.Element e, String text, int screenW, int screenH) {
        if (MsdfFont.available() && !text.isEmpty()) {
            float flow = HudEase.flowAmount(e);
            if (flow <= 0.01F) {
                return false;
            }

            float pixelSize = e.size;
            float width = MsdfFont.width(text, pixelSize);
            if (width <= 0.0F) {
                return false;
            }

            int anchorX = switch (e.anchor) {
                case "TOP_LEFT", "LEFT_CENTER", "BOTTOM_LEFT" -> 0;
                case "TOP_RIGHT", "RIGHT_CENTER", "BOTTOM_RIGHT" -> screenW;
                default -> screenW / 2;
            };

            int anchorY = switch (e.anchor) {
                case "TOP_LEFT", "TOP_CENTER", "TOP_RIGHT" -> 0;
                case "BOTTOM_LEFT", "BOTTOM_CENTER", "BOTTOM_RIGHT" -> screenH;
                default -> screenH / 2;
            };
            float x = anchorX + e.marginX;
            float y = anchorY + e.marginY;

            x += switch (e.align) {
                case "right" -> -width;
                case "center" -> -width / 2.0F;
                default -> 0.0F;
            };
            float baseline = y + pixelSize * 0.84F;
            float seconds = (float) (System.currentTimeMillis() % 1000000L) / 1000.0F;
            MsdfFont.drawFlow(g, text, x, baseline, pixelSize, Theme.remap(e.color), flow, 0.0F, 0.0F, seconds, 300.0F);
            if (flow > 0.01F && e.ringThickness > 0.0F) {
                HudRing.draw(
                        g,
                        x - 10.0F,
                        y - 8.0F,
                        width + 20.0F,
                        e.size + 16.0F,
                        e.ringRadius,
                        e.ringThickness,
                        HudColors.ringColor(e.ringAlpha),
                        flow,
                        e.ringSpeed,
                        e.ringTail,
                        seconds);
            }

            if (!e.suffix.isEmpty()) {
                float sx = x + width + 3.0F;
                float suffixBaseline = baseline;
                if (!MsdfFont.draw(g, e.suffix, sx, suffixBaseline, e.suffixSize, Theme.remap(e.suffixColor))) {
                    float suffixScale = e.suffixSize / 8.0F;
                    HudText.drawScaledFont(
                            g,
                            Minecraft.getInstance().font,
                            e.suffix,
                            Math.round(sx),
                            Math.round(suffixBaseline - e.suffixSize * 0.84F),
                            suffixScale,
                            e.suffixColor,
                            e.font);
                }
            }

            return true;
        } else {
            return false;
        }
    }
}
