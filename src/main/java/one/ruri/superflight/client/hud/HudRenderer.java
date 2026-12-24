package one.ruri.superflight.client.hud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.FxTheme;
import one.ruri.superflight.client.flight.ElytraPhysics;
import one.ruri.superflight.client.flight.FlightState;
import one.ruri.superflight.client.render.CountdownOverlay;
import one.ruri.superflight.client.world.ChunkSkip;
import one.ruri.superflight.config.ConfigSpec;

public class HudRenderer {
    private static final int COLUMN_SPACING = 130;
    private static final float BIG_SCALE = 1.6F;
    private static final float UNIT_SCALE = 0.8F;
    private static final float SMALL_SCALE = 0.8F;
    private static final int SMALL_ROW = 23;
    private static final int BAR_WIDTH = 170;
    private static int lastBarX;
    private static int lastBarY;
    private static int lastBarWidth;

    private static int colorBig() {
        return 0xFF000000 | FxTheme.text();
    }

    private static int colorSmall() {
        return 0xFF000000 | FxTheme.textDim();
    }

    private static int colorBlinkA() {
        return -1;
    }

    private static int colorBlinkB() {
        return 0xFF000000 | FxTheme.text();
    }

    public static void onRenderHotbarPost(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        if (!UiSpecRenderer.enabled && !UiSpecRenderer.suspended) {
            {
                if (!CountdownOverlay.impactActive()) {
                    if (cfgBool(FxConfig.ENABLE_HUD, true)) {
                        Minecraft mc = Minecraft.getInstance();
                        LocalPlayer player = mc.player;
                        if (player != null && !mc.gui.hud.isHidden() && !player.isSpectator()) {
                            if (ElytraPhysics.wearingUnit(player)) {
                                int stage = FlightState.current().stage();
                                if (stage != 0 || !cfgBool(FxConfig.HUD_ONLY_IN_OVERDRIVE, true)) {
                                    Vec3 motion = player.getDeltaMovement();
                                    double blocksPerTick = FlightSpeed.measuredSpeed;
                                    double kmh = blocksPerTick * 72.0;
                                    double mach = blocksPerTick * 0.05830903790087463;
                                    String stageLabel;
                                    if (player.isFallFlying()) {
                                        stageLabel = switch (stage) {
                                            case 1 -> "PUSH";
                                            case 2 -> "MAX";
                                            case 3 -> "OVERDRIVE";
                                            default -> "CRUISE";
                                        };
                                    } else {
                                        stageLabel = "HOVER";
                                    }

                                    double altitude = player.getY();
                                    double time = (float) (mc.level == null ? 0L : mc.level.getGameTime())
                                            + deltaTracker.getGameTimeDeltaPartialTick(false);
                                    boolean blink = stage >= 3 && cfgBool(FxConfig.HUD_BLINK, true);
                                    int color = blink
                                            ? (((int) (time / 2.0) & 1) == 0 ? colorBlinkA() : colorBlinkB())
                                            : baseColor(stage);
                                    int smallColor = blink ? color : colorSmall();
                                    Font font = mc.font;
                                    int screenWidth =
                                            Minecraft.getInstance().getWindow().getGuiScaledWidth();
                                    int screenHeight =
                                            Minecraft.getInstance().getWindow().getGuiScaledHeight();
                                    HudLayout.ensureLoaded(screenWidth, screenHeight);
                                    HudLayout.reloadIfChanged();
                                    int cx = screenWidth / 2 + cfgInt(FxConfig.HUD_X, 0);
                                    int baseY = screenHeight - 96 + cfgInt(FxConfig.HUD_Y, 0);
                                    int smallY = baseY + 23;
                                    int chargeX = 100;
                                    int chargeY = screenHeight / 2;
                                    if (HudLayout.visible(HudLayout.Element.CHARGE)) {
                                        HudLayout.push(graphics, HudLayout.Element.CHARGE, chargeX, chargeY, true);
                                        HudStatusPill.drawOverheatStatus(graphics, font, chargeX, chargeY, time);

                                        HudLayout.pop(graphics);
                                    }

                                    if (HudLayout.visible(HudLayout.Element.SPEED)) {
                                        HudLayout.push(
                                                graphics, HudLayout.Element.SPEED, cx - 130 - 100, baseY + 10, true);
                                        int leftAnchor = cx - 130;
                                        String speedText = String.format("%.0f", FxConfig.displaySpeed(kmh));
                                        String speedUnit = FxConfig.speedUnitLabel();
                                        int speedWidth = HudText.measure(font, speedText, 1.6F);
                                        int unitWidth = HudText.measure(font, speedUnit, 0.8F);
                                        int speedStart = leftAnchor - speedWidth - 3 - unitWidth;
                                        HudText.drawScaled(graphics, font, speedText, speedStart, baseY, 1.6F, color);
                                        HudText.drawScaled(
                                                graphics,
                                                font,
                                                speedUnit,
                                                speedStart + speedWidth + 3,
                                                baseY + Math.round(9.0F * 1.6F) - Math.round(9.0F * 0.8F),
                                                0.8F,
                                                smallColor);
                                        String machText = String.format("M %.2f", mach);
                                        HudText.drawScaled(
                                                graphics,
                                                font,
                                                machText,
                                                leftAnchor - HudText.measure(font, machText, 0.8F),
                                                smallY,
                                                0.8F,
                                                smallColor);
                                        HudLayout.pop(graphics);
                                    }

                                    if (HudLayout.visible(HudLayout.Element.CHUNK)) {
                                        HudLayout.push(graphics, HudLayout.Element.CHUNK, cx, smallY + 8, true);
                                        String chunkLabel = null;
                                        String chunkSubLabel = null;
                                        float chunkAlpha = 1.0F;
                                        if (ChunkSkip.isSkipping()) {
                                            chunkLabel = "CHUNK SKIPPING";
                                            chunkSubLabel = "LOD CONTACT OR HOVER LOADS";
                                            chunkAlpha = 0.06F + 0.94F * (0.5F + 0.5F * (float) Math.sin(time * 0.5));
                                        } else if (ChunkSkip.isSurfaceTpPending()) {
                                            chunkLabel = "TP RESCUE";
                                            chunkSubLabel = "WAITING FOR SURFACE";
                                        } else if (ChunkSkip.isFallbackLoading()) {
                                            chunkLabel = "GROUND CONTACT";
                                            chunkSubLabel = "LOADING CHUNKS";
                                        } else if (ChunkSkip.isLandingCountdownActive()
                                                || ChunkSkip.isTerrainLoading()) {
                                            chunkLabel = "CHUNK LOADING";
                                        }

                                        if (chunkLabel != null) {
                                            int alpha = (int) (255.0F * Math.max(0.0F, Math.min(1.0F, chunkAlpha)));
                                            HudText.drawScaled(
                                                    graphics,
                                                    font,
                                                    chunkLabel,
                                                    cx - HudText.measure(font, chunkLabel, 0.8F) / 2,
                                                    smallY,
                                                    0.8F,
                                                    alpha << 24 | 16777215);
                                            if (chunkSubLabel != null) {
                                                float subScale = 0.71999997F;
                                                int subY = smallY + Math.round(9.0F * 0.8F) + 1;
                                                int subAlpha = (int) ((alpha & 0xFF) * 0.85F);
                                                HudText.drawScaled(
                                                        graphics,
                                                        font,
                                                        chunkSubLabel,
                                                        cx - HudText.measure(font, chunkSubLabel, subScale) / 2,
                                                        subY,
                                                        subScale,
                                                        subAlpha << 24 | 16777215);
                                            }
                                        }

                                        HudLayout.pop(graphics);
                                    }

                                    if (HudLayout.visible(HudLayout.Element.ALTITUDE)) {
                                        HudLayout.push(
                                                graphics, HudLayout.Element.ALTITUDE, cx + 130 + 100, baseY + 10, true);
                                        int rightAnchor = cx + 130;
                                        String altText = String.format("%.0f", altitude);
                                        int altWidth = HudText.drawScaled(
                                                graphics, font, altText, rightAnchor, baseY, 1.6F, color);
                                        float unitScale = 0.9F;
                                        int unitY = (int) (baseY + 9.0F * 1.6F - 9.0F * unitScale);
                                        HudText.drawScaled(
                                                graphics,
                                                font,
                                                "m",
                                                rightAnchor + altWidth + 3,
                                                unitY,
                                                unitScale,
                                                smallColor);
                                        HudText.drawScaled(
                                                graphics,
                                                font,
                                                "STG " + stageLabel,
                                                rightAnchor,
                                                smallY,
                                                0.8F,
                                                smallColor);
                                        HudLayout.pop(graphics);
                                    }

                                    lastBarX = cx;
                                    lastBarY = smallY + Math.round(9.0F * 0.8F) + 5;
                                    lastBarWidth = 170;
                                    if (HudLayout.visible(HudLayout.Element.ALTITUDE)) {
                                        HudLayout.push(
                                                graphics, HudLayout.Element.ALTITUDE, cx + 130 + 100, baseY + 10, true);
                                        int rightAnchor = cx + 130;
                                        double vertical = FlightSpeed.measuredVertical;
                                        int arrowX = rightAnchor - 14;
                                        int arrowY = baseY + 2;
                                        if (vertical > 0.02) {
                                            drawArrow(graphics, arrowX, arrowY, true, color);
                                        } else if (vertical < -0.02) {
                                            drawArrow(graphics, arrowX, arrowY, false, color);
                                        } else {
                                            graphics.fill(arrowX, arrowY + 4, arrowX + 7, arrowY + 6, color);
                                        }

                                        HudLayout.pop(graphics);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    public static int chargeBarX() {
        return lastBarX;
    }

    public static int chargeBarY() {
        return lastBarY;
    }

    public static int chargeBarWidth() {
        return lastBarWidth;
    }

    private static void drawArrow(GuiGraphicsExtractor graphics, int x, int bottomY, boolean up, int colour) {
        int glow = (colour >>> 24 & 0xFF) / 3;
        int glowColour = glow << 24 | 3718648;
        int cx = x + 3;
        if (up) {
            line(graphics, cx - 3, bottomY + 7, cx, bottomY + 1, 3, glowColour);
            line(graphics, cx, bottomY + 1, cx + 3, bottomY + 7, 3, glowColour);
            line(graphics, cx - 3, bottomY + 7, cx, bottomY + 1, 1, colour);
            line(graphics, cx, bottomY + 1, cx + 3, bottomY + 7, 1, colour);
        } else {
            line(graphics, cx - 3, bottomY + 1, cx, bottomY + 7, 3, glowColour);
            line(graphics, cx, bottomY + 7, cx + 3, bottomY + 1, 3, glowColour);
            line(graphics, cx - 3, bottomY + 1, cx, bottomY + 7, 1, colour);
            line(graphics, cx, bottomY + 7, cx + 3, bottomY + 1, 1, colour);
        }
    }

    private static void line(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, int thickness, int colour) {
        int dx = Math.abs(x1 - x0);
        int dy = Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1;
        int sy = y0 < y1 ? 1 : -1;
        int err = dx - dy;
        int half = thickness / 2;

        while (true) {
            graphics.fill(x0 - half, y0 - half, x0 - half + thickness, y0 - half + thickness, colour);
            if (x0 == x1 && y0 == y1) {
                return;
            }

            int e2 = err * 2;
            if (e2 > -dy) {
                err -= dy;
                x0 += sx;
            }

            if (e2 < dx) {
                err += dx;
                y0 += sy;
            }
        }
    }

    private static int baseColor(int stage) {
        return colorBig();
    }

    private static boolean cfgBool(ConfigSpec.BooleanValue value, boolean fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get() : fallback;
    }

    private static int cfgInt(ConfigSpec.IntValue value, int fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get() : fallback;
    }
}
