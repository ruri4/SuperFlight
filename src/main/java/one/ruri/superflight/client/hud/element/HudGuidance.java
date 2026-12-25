package one.ruri.superflight.client.hud.element;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.camera.CameraController;
import one.ruri.superflight.client.camera.FreeLook;
import one.ruri.superflight.client.flight.state.FlightState;
import one.ruri.superflight.client.hud.HudFx;
import one.ruri.superflight.client.hud.frame.*;
import one.ruri.superflight.client.hud.shape.HudFpm;
import one.ruri.superflight.client.hud.spec.UiSpec;
import one.ruri.superflight.client.hud.text.HudText;
import one.ruri.superflight.client.hud.text.MsdfFont;
import one.ruri.superflight.client.render.meteor.RawMeteorRenderer;
import one.ruri.superflight.client.theme.Theme;
import org.joml.Vector3f;

/** Flight path marker, border dash progress bar, and autopilot indicator rendering. */
public final class HudGuidance {
    private static float fpmOffsetX;
    private static float fpmOffsetY;
    private static boolean fpmHasOffset;

    private HudGuidance() {}

    public static void renderFpm(GuiGraphicsExtractor graphics, UiSpec.Element element, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null && (player.isFallFlying() || FlightState.current().hovering())) {
            if (!FreeLook.isFreeLooking() && !CameraController.isFlybyActive()) {
                Vec3 motion = player.getDeltaMovement();
                double speed = motion.length();
                if (speed < 0.08) {
                    fpmHasOffset = false;
                } else {
                    Vector3f look = new Vector3f();
                    Vector3f up = new Vector3f();
                    Vector3f right = new Vector3f();
                    RawMeteorRenderer.stageCameraBasis(look, up, right);
                    double dx = motion.x / speed;
                    double dy = motion.y / speed;
                    double dz = motion.z / speed;
                    double forward = dx * look.x + dy * look.y + dz * look.z;
                    if (forward < 0.15) {
                        fpmHasOffset = false;
                    } else {
                        double rightDot = dx * right.x + dy * right.y + dz * right.z;
                        double upDot = dx * up.x + dy * up.y + dz * up.z;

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
                        float dolly = HudDepth.hudDolly();
                        float size = Math.max(4.0F, (element.size > 0.0F ? element.size : 10.0F) * dolly);
                        double angleX = Math.toDegrees(Math.atan2(rightDot, forward));
                        double angleY = Math.toDegrees(Math.atan2(-upDot, forward));
                        double deadX = Math.signum(angleX) * Math.max(0.0, Math.abs(angleX) - 0.35);
                        double deadY = Math.signum(angleY) * Math.max(0.0, Math.abs(angleY) - 0.35);
                        float gain = size * 0.13F;
                        float limit = size * 4.0F;
                        float targetX = (float) Math.max(-limit, Math.min(limit, deadX * gain));
                        float targetY = (float) Math.max(-limit, Math.min(limit, deadY * gain));
                        if (!fpmHasOffset) {
                            fpmOffsetX = targetX;
                            fpmOffsetY = targetY;
                            fpmHasOffset = true;
                        } else {
                            float k = 1.0F - (float) Math.exp(-Math.max(0.0F, HudFrame.frameDelta) * 26.0F);
                            fpmOffsetX = fpmOffsetX + (targetX - fpmOffsetX) * k;
                            fpmOffsetY = fpmOffsetY + (targetY - fpmOffsetY) * k;
                        }

                        float cx = HudDepth.dollyPos(anchorX + element.marginX, w / 2.0F) + fpmOffsetX;
                        float cy = HudDepth.dollyPos(anchorY + element.marginY, h / 2.0F) + fpmOffsetY;
                        HudHorizon.placeMarker(cx, cy);
                        float half = size * 0.5F;
                        int arcColor = HudColors.warnTint(HudDepth.withDepthAlpha(
                                Theme.remap(element.color != 0 ? element.color : -864040449), 1.0F));
                        int crossColor = HudColors.warnTint(HudDepth.withDepthAlpha(Theme.remap(-1), 1.0F));
                        float shakeX = HudFrame.frameShakeX;
                        float shakeY = HudFrame.frameShakeY;
                        if (HudFpm.available()) {
                            float thickness = Math.max(
                                    0.6F,
                                    (element.ringThickness > 0.0F ? element.ringThickness : 0.9F)
                                            * HudDepth.hudDolly());
                            HudFpm.draw(
                                    graphics,
                                    cx + shakeX,
                                    cy + shakeY,
                                    half,
                                    thickness,
                                    Math.max(1.5F, half * 0.95F),
                                    Math.max(1.1F, half * 0.26F),
                                    arcColor,
                                    crossColor,
                                    HudFrame.warpGrade,
                                    HudFrame.frameHeat,
                                    HudFrame.frameHeatAlpha);
                        } else {
                            int fallbackArc = HudFx.fill(arcColor);
                            int fallbackCross = HudFx.fill(crossColor);
                            drawFpmArc(graphics, cx + shakeX, cy + shakeY, half, true, fallbackArc);
                            drawFpmArc(graphics, cx + shakeX, cy + shakeY, half, false, fallbackArc);
                            int wing = Math.max(3, Math.round(half * 0.95F));
                            int gap = Math.max(1, Math.round(half * 0.1F));
                            graphics.fill(
                                    Math.round(cx + shakeX - half - wing),
                                    Math.round(cy + shakeY),
                                    Math.round(cx + shakeX - half - gap),
                                    Math.round(cy + shakeY) + 1,
                                    fallbackCross);
                            graphics.fill(
                                    Math.round(cx + shakeX + half + gap),
                                    Math.round(cy + shakeY),
                                    Math.round(cx + shakeX + half + wing),
                                    Math.round(cy + shakeY) + 1,
                                    fallbackCross);
                            drawFpmDot(graphics, cx + shakeX, cy + shakeY, fallbackCross);
                        }
                    }
                }
            } else {
                fpmHasOffset = false;
            }
        }
    }

    static void drawFpmArc(GuiGraphicsExtractor graphics, float cx, float cy, float radius, boolean top, int color) {
        int steps = Math.max(24, Math.round(radius * 8.0F));

        for (int i = 0; i <= steps; i++) {
            double angle = Math.toRadians(20.0 + 140.0 * i / steps);
            float x = cx + radius * (float) Math.cos(angle);
            float y = cy + (top ? -1.0F : 1.0F) * radius * (float) Math.sin(angle);
            int px = Math.round(x);
            int py = Math.round(y);
            graphics.fill(px, py, px + 1, py + 1, color);
        }
    }

    static void drawFpmDot(GuiGraphicsExtractor graphics, float cx, float cy, int color) {
        int x = Math.round(cx);
        int y = Math.round(cy);
        graphics.fill(x - 1, y, x + 2, y + 1, color);
        graphics.fill(x, y - 1, x + 2, y, color);
        graphics.fill(x, y + 1, x + 2, y + 2, color);
    }

    public static void renderProgress(GuiGraphicsExtractor graphics, UiSpec.Element element, int w, int h) {
        if (FlightState.current().borderDash().active()) {
            float progress = element.progress;
            if (!element.progressBind.isEmpty()) {
                float max = element.progressMax > 1.0E-4F ? element.progressMax : 100.0F;
                progress = (float) Math.max(0.0, Math.min(1.0, HudReadouts.numericValue(element.progressBind) / max));
            }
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
            float dolly = HudDepth.hudDolly();
            float width = (element.width > 0.0F ? element.width : 96.0F) * dolly;
            float height = Math.max(1.0F, (element.size > 0.0F ? element.size : 2.6F) * dolly);
            float left = HudDepth.dollyPos(anchorX + element.marginX, w / 2.0F) - width * 0.5F;
            float top = HudDepth.dollyPos(anchorY + element.marginY, h / 2.0F) - height * 0.5F;
            int track = HudFx.fill(HudColors.warnTint(Theme.remap(element.color != 0 ? element.color : 1719650815)));
            int fill =
                    HudFx.fill(HudColors.warnTint(Theme.remap(element.ringColor != 0 ? element.ringColor : -8402433)));
            graphics.fill(Math.round(left), Math.round(top), Math.round(left + width), Math.round(top + height), track);
            graphics.fill(
                    Math.round(left),
                    Math.round(top),
                    Math.round(left + width * Math.min(1.0F, progress)),
                    Math.round(top + height),
                    fill);
        }
    }

    public static void renderAutopilot(GuiGraphicsExtractor graphics, UiSpec.Element element, int w, int h) {
        FlightState flight = FlightState.current();
        if (flight.autopilot().active()) {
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
            float depth = HudDepth.depthScale(element);
            float dolly = HudDepth.hudDolly();
            float sizeBase = element.size > 0.0F ? element.size : 7.614F;
            float valueSizeBase = element.suffixSize > 0.0F ? element.suffixSize : sizeBase * 0.872F;
            float size = sizeBase * depth * dolly;
            float valueSize = valueSizeBase * depth * dolly;
            float gap = element.ringThickness > 0.0F ? element.ringThickness : sizeBase * 1.09F;
            float x = HudDepth.dollyPos(anchorX + element.marginX, w / 2.0F);
            float baseline = HudDepth.dollyPos(anchorY + element.marginY + sizeBase * 0.84F, h / 2.0F);
            float valueBaseline = baseline + gap * (size / sizeBase);
            boolean dry = flight.tank().empty();
            int color = HudColors.autopilotColor(dry);
            String word = "A/P";
            String value = dry ? "- - -" : "(" + Math.round(flight.autopilot().targetAltitude()) + " M)";
            float wordWidth = Math.max(1.0F, MsdfFont.width(word, size));
            float valueWidth = Math.max(1.0F, MsdfFont.width(value, valueSize));
            float blockWidth = Math.max(wordWidth, valueWidth);
            float wordX = x + (blockWidth - wordWidth) * 0.5F;
            float valueX = x + (blockWidth - valueWidth) * 0.5F;
            Font font = Minecraft.getInstance().font;
            if (!MsdfFont.drawTintFree(graphics, word, wordX, baseline, size, color)) {
                HudText.drawScaledFont(
                        graphics,
                        font,
                        word,
                        Math.round(wordX),
                        Math.round(baseline - size * 0.84F),
                        size / 8.0F,
                        color,
                        element.font);
            }

            if (!MsdfFont.drawTintFree(graphics, value, valueX, valueBaseline, valueSize, color)) {
                HudText.drawScaledFont(
                        graphics,
                        font,
                        value,
                        Math.round(valueX),
                        Math.round(valueBaseline - valueSize * 0.84F),
                        valueSize / 8.0F,
                        color,
                        element.font);
            }

            float top = baseline - size * 0.84F;
            float bottom = valueBaseline + valueSize * 0.16F;
            HudChips.drawChip(
                    graphics,
                    x + blockWidth * 0.5F,
                    (top + bottom) * 0.5F,
                    blockWidth * 0.5F + 5.0F,
                    (bottom - top) * 0.5F + 2.2F,
                    HudColors.warnTint(color),
                    1.0F,
                    false,
                    false,
                    false);
        }
    }
}
