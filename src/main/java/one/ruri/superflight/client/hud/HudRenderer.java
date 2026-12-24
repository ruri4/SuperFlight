package one.ruri.superflight.client.hud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.FxTheme;
import one.ruri.superflight.client.flight.BorderDash;
import one.ruri.superflight.client.flight.DabrBoost;
import one.ruri.superflight.client.flight.ElytraPhysics;
import one.ruri.superflight.client.flight.HeatAlarm;
import one.ruri.superflight.client.flight.Stage3Sequence;
import one.ruri.superflight.client.render.CountdownOverlay;
import one.ruri.superflight.client.world.ChunkSkip;
import one.ruri.superflight.config.ConfigSpec;

public class HudRenderer {
    private static final double KMH_PER_BLOCK_PER_TICK = 72.0;
    private static final double MACH_PER_BLOCK_PER_TICK = 0.05830903790087463;
    private static final int COLUMN_SPACING = 130;
    private static final float BIG_SCALE = 1.6F;
    private static final float UNIT_SCALE = 0.8F;
    private static final float SMALL_SCALE = 0.8F;
    private static final int SMALL_ROW = 23;
    private static final int BAR_WIDTH = 170;
    private static final float TAG_SCALE = 0.62F;
    private static Vec3 lastSamplePos;
    private static long lastSampleTick = -1L;
    private static double measuredSpeed;
    private static double measuredVertical;
    private static int lastBarX;
    private static int lastBarY;
    private static int lastBarWidth;
    private static float statusOpen;
    private static long statusFrameNanos;
    private static float chargeVis;
    private static boolean wasCharging;
    private static final float PILL_OPEN = 0.07F;
    private static final int[] FONT_SIZES = new int[] {12, 20, 30, 40, 60};
    private static final Identifier[] FONTS = new Identifier[FONT_SIZES.length];
    private static final int[] SPEC_SIZES;
    private static final Identifier[][] SPEC_FONTS;

    public static double kmhPerBlockTick() {
        return 72.0;
    }

    public static double machPerBlockTick() {
        return 0.05830903790087463;
    }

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

