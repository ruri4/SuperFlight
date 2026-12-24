package one.ruri.superflight.client.hud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.FxTheme;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.render.EffectEditMode;
import one.ruri.superflight.client.ui.ControlPanelScreen;
import org.slf4j.Logger;

public class UiSpecRenderer {
    public static boolean enabled = true;
    public static boolean suspended = false;
    private static final Logger LOG = ModLog.forClass(UiSpecRenderer.class);
    private static long lastDiagMs = 0L;
    private static long hudTimingSum = 0L;
    private static long hudTimingCount = 0L;
    private static long hudTimingWindowStart = 0L;
    private static final float OD_LIFT_PX = 25.0F;

    public static void onRenderHotbarPost(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        if (!UiSkin.vanilla()) {
            if (!ControlPanelScreen.isOpen() && !EffectEditMode.isActive()) {
                if (!FxConfig.SPEC.isLoaded() || FxConfig.ENABLE_HUD.get()) {
                    if (enabled && !suspended) {
                        Minecraft mc = Minecraft.getInstance();
                        LocalPlayer player = mc.player;
                        if (player != null && !mc.gui.hud.isHidden() && !player.isSpectator()) {
                            HudDepth.updateHudPower(player);
                            float hudPresence = HudPresence.now();
                            boolean idleAllowed = HudDepth.idleInstrumentShown(player);
                            if (hudPresence > 0.0F && (!(HudDepth.hudPower <= 0.002F) || idleAllowed)) {
                                UiSpec.tickReload();
                                HudReadouts.beginEditFrame();
                                HudFrame.applyFrameFx();
                                long hudStartNanos = System.nanoTime();
                                Font font = mc.font;
                                int guiWidth =
                                        Minecraft.getInstance().getWindow().getGuiScaledWidth();
                                int guiHeight =
                                        Minecraft.getInstance().getWindow().getGuiScaledHeight();
                                UiScale.pushHud(graphics, guiWidth, guiHeight);
                                int w = 854;
                                int h = 480;
                                HudInstruments.frameGather(hudPresence, w, h);
                                MsdfEffects.setOutlined(true);
                                HudGather.begin(graphics, HudGather.Side.OPEN);
                                HudHorizon.render(
                                        graphics,
                                        guiWidth,
                                        guiHeight,
                                        HudDepth.instrumentFade() * HudDepth.hudBootFade());
                                HudGather.end(graphics);

                                for (UiSpec.Element element : UiSpec.elements()) {
                                    if (element.visible) {
                                        HudGather.begin(graphics, HudInstruments.gatherSide(element));
                                        if (element.type.equals("stick")) {
                                            HudInstruments.renderStick(graphics, element, w, h);
                                        } else if (element.type.equals("od")) {
                                            HudOverdrive.renderOd(graphics, element, w, h);
                                        } else if (element.type.equals("attitude")) {
                                            HudInstruments.renderAttitude(graphics, element, w, h);
                                        } else if (element.type.equals("fuel")) {
                                            HudInstruments.renderFuel(graphics, element, w, h);
                                        } else if (element.type.equals("fpm")) {
                                            HudGuidance.renderFpm(graphics, element, w, h);
                                        } else if (element.type.equals("progress")) {
                                            HudGuidance.renderProgress(graphics, element, w, h);
                                        } else if (element.type.equals("ap")) {
                                            HudGuidance.renderAutopilot(graphics, element, w, h);
                                        } else if (element.type.equals("rect")) {
                                            HudBoxes.renderRect(graphics, element, w, h);
                                        } else if (element.type.equals("shape")) {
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
                                            float shapeSeconds =
                                                    (float) (System.currentTimeMillis() % 1000000L) / 1000.0F;
                                            float shapeProgress = element.progress;
                                            if (!element.progressBind.isEmpty()) {
                                                float max =
                                                        element.progressMax > 1.0E-4F ? element.progressMax : 1000.0F;
                                                shapeProgress = (float) Math.max(
                                                        0.0,
                                                        Math.min(
                                                                1.0,
                                                                HudReadouts.numericValue(element.progressBind) / max));
                                            }

                                            HudReadouts.EDIT_BOXES.put(
                                                    element,
                                                    new float[] {shapeX, shapeY, shapeWidth, shapeHeight, shapeY});
                                            HudShape.roundedBox(
                                                    graphics,
                                                    shapeX,
                                                    shapeY,
                                                    shapeWidth,
                                                    shapeHeight,
                                                    element.ringRadius,
                                                    FxTheme.remap(element.fillColor),
                                                    FxTheme.remap(element.strokeColor),
                                                    element.strokeThickness,
                                                    FxTheme.remap(element.glowColor),
                                                    element.glowWidth,
                                                    shapeProgress,
                                                    element.sweepAmount,
                                                    element.ringSpeed,
                                                    element.ringTail,
                                                    shapeSeconds);
                                        } else {
                                            String text = HudReadouts.resolve(element, player);
                                            if (text != null && !text.isEmpty()) {
                                                if (System.currentTimeMillis() - lastDiagMs > 1000L) {
                                                    lastDiagMs = System.currentTimeMillis();
                                                    double scale = Minecraft.getInstance()
                                                            .getWindow()
                                                            .getGuiScale();
                                                    float flow = "msdf_flow".equals(element.effect)
                                                            ? HudEase.flowAmount(element)
                                                            : ("msdf_test".equals(element.type) ? 1.0F : 0.0F);
                                                    LOG.debug(
                                                            "[hud] type={} effect={} bind={} text='{}' size={} flow={} guiScale={} "
                                                                    + "renderEm={} ring={}",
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

                                                if (!"msdf_flow".equals(element.effect)
                                                        || !HudStages.drawMsdfFlow(graphics, element, text, w, h)) {
                                                    if (!"stage_fx".equals(element.effect)
                                                            && !"stage_tint".equals(element.effect)) {
                                                        boolean brakeElement = "brake_flash".equals(element.effect);
                                                        float brakeAlpha = brakeElement ? HudFrame.brakeAlpha() : 1.0F;
                                                        if (!brakeElement || !(brakeAlpha <= 0.001F)) {
                                                            HudIdle.IdleSlot idle = HudIdle.idleSlot(element, w, h);
                                                            float formM = HudDepth.hudBootFade();
                                                            if (idle != null || !(formM <= 0.002F)) {
                                                                float depth = brakeElement
                                                                        ? 1.0F
                                                                        : HudDepth.depthScale(element);
                                                                float pixelSize =
                                                                        element.size * depth * HudDepth.hudDolly();
                                                                float sizeRatio =
                                                                        pixelSize / Math.max(0.001F, element.size);
                                                                float width = HudReadouts.layoutWidth(
                                                                        font, text, pixelSize, element.font);

                                                                int anchorX = switch (element.anchor) {
                                                                    case "TOP_LEFT", "LEFT_CENTER", "BOTTOM_LEFT" -> 0;
                                                                    case "TOP_RIGHT", "RIGHT_CENTER", "BOTTOM_RIGHT" ->
                                                                        w;
                                                                    default -> w / 2;
                                                                };

                                                                int anchorY = switch (element.anchor) {
                                                                    case "TOP_LEFT", "TOP_CENTER", "TOP_RIGHT" -> 0;
                                                                    case "BOTTOM_LEFT",
                                                                            "BOTTOM_CENTER",
                                                                            "BOTTOM_RIGHT" -> h;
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
                                                                float odWordLift = "od_state".equals(element.effect)
                                                                        ? 25.0F * HudFrame.odLift
                                                                        : 0.0F;
                                                                float specBaseline =
                                                                        specY + element.size * 0.84F - odWordLift;
                                                                float baseline =
                                                                        HudDepth.dollyPos(specBaseline, h / 2.0F);
                                                                float suffixPixel = element.suffixSize * sizeRatio;
                                                                if (idle != null) {
                                                                    float travel = HudDepth.hudTravel();
                                                                    float idleWidth = HudReadouts.layoutWidth(
                                                                            font, text, idle.size(), element.font);
                                                                    float idleSuffixWidth = 0.0F;
                                                                    if (!element.suffix.isEmpty()
                                                                            && idle.suffix() > 0.0F) {
                                                                        idleSuffixWidth = 3.0F
                                                                                + HudReadouts.layoutWidth(
                                                                                        font,
                                                                                        element.suffix,
                                                                                        idle.suffix(),
                                                                                        element.font);
                                                                    }
                                                                    float idleX = switch (idle.align()) {
                                                                        case "right" ->
                                                                            idle.x() - idleSuffixWidth - idleWidth;
                                                                        case "center" -> idle.x() - idleWidth / 2.0F;
                                                                        default -> idle.x();
                                                                    };
                                                                    x = idleX + (x - idleX) * travel;
                                                                    baseline = idle.baseline()
                                                                            + (baseline - idle.baseline()) * travel;
                                                                    pixelSize = idle.size()
                                                                            + (pixelSize - idle.size()) * travel;
                                                                    width = HudReadouts.layoutWidth(
                                                                            font, text, pixelSize, element.font);
                                                                    suffixPixel = idle.suffix() > 0.0F
                                                                            ? idle.suffix()
                                                                                    + (suffixPixel - idle.suffix())
                                                                                            * travel
                                                                            : suffixPixel;
                                                                }

                                                                boolean machUnitPrefix = "mach".equals(element.name)
                                                                        && element.suffix != null
                                                                        && element.suffix
                                                                                .trim()
                                                                                .equalsIgnoreCase("M");
                                                                float machPrefixWidth = 0.0F;
                                                                if (machUnitPrefix) {
                                                                    float machPrefixPixel =
                                                                            element.suffixSize * sizeRatio;
                                                                    machPrefixWidth = HudReadouts.layoutWidth(
                                                                                    font,
                                                                                    "M ",
                                                                                    machPrefixPixel,
                                                                                    element.font)
                                                                            + 3.0F * sizeRatio;

                                                                    x += switch (element.align) {
                                                                        case "right" -> -machPrefixWidth;
                                                                        case "center" -> -machPrefixWidth / 2.0F;
                                                                        default -> 0.0F;
                                                                    };
                                                                }

                                                                float alpha = brakeElement
                                                                        ? 1.0F
                                                                        : HudDepth.depthAlpha(element);
                                                                int color = idle != null
                                                                        ? HudDepth.withDepthAlphaKeep(
                                                                                FxTheme.remap(element.color),
                                                                                alpha * brakeAlpha)
                                                                        : HudDepth.withDepthAlpha(
                                                                                FxTheme.remap(element.color),
                                                                                alpha * brakeAlpha);
                                                                if ("charge_state".equals(element.effect)) {
                                                                    color = HudDepth.withDepthAlpha(
                                                                            HudColors.chargeColor(), 1.0F);
                                                                }

                                                                if ("vertical_state".equals(element.effect)) {
                                                                    color = HudDepth.withDepthAlpha(
                                                                            HudColors.verticalColor(), 1.0F);
                                                                }

                                                                if ("terrain_warning".equals(element.effect)) {
                                                                    color = HudDepth.withDepthAlpha(
                                                                            HudColors.terrainWarningColor(), 1.0F);
                                                                }

                                                                if ("chunk_state".equals(element.effect)) {
                                                                    color = HudDepth.withDepthAlphaKeep(
                                                                            HudColors.chunkColor(), 1.0F);
                                                                }

                                                                if ("lock_state".equals(element.effect)) {
                                                                    color = HudDepth.withDepthAlpha(
                                                                            HudColors.lockColor(), 1.0F);
                                                                }

                                                                if ("od_state".equals(element.effect)) {
                                                                    color = HudDepth.withDepthAlpha(
                                                                            HudColors.odColor(), 1.0F);
                                                                }

                                                                if ("fuel_warning".equals(element.effect)) {
                                                                    color = HudDepth.withDepthAlpha(
                                                                            HudColors.fuelWarningColor(), 1.0F);
                                                                }

                                                                if (idle == null
                                                                        && (element.bind.startsWith("fuel.")
                                                                                || element.bind.startsWith(
                                                                                        "attitude.heading")
                                                                                || element.bind.startsWith(
                                                                                        "attitude.slip"))) {
                                                                    color = HudDepth.withDepthAlpha(
                                                                            color, HudDepth.instrumentFade());
                                                                }

                                                                if ("fuel.percent".equals(element.bind)) {
                                                                    int fuelLevel = HudColors.fuelLevelRgb();
                                                                    if (fuelLevel != 0) {
                                                                        color = HudDepth.withDepthAlphaKeep(
                                                                                0xFF000000 | fuelLevel, alpha);
                                                                    }
                                                                }

                                                                if ("od_state".equals(element.effect)) {
                                                                    HudOverdrive.drawOdChip(
                                                                            graphics, x, baseline, width, pixelSize,
                                                                            sizeRatio);
                                                                } else if (("brake_flash".equals(element.effect)
                                                                                || "chunk_state".equals(element.effect)
                                                                                || "vertical_state"
                                                                                        .equals(element.effect)
                                                                                || "fuel_warning".equals(element.effect)
                                                                                || "terrain_warning"
                                                                                        .equals(element.effect)
                                                                                || "lock_state".equals(element.effect)
                                                                                        && !"speed_lock_value"
                                                                                                .equals(element.name))
                                                                        && !text.isEmpty()) {
                                                                    HudChips.drawStatusChip(
                                                                            graphics, element, player, x, baseline,
                                                                            width, pixelSize, sizeRatio, color, w, h);
                                                                }

                                                                if (machUnitPrefix) {
                                                                    float machPrefixPixel =
                                                                            element.suffixSize * sizeRatio;
                                                                    int machPrefixColor = idle != null
                                                                            ? HudDepth.withDepthAlphaKeep(
                                                                                    FxTheme.remap(element.suffixColor),
                                                                                    alpha)
                                                                            : HudDepth.withDepthAlpha(
                                                                                    FxTheme.remap(element.suffixColor),
                                                                                    alpha);
                                                                    if (!MsdfFont.draw(
                                                                            graphics,
                                                                            "M ",
                                                                            x,
                                                                            baseline,
                                                                            machPrefixPixel,
                                                                            machPrefixColor)) {
                                                                        HudText.drawScaledFont(
                                                                                graphics,
                                                                                font,
                                                                                "M ",
                                                                                Math.round(x),
                                                                                Math.round(baseline
                                                                                        - machPrefixPixel * 0.84F),
                                                                                machPrefixPixel / 8.0F,
                                                                                machPrefixColor,
                                                                                element.font);
                                                                    }

                                                                    x += machPrefixWidth;
                                                                }

                                                                HudReadouts.EDIT_BOXES.put(
                                                                        element,
                                                                        new float[] {x, y, width, pixelSize, baseline});
                                                                if (!element.suffix.isEmpty() && !machUnitPrefix) {
                                                                    float sx = x + width + 3.0F * sizeRatio;
                                                                    String suffixText =
                                                                            HudReadouts.unitSuffix(element.suffix);
                                                                    int suffixColor = idle != null
                                                                            ? HudDepth.withDepthAlphaKeep(
                                                                                    FxTheme.remap(element.suffixColor),
                                                                                    alpha)
                                                                            : HudDepth.withDepthAlpha(
                                                                                    FxTheme.remap(element.suffixColor),
                                                                                    alpha);
                                                                    if (!MsdfFont.draw(
                                                                            graphics,
                                                                            suffixText,
                                                                            sx,
                                                                            baseline,
                                                                            suffixPixel,
                                                                            suffixColor)) {
                                                                        float suffixScale = suffixPixel / 8.0F;
                                                                        HudText.drawScaledFont(
                                                                                graphics,
                                                                                font,
                                                                                suffixText,
                                                                                Math.round(sx),
                                                                                Math.round(
                                                                                        baseline - suffixPixel * 0.84F),
                                                                                suffixScale,
                                                                                suffixColor,
                                                                                element.font);
                                                                    }
                                                                }

                                                                if (element.type.equals("rect")) {
                                                                    int rw = Math.round(element.width);
                                                                    int rh = Math.round(pixelSize);
                                                                    HudReadouts.EDIT_BOXES.put(
                                                                            element,
                                                                            new float[] {x, y, width, rh, y + rh});
                                                                    graphics.fill(
                                                                            Math.round(x),
                                                                            Math.round(y),
                                                                            Math.round(x) + rw,
                                                                            Math.round(y) + rh,
                                                                            HudFx.fill(color));
                                                                } else if (element.type.equals("bar")) {
                                                                    graphics.fill(
                                                                            (int) x,
                                                                            (int) y,
                                                                            (int) (x + width + element.width),
                                                                            (int) (y
                                                                                    + Math.max(1.0F, pixelSize / 4.0F)),
                                                                            HudFx.fill(color));
                                                                } else {
                                                                    boolean tintFree = brakeElement
                                                                            || "charge_state".equals(element.effect)
                                                                            || "vertical_state".equals(element.effect)
                                                                            || "terrain_warning".equals(element.effect)
                                                                            || "lock_state".equals(element.effect)
                                                                            || "fuel_warning".equals(element.effect);
                                                                    boolean flowFree =
                                                                            "od_state".equals(element.effect);
                                                                    boolean drawn = tintFree
                                                                            ? MsdfFont.drawTintFree(
                                                                                    graphics, text, x, baseline,
                                                                                    pixelSize, color)
                                                                            : (flowFree
                                                                                    ? MsdfFont.drawFlowFree(
                                                                                            graphics, text, x, baseline,
                                                                                            pixelSize, color)
                                                                                    : MsdfFont.draw(
                                                                                            graphics, text, x, baseline,
                                                                                            pixelSize, color));
                                                                    if (!drawn) {
                                                                        HudText.drawScaledFont(
                                                                                graphics,
                                                                                font,
                                                                                text,
                                                                                Math.round(x),
                                                                                Math.round(y),
                                                                                pixelSize / 8.0F,
                                                                                color,
                                                                                element.font);
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    } else {
                                                        HudStages.drawStageFx(
                                                                graphics,
                                                                element,
                                                                text,
                                                                w,
                                                                h,
                                                                "stage_tint".equals(element.effect));
                                                    }
                                                }
                                            }
                                        }

                                        HudGather.end(graphics);
                                    }
                                }

                                HudGather.begin(graphics, HudGather.Side.OPEN);
                                HudChips.drawDenyTag(graphics, w, h);
                                HudGather.end(graphics);
                                if (HudDepth.hudBootFade() < 0.999F) {
                                    HudIdle.drawIdleChrome(graphics, player, w, h);
                                }

                                MsdfEffects.setOutlined(false);
                                UiScale.popHud(graphics);
                                hudTimingSum = hudTimingSum + (System.nanoTime() - hudStartNanos);
                                hudTimingCount++;
                                long nowPerfMs = System.currentTimeMillis();
                                if (hudTimingWindowStart == 0L) {
                                    hudTimingWindowStart = nowPerfMs;
                                } else if (nowPerfMs - hudTimingWindowStart >= 2000L) {
                                    LOG.debug(
                                            "[hud-perf] frames={} avg={} ms",
                                            hudTimingCount,
                                            Math.round(hudTimingSum / 1000000.0 / hudTimingCount * 100.0) / 100.0);
                                    hudTimingSum = 0L;
                                    hudTimingCount = 0L;
                                    hudTimingWindowStart = nowPerfMs;
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