    public static void sampleSpeed() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null && mc.level != null) {
            Vec3 pos = player.position();
            long now = mc.level.getGameTime();
            if (lastSamplePos != null && now == lastSampleTick + 1L) {
                double moved = pos.distanceTo(lastSamplePos);
                double teleportLimit = BorderDash.isActive()
                        ? 5000000.0
                        : Math.max(2000.0, player.getDeltaMovement().length() * 10.0);
                if (moved < teleportLimit) {
                    measuredSpeed = moved;
                    measuredVertical = pos.y - lastSamplePos.y;
                }
            }

            lastSamplePos = pos;
            lastSampleTick = now;
        } else {
            lastSamplePos = null;
            measuredSpeed = 0.0;
        }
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
                                int stage = DabrBoost.getStage();
                                if (stage != 0 || !cfgBool(FxConfig.HUD_ONLY_IN_OVERDRIVE, true)) {
                                    Vec3 motion = player.getDeltaMovement();
                                    double blocksPerTick = measuredSpeed;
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
                                        drawOverheatStatus(graphics, font, chargeX, chargeY, time);

                                        HudLayout.pop(graphics);
                                    }

                                    if (HudLayout.visible(HudLayout.Element.SPEED)) {
                                        HudLayout.push(
                                                graphics, HudLayout.Element.SPEED, cx - 130 - 100, baseY + 10, true);
                                        int leftAnchor = cx - 130;
                                        String speedText = String.format("%.0f", FxConfig.displaySpeed(kmh));
                                        String speedUnit = FxConfig.speedUnitLabel();
                                        int speedWidth = measure(font, speedText, 1.6F);
                                        int unitWidth = measure(font, speedUnit, 0.8F);
                                        int speedStart = leftAnchor - speedWidth - 3 - unitWidth;
                                        drawScaled(graphics, font, speedText, speedStart, baseY, 1.6F, color);
                                        drawScaled(
                                                graphics,
                                                font,
                                                speedUnit,
                                                speedStart + speedWidth + 3,
                                                baseY + Math.round(9.0F * 1.6F) - Math.round(9.0F * 0.8F),
                                                0.8F,
                                                smallColor);
                                        String machText = String.format("M %.2f", mach);
                                        drawScaled(
                                                graphics,
                                                font,
                                                machText,
                                                leftAnchor - measure(font, machText, 0.8F),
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
                                            drawScaled(
                                                    graphics,
                                                    font,
                                                    chunkLabel,
                                                    cx - measure(font, chunkLabel, 0.8F) / 2,
                                                    smallY,
                                                    0.8F,
                                                    alpha << 24 | 16777215);
                                            if (chunkSubLabel != null) {
                                                float subScale = 0.71999997F;
                                                int subY = smallY + Math.round(9.0F * 0.8F) + 1;
                                                int subAlpha = (int) ((alpha & 0xFF) * 0.85F);
                                                drawScaled(
                                                        graphics,
                                                        font,
                                                        chunkSubLabel,
                                                        cx - measure(font, chunkSubLabel, subScale) / 2,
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
                                        int altWidth =
                                                drawScaled(graphics, font, altText, rightAnchor, baseY, 1.6F, color);
                                        float unitScale = 0.9F;
                                        int unitY = (int) (baseY + 9.0F * 1.6F - 9.0F * unitScale);
                                        drawScaled(
                                                graphics,
                                                font,
                                                "m",
                                                rightAnchor + altWidth + 3,
                                                unitY,
                                                unitScale,
                                                smallColor);
                                        drawScaled(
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
                                        double vertical = measuredVertical;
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

    private static void drawOverheatStatus(GuiGraphicsExtractor graphics, Font font, int cx, int y, double time) {
        boolean charging = Stage3Sequence.getState() == 1;
        boolean alarm = HeatAlarm.active();
        boolean overdrive = DabrBoost.getStage() == 3 && Stage3Sequence.isBurning();
        int cooldown = Math.max(0, DabrBoost.getCooldownTicks());
        int tagColour;
        String tag;
        if (alarm) {
            double pulse = 0.5 + 0.5 * Math.abs(Math.sin(time * 2.2));
            int alpha = (int) (255.0 * (0.45 + 0.55 * pulse));
            tag = "OVERHEAT";
            tagColour = alpha << 24 | 16726830;
        } else if (overdrive) {
            double pulse = 0.5 + 0.5 * Math.abs(Math.sin(time * 1.4));
            int alpha = (int) (255.0 * (0.55 + 0.45 * pulse));
            tag = "OVERDRIVE";
            tagColour = alpha << 24 | 15398655;
        } else if (charging) {
            tag = "CHARGING";
            tagColour = -6498049;
        } else if (cooldown > 0) {
            tag = "COOLDOWN";
            tagColour = -9531488;
        } else {
            tag = "READY";
            tagColour = -8405025;
        }

        drawScaled(graphics, font, tag, cx - measure(font, tag, 0.62F) / 2, y - 10, 0.62F, tagColour);
        int halfMax = 85;
        if (!charging) {
            wasCharging = false;
        }

        boolean resting = !charging && !overdrive && cooldown <= 0;
        float targetOpen = resting ? 0.07F : 1.0F;
        long nowNanos = System.nanoTime();
        float statusDt =
                statusFrameNanos == 0L ? 0.016F : Math.min(0.1F, (float) (nowNanos - statusFrameNanos) / 1.0E9F);
        statusFrameNanos = nowNanos;
        statusOpen = statusOpen + (targetOpen - statusOpen) * Math.min(1.0F, statusDt * 9.0F);
        int openHalf = Math.max(5, Math.round(halfMax * statusOpen));
        if (resting) {
            float blink = 0.45F + 0.55F * (0.5F + 0.5F * (float) Math.sin(time * 0.25));
            drawPill(graphics, cx, y, 6, (int) (255.0F * blink) << 24 | 16777215);
        } else if (alarm) {
            graphics.fill(cx - halfMax, y, cx + halfMax, y + 2, 1142956064);
            double pulse = 0.5 + 0.5 * Math.abs(Math.sin(time * 2.2));
            int alpha = (int) (255.0 * (0.45 + 0.55 * pulse));
            graphics.fill(cx - halfMax, y, cx + halfMax, y + 2, alpha << 24 | 16726830);
        } else if (overdrive) {
            graphics.fill(cx - halfMax, y, cx + halfMax, y + 2, 1142956064);
            double pulse = 0.5 + 0.5 * Math.abs(Math.sin(time * 1.4));
            int alpha = (int) (255.0 * (0.55 + 0.45 * pulse));
            graphics.fill(cx - halfMax, y, cx + halfMax, y + 2, alpha << 24 | 15398655);
        } else if (charging) {
            int total = Math.max(1, Stage3Sequence.totalCountdownTicks());
            float targetCharge = 1.0F - Math.min(1.0F, (float) Stage3Sequence.countdownTicksLeft() / total);
            if (!wasCharging) {
                chargeVis = 0.0F;
                wasCharging = true;
            }

            chargeVis = chargeVis + (targetCharge - chargeVis) * Math.min(1.0F, statusDt * 14.0F);
            graphics.fill(cx - openHalf, y - 1, cx + openHalf, y, -2002200321);
            graphics.fill(cx - openHalf, y + 2, cx + openHalf, y + 3, -2002200321);
            int half = Math.round(openHalf * chargeVis);
            if (half > 0) {
                graphics.fill(cx - half, y, cx + half, y + 2, -4200449);
            }
        } else {
            int total = (int) Math.max(1L, cooldownTotalTicks());
            graphics.fill(cx - openHalf, y - 1, cx + openHalf, y, -2002200321);
            graphics.fill(cx - openHalf, y + 2, cx + openHalf, y + 3, -2002200321);
            int half = Math.round(openHalf * Math.min(1.0F, (float) cooldown / total));
            if (half > 0) {
                float pulseCooldown = 0.55F + 0.45F * Math.abs((float) Math.sin(time * 0.22));
                int alphaCooldown = (int) (255.0F * pulseCooldown);
                graphics.fill(cx - half, y, cx + half, y + 2, alphaCooldown << 24 | 8368383);
            }

            if (openHalf <= 7) {
                float blink = 0.45F + 0.55F * (0.5F + 0.5F * (float) Math.sin(time * 0.25));
                drawPill(graphics, cx, y, 6, (int) (255.0F * blink) << 24 | 16777215);
            }
        }
    }

    private static void drawPill(GuiGraphicsExtractor graphics, int cx, int y, int halfWidth, int colour) {
        graphics.fill(cx - halfWidth, y, cx + halfWidth, y + 2, colour);
        graphics.fill(cx - halfWidth + 1, y - 1, cx + halfWidth - 1, y + 3, colour);
    }

    private static long cooldownTotalTicks() {
        return FxConfig.SPEC.isLoaded() ? Math.max(1, FxConfig.STAGE3_COOLDOWN.get()) : 400L;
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

    private static int fontIndexFor(float targetScreenPx) {
        int best = 0;
        float bestDiff = 3.4028235E38F;

        for (int i = 0; i < FONT_SIZES.length; i++) {
            float diff = Math.abs(FONT_SIZES[i] - targetScreenPx);
            if (diff < bestDiff) {
                bestDiff = diff;
                best = i;
            }
        }

        return best;
    }

    public static int drawScaled(
            GuiGraphicsExtractor graphics, Font font, String text, int x, int y, float scale, int color) {
        int guiScale = Math.max(1, (int) Minecraft.getInstance().getWindow().getGuiScale());
        int index = fontIndexFor(Math.max(4.0F, 8.0F * scale * guiScale));
        float runScale = 8.0F * scale / FONT_SIZES[index];
        Component component =
                Component.literal(text).withStyle(style -> style.withFont(new FontDescription.Resource(FONTS[index])));
        graphics.pose().pushMatrix();
        graphics.pose().translate((float) (x), (float) (y));
        graphics.pose().pushMatrix();
        graphics.pose().scale(runScale, runScale);
        graphics.text(font, component, 0, 0, HudFx.fade(color), false);
        graphics.pose().popMatrix();
        graphics.pose().popMatrix();
        return Math.round(font.width(component) * runScale);
    }

    public static int measure(Font font, String text, float scale) {
        int guiScale = Math.max(1, (int) Minecraft.getInstance().getWindow().getGuiScale());
        int index = fontIndexFor(Math.max(4.0F, 8.0F * scale * guiScale));
        float runScale = 8.0F * scale / FONT_SIZES[index];
        Component component =
                Component.literal(text).withStyle(style -> style.withFont(new FontDescription.Resource(FONTS[index])));
        return Math.round(font.width(component) * runScale);
    }

    private static int familyIndex(String family) {
        if ("rajdhani".equalsIgnoreCase(family)) {
            return 1;
        } else {
            return "ibmplexmono".equalsIgnoreCase(family) ? 2 : 0;
        }
    }

    private static int specFontIndexFor(float target) {
        int best = 0;
        float diff = 3.4028235E38F;

        for (int i = 0; i < SPEC_SIZES.length; i++) {
            float d = Math.abs(SPEC_SIZES[i] - target);
            if (d < diff) {
                diff = d;
                best = i;
            }
        }

        return best;
    }

    public static int drawScaledFont(
            GuiGraphicsExtractor graphics,
            Font font,
            String text,
            int x,
            int y,
            float scale,
            int color,
            String family) {
        float size = 8.0F * scale;
        MsdfFont.draw(graphics, text, x, y + size * 0.84F, size, color);
        return Math.round(MsdfFont.width(text, size));
    }

    public static void drawHudString(GuiGraphicsExtractor graphics, String text, int x, int y, int color) {
        float size = 8.0F;
        MsdfFont.draw(graphics, text, x, y + size * 0.84F, size, color);
    }

    public static int measureFont(Font font, String text, float scale, String family) {
        return Math.round(MsdfFont.width(text, 8.0F * scale));
    }

    public static double measuredKmh() {
        return measuredSpeed * 72.0;
    }

    public static double measuredVertical() {
        return measuredVertical;
    }

    public static double measuredMach() {
        return measuredSpeed * 0.05830903790087463;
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

    static {
        for (int i = 0; i < FONT_SIZES.length; i++) {
            FONTS[i] = Identifier.fromNamespaceAndPath("superflight", "hud_michroma_" + FONT_SIZES[i]);
        }

        SPEC_SIZES = new int[] {12, 20, 30, 40, 60};
        SPEC_FONTS = new Identifier[3][5];

        for (int i = 0; i < SPEC_SIZES.length; i++) {
            SPEC_FONTS[0][i] = Identifier.fromNamespaceAndPath("superflight", "hud_michroma_" + SPEC_SIZES[i]);
            SPEC_FONTS[1][i] = Identifier.fromNamespaceAndPath("superflight", "f_rajdhani_" + SPEC_SIZES[i]);
            SPEC_FONTS[2][i] = Identifier.fromNamespaceAndPath("superflight", "f_ibmplexmono_" + SPEC_SIZES[i]);
        }
    }
}
