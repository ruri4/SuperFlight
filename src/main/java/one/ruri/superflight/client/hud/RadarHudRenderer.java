package one.ruri.superflight.client.hud;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.server.packs.resources.ResourceProvider;
import net.minecraft.util.Mth;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.flight.FlightState;
import one.ruri.superflight.client.render.MachRender;
import org.joml.Matrix3x2f;

public final class RadarHudRenderer {
    private static final GuiPipeline TERRAIN_PIPELINE =
            MachRender.createHudPipeline("mach_hud_radar_terrain", "core/mach_hud_radar_terrain", false, false);
    private static final GuiPipeline OVERLAY_PIPELINE =
            MachRender.createHudPipeline("mach_hud_radar_overlay", "core/mach_hud_radar_overlay", false, false);
    private static final GuiPipeline VECTOR_PIPELINE =
            MachRender.createHudPipeline("mach_hud_radar_vector", "core/mach_hud_radar_vector", false, false);

    private static final float PAD_X = 14.0F;
    private static final float PAD_TOP = 14.0F;
    private static final float PAD_BOTTOM = 26.0F;
    private static final float MIN_HEIGHT_Y = -64.0F;
    private static final float HEIGHT_SPAN = 384.0F;
    private static final float CONTOUR_STEP_BLOCKS = 16.0F;
    private static final float RING_THICKNESS = 1.25F;
    private static final float SWEEP_SPEED = 1.8F;
    private static final float RANGE_LABEL_ALPHA = 0.78F;
    private static final float NORTH_LABEL_SIZE = 7.5F;
    private static final float COORD_GAP = 6.0F;
    private static final float SCREEN_EDGE = 4.0F;
    private static final float BACKDROP_ALPHA = 0.62F;
    private static final float OFFSCREEN_PAD = 12.0F;

    private static final int GRID_RADIUS = RadarTracker.GRID_RADIUS;
    private static final int GRID_DIM = GRID_RADIUS * 2 + 1;
    private static final int GRID_CELLS = GRID_DIM * GRID_DIM;
    private static final int MAX_QUADS = (GRID_RADIUS * 2) * (GRID_RADIUS * 2);
    private static final float[] CELL_X = new float[GRID_CELLS];
    private static final float[] CELL_Y = new float[GRID_CELLS];
    private static final boolean[] CELL_VALID = new boolean[GRID_CELLS];
    private static final byte[] CELL_R = new byte[GRID_CELLS];
    private static final byte[] CELL_G = new byte[GRID_CELLS];
    private static final byte[] CELL_B = new byte[GRID_CELLS];
    private static final int[] QUAD_CORNERS = new int[MAX_QUADS * 4];
    private static final RadarTracker.CellSample SAMPLE = new RadarTracker.CellSample();

    private static final long START_NANOS = System.nanoTime();

    private RadarHudRenderer() {}

    public static void onRegisterShaders(ResourceProvider resourceProvider) {}

    public static void onRenderGuiPost(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (!FxConfig.radarEnabled()
                || mc.level == null
                || mc.player == null
                || mc.player.isSpectator()
                || mc.gui.hud.isHidden()) {
            return;
        }

        float presence = FxConfig.radarAlwaysShow() ? 1.0F : HudPresence.now();
        if (presence <= 0.0F) {
            return;
        }

        LocalPlayer player = mc.player;

        float guiWidth = graphics.guiWidth();
        float guiHeight = graphics.guiHeight();
        float diameter = FxConfig.radarSize();
        float radius = diameter * 0.5F;
        float cx = centreX(guiWidth, radius);
        float cy = centreY(guiHeight, radius);

        float pt = deltaTracker.getGameTimeDeltaPartialTick(false);
        double px = Mth.lerp(pt, player.xo, player.getX());
        double py = Mth.lerp(pt, player.yo, player.getY());
        double pz = Mth.lerp(pt, player.zo, player.getZ());
        float headingRad = (float) Math.toRadians(player.getViewYRot(pt));
        double fwdX = -Math.sin(headingRad);
        double fwdZ = Math.cos(headingRad);
        double rightX = -Math.cos(headingRad);
        double rightZ = -Math.sin(headingRad);

        int themeRgb = UiSkin.mainRgb();
        float baseR = ((themeRgb >>> 16) & 0xFF) / 255.0F;
        float baseG = ((themeRgb >>> 8) & 0xFF) / 255.0F;
        float baseB = (themeRgb & 0xFF) / 255.0F;
        float opacity = (float) FxConfig.radarOpacity() * HudPop.fade(presence);
        if (opacity <= 0.003F) {
            return;
        }
        float redness = FlightState.current().stage() >= 3 ? 0.65F : 0.0F;
        float offline = HudFx.offline();
        float time = (float) ((System.nanoTime() - START_NANOS) * 1.0E-9);
        graphics.pose().pushMatrix();
        HudPop.pull(graphics, presence, cx, cy);
        float poseScale = UiScale.poseScale(graphics);
        float pcx = UiScale.poseX(graphics, cx, cy);
        float pcy = UiScale.poseY(graphics, cx, cy);
        float range = RadarTracker.displayRange();
        int step = RadarTracker.cellStep();
        boolean terrainOn = FxConfig.radarTerrain() && RadarTracker.terrainSupported();

        int glassArgb = (Math.round(255.0F * BACKDROP_ALPHA * opacity) << 24) | 0x05080D;
        HudShape.roundedBox(
                graphics,
                cx - radius,
                cy - radius,
                diameter,
                diameter,
                radius,
                glassArgb,
                0,
                0.0F,
                0,
                0.0F,
                1.0F,
                0.0F,
                0.0F,
                0.0F,
                time);

        if (terrainOn && range > 0.0F && step > 0) {
            renderTerrain(
                    graphics, cx, cy, radius, diameter, pcx, pcy, poseScale, py, range, step, px, pz, fwdX, fwdZ,
                    rightX, rightZ, baseR, baseG, baseB, opacity, offline, time, redness);
        }

        byte[] overlayUbo = MachRender.packFloats(
                pcx,
                pcy,
                radius * poseScale,
                headingRad,
                baseR,
                baseG,
                baseB,
                opacity,
                time,
                offline,
                redness,
                terrainOn ? 1.0F : 0.0F,
                RING_THICKNESS * poseScale,
                SWEEP_SPEED,
                0.0F,
                0.0F);
        float overlayX0 = cx - radius - 10.0F;
        float overlayY0 = cy - radius - 10.0F;
        float overlaySize = diameter + 20.0F;
        MachRender.submitHudQuad(
                graphics,
                OVERLAY_PIPELINE,
                overlayX0,
                overlayY0,
                overlayX0 + overlaySize,
                overlayY0 + overlaySize,
                -1,
                overlayUbo);

        if (FxConfig.radarBlips() && range > 0.0F) {
            renderBlips(
                    graphics, cx, cy, radius, diameter, pcx, pcy, poseScale, range, px, py, pz, fwdX, fwdZ, rightX,
                    rightZ, opacity, themeRgb, offline);
        }
        renderLabels(graphics, cx, cy, radius, headingRad, range, opacity);
        if (FxConfig.radarCoordinates()) {
            renderCoords(graphics, px, py, pz, cx, cy + radius + 10.5F, withAlpha(UiSkin.textRgb(), opacity));
        }
        graphics.pose().popMatrix();
    }

    static float centreX(float guiWidth, float radius) {
        return switch (FxConfig.radarCorner()) {
            case TOP_RIGHT, BOTTOM_RIGHT -> guiWidth - PAD_X - radius;
            case TOP_LEFT, BOTTOM_LEFT -> PAD_X + radius;
        };
    }

    static float centreY(float guiHeight, float radius) {
        return switch (FxConfig.radarCorner()) {
            case TOP_RIGHT, TOP_LEFT -> PAD_TOP + radius;
            case BOTTOM_RIGHT, BOTTOM_LEFT -> guiHeight - PAD_BOTTOM - radius;
        };
    }

    private static void renderTerrain(
            GuiGraphicsExtractor graphics,
            float cx,
            float cy,
            float radius,
            float diameter,
            float pcx,
            float pcy,
            float poseScale,
            double py,
            float range,
            int step,
            double px,
            double pz,
            double fwdX,
            double fwdZ,
            double rightX,
            double rightZ,
            float baseR,
            float baseG,
            float baseB,
            float opacity,
            float offline,
            float time,
            float redness) {
        int originX = Math.floorDiv((int) Math.floor(px), step) * step + (step >> 1);
        int originZ = Math.floorDiv((int) Math.floor(pz), step) * step + (step >> 1);
        double pxPerBlock = radius / range;
        float cullRadius = radius + (float) (step * pxPerBlock * 1.5F);
        float cullSq = cullRadius * cullRadius;

        for (int j = 0; j < GRID_DIM; j++) {
            int wz = originZ + (j - GRID_RADIUS) * step;
            for (int i = 0; i < GRID_DIM; i++) {
                int wx = originX + (i - GRID_RADIUS) * step;
                RadarTracker.sampleCached(wx, wz, SAMPLE);
                int idx = j * GRID_DIM + i;
                double dx = wx - px;
                double dz = wz - pz;
                double localRight = dx * rightX + dz * rightZ;
                double localFwd = dx * fwdX + dz * fwdZ;
                CELL_X[idx] = cx + (float) (localRight * pxPerBlock);
                CELL_Y[idx] = cy - (float) (localFwd * pxPerBlock);
                boolean valid = SAMPLE.valid;
                CELL_VALID[idx] = valid;
                if (valid) {
                    float normH = (SAMPLE.height - MIN_HEIGHT_Y) / HEIGHT_SPAN;
                    normH = Math.max(0.0F, Math.min(1.0F, normH));
                    CELL_R[idx] = (byte) Math.round(normH * 255.0F);
                    CELL_G[idx] = (byte) 255;
                    CELL_B[idx] = (byte) (SAMPLE.water ? 255 : 0);
                } else {
                    CELL_R[idx] = 0;
                    CELL_G[idx] = 0;
                    CELL_B[idx] = 0;
                }
            }
        }

        int quadCount = 0;
        int span = GRID_RADIUS * 2;
        for (int j = 0; j < span; j++) {
            for (int i = 0; i < span; i++) {
                int c00 = j * GRID_DIM + i;
                int c10 = c00 + 1;
                int c01 = c00 + GRID_DIM;
                int c11 = c01 + 1;
                if (!CELL_VALID[c00] && !CELL_VALID[c10] && !CELL_VALID[c01] && !CELL_VALID[c11]) {
                    continue;
                }
                float qx = (CELL_X[c00] + CELL_X[c11]) * 0.5F - cx;
                float qy = (CELL_Y[c00] + CELL_Y[c11]) * 0.5F - cy;
                if (qx * qx + qy * qy > cullSq) {
                    continue;
                }
                int base = quadCount * 4;
                QUAD_CORNERS[base] = c00;
                QUAD_CORNERS[base + 1] = c01;
                QUAD_CORNERS[base + 2] = c11;
                QUAD_CORNERS[base + 3] = c10;
                quadCount++;
            }
        }
        if (quadCount == 0) {
            return;
        }

        byte[] terrainUbo = MachRender.packFloats(
                pcx,
                pcy,
                radius * poseScale,
                (float) py,
                baseR,
                baseG,
                baseB,
                opacity,
                CONTOUR_STEP_BLOCKS,
                offline,
                time,
                redness,
                MIN_HEIGHT_Y,
                HEIGHT_SPAN,
                0.0F,
                0.0F);
        float pad = 20.0F;
        ScreenRectangle rawBounds = new ScreenRectangle(
                (int) Math.floor(cx - radius - pad),
                (int) Math.floor(cy - radius - pad),
                Math.max(1, (int) Math.ceil(diameter + pad * 2.0F)),
                Math.max(1, (int) Math.ceil(diameter + pad * 2.0F)));
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        int finalQuadCount = quadCount;
        MachRender.submitHudMesh(
                graphics, TERRAIN_PIPELINE, TextureSetup.noTexture(), rawBounds, terrainUbo, consumer -> {
                    for (int q = 0; q < finalQuadCount; q++) {
                        int base = q * 4;
                        for (int k = 0; k < 4; k++) {
                            int c = QUAD_CORNERS[base + k];
                            consumer.addVertexWith2DPose(pose, CELL_X[c], CELL_Y[c])
                                    .setUv(0.0F, 0.0F)
                                    .setColor(CELL_R[c] & 0xFF, CELL_G[c] & 0xFF, CELL_B[c] & 0xFF, 255);
                        }
                    }
                });
    }

    private static void renderBlips(
            GuiGraphicsExtractor graphics,
            float cx,
            float cy,
            float radius,
            float diameter,
            float pcx,
            float pcy,
            float poseScale,
            float range,
            double px,
            double py,
            double pz,
            double fwdX,
            double fwdZ,
            double rightX,
            double rightZ,
            float opacity,
            int themeRgb,
            float offline) {
        List<RadarTracker.Blip> liveBlips = RadarTracker.blips();
        if (liveBlips.isEmpty()) {
            return;
        }
        List<RadarTracker.Blip> blips = List.copyOf(liveBlips);

        float pxPerBlock = radius / range;
        byte[] vectorUbo =
                MachRender.packFloats(pcx, pcy, (radius + 6.0F) * poseScale, offline, opacity, 0.0F, 0.0F, 0.0F);
        float pad = OFFSCREEN_PAD;
        ScreenRectangle rawBounds = new ScreenRectangle(
                (int) Math.floor(cx - radius - pad),
                (int) Math.floor(cy - radius - pad),
                Math.max(1, (int) Math.ceil(diameter + pad * 2.0F)),
                Math.max(1, (int) Math.ceil(diameter + pad * 2.0F)));
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        MachRender.submitHudMesh(
                graphics, VECTOR_PIPELINE, TextureSetup.noTexture(), rawBounds, vectorUbo, consumer -> {
                    for (RadarTracker.Blip blip : blips) {
                        double dx = blip.x() - px;
                        double dz = blip.z() - pz;
                        double localRight = dx * rightX + dz * rightZ;
                        double localFwd = dx * fwdX + dz * fwdZ;
                        float ox = (float) (localRight * pxPerBlock);
                        float oy = (float) (-localFwd * pxPerBlock);
                        float bx = cx + ox;
                        float by = cy + oy;
                        double dist = Math.hypot(ox, oy);
                        int argb = blipColor(blip, themeRgb);
                        int cr = (argb >>> 16) & 0xFF;
                        int cg = (argb >>> 8) & 0xFF;
                        int cb = argb & 0xFF;

                        if (dist <= radius - 3.5F) {
                            double speed = Math.hypot(blip.vx(), blip.vz());
                            if (speed > 1.5) {
                                double vRight = blip.vx() * rightX + blip.vz() * rightZ;
                                double vFwd = blip.vx() * fwdX + blip.vz() * fwdZ;
                                float ux = (float) (vRight / speed);
                                float uy = (float) (-vFwd / speed);
                                float len = (float) Math.min(14.0, speed * 5.0 * pxPerBlock);
                                if (len > 0.5F) {
                                    float ex = bx + ux * len;
                                    float ey = by + uy * len;
                                    float nx = -uy * 0.65F;
                                    float ny = ux * 0.65F;
                                    emitQuad(
                                            consumer, pose, bx + nx, by + ny, ex + nx, ey + ny, ex - nx, ey - ny,
                                            bx - nx, by - ny, cr, cg, cb, 150);
                                }
                            }

                            float hs = blip.flying() ? 3.0F : 2.4F;
                            emitDiamond(consumer, pose, bx, by, hs + 0.8F, 0, 0, 0, 190);
                            emitDiamond(consumer, pose, bx, by, hs, cr, cg, cb, 255);
                            double dy = blip.y() - py;
                            if (dy >= 16.0) {
                                emitCaret(consumer, pose, bx, by - hs - 3.0F, true, cr, cg, cb, 230);
                            } else if (dy <= -16.0) {
                                emitCaret(consumer, pose, bx, by + hs + 3.0F, false, cr, cg, cb, 230);
                            }
                        } else {
                            double inv = 1.0 / dist;
                            float ux = (float) (ox * inv);
                            float uy = (float) (oy * inv);
                            float rim = radius - 1.5F;
                            float rx = cx + ux * rim;
                            float ry = cy + uy * rim;
                            float tipX = rx + ux * 2.5F;
                            float tipY = ry + uy * 2.5F;
                            float baseX = rx - ux * 1.2F;
                            float baseY = ry - uy * 1.2F;
                            float perpX = -uy;
                            float perpY = ux;
                            float halfBase = 2.4F;
                            emitTri(
                                    consumer,
                                    pose,
                                    tipX,
                                    tipY,
                                    baseX + perpX * halfBase,
                                    baseY + perpY * halfBase,
                                    baseX - perpX * halfBase,
                                    baseY - perpY * halfBase,
                                    cr,
                                    cg,
                                    cb,
                                    255);
                        }
                    }
                });
    }

    private static int blipColor(RadarTracker.Blip blip, int themeRgb) {
        int stage = blip.stage();
        if (stage >= 3) {
            return 0xFFFF4030;
        }
        if (stage == 2) {
            return 0xFF5CE6FF;
        }
        if (stage == 1) {
            return 0xFFA8F4FF;
        }
        int rgb = blip.flying() ? themeRgb : UiSkin.textRgb();
        return 0xFF000000 | (rgb & 0xFFFFFF);
    }

    private static void renderLabels(
            GuiGraphicsExtractor graphics,
            float cx,
            float cy,
            float radius,
            float headingRad,
            float range,
            float opacity) {
        if (range <= 0.0F) {
            return;
        }

        int textRgb = UiSkin.textRgb();
        float nx = cx + (float) Math.sin(headingRad) * (radius - 11.0F);
        float ny = cy + (float) Math.cos(headingRad) * (radius - 11.0F);
        drawCenteredText(graphics, "N", nx, ny, NORTH_LABEL_SIZE, withAlpha(textRgb, opacity));

        if (!FxConfig.radarRangeLabel()) {
            return;
        }

        String rangeText;
        if (range >= 1000.0F) {
            rangeText = String.format(Locale.ROOT, "%.1fKM", (double) range / 1000.0D);
        } else {
            rangeText = (int) Math.round(range / 10.0F) * 10 + "M";
        }
        MsdfFont.setOutlined(true);
        float rangeY = cy + radius + (FxConfig.radarCoordinates() ? 20.0F : 10.5F);
        drawCenteredText(
                graphics,
                "RANGE " + rangeText,
                cx,
                rangeY,
                NORTH_LABEL_SIZE,
                withAlpha(textRgb, opacity * RANGE_LABEL_ALPHA));
        MsdfFont.setOutlined(false);
    }

    private static void renderCoords(
            GuiGraphicsExtractor graphics, double px, double py, double pz, float cx, float y, int color) {
        String[] parts = {"X " + Mth.floor(px), "Y " + Mth.floor(py), "Z " + Mth.floor(pz)};
        float[] widths = new float[parts.length];
        float total = COORD_GAP * (parts.length - 1);
        for (int i = 0; i < parts.length; i++) {
            // Measured with the widest digit, so the row holds still while the numbers change.
            widths[i] = textWidth(parts[i].replaceAll("\\d", "0"), NORTH_LABEL_SIZE);
            total += widths[i];
        }

        float x = Math.clamp(cx - total * 0.5F, SCREEN_EDGE, graphics.guiWidth() - SCREEN_EDGE - total);
        MsdfFont.setOutlined(true);
        for (int i = 0; i < parts.length; i++) {
            drawText(graphics, parts[i], x, y, NORTH_LABEL_SIZE, color);
            x += widths[i] + COORD_GAP;
        }
        MsdfFont.setOutlined(false);
    }

    private static void drawCenteredText(
            GuiGraphicsExtractor graphics, String text, float centerX, float centerY, float size, int color) {
        drawText(graphics, text, centerX - textWidth(text, size) * 0.5F, centerY, size, color);
    }

    private static boolean usesHudFont(String text, float size) {
        return !UiSkin.vanilla() && MsdfFont.supports(text, size);
    }

    private static float textWidth(String text, float size) {
        return usesHudFont(text, size)
                ? MsdfFont.width(text, size)
                : HudRenderer.measure(Minecraft.getInstance().font, text, size / 8.0F);
    }

    private static void drawText(
            GuiGraphicsExtractor graphics, String text, float x, float centerY, float size, int color) {
        if ((color >>> 24) == 0) {
            return;
        }
        if (usesHudFont(text, size)) {
            MsdfFont.drawPlain(graphics, text, x, centerY + size * 0.35F, size, color);
            return;
        }
        Font font = Minecraft.getInstance().font;
        float scale = size / 8.0F;
        HudRenderer.drawScaled(graphics, font, text, Math.round(x), Math.round(centerY - 4.0F * scale), scale, color);
    }

    private static int withAlpha(int rgb, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255.0F)));
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    private static void emitDiamond(
            VertexConsumer consumer, Matrix3x2f pose, float x, float y, float half, int r, int g, int b, int a) {
        emitQuad(consumer, pose, x, y - half, x + half, y, x, y + half, x - half, y, r, g, b, a);
    }

    private static void emitQuad(
            VertexConsumer consumer,
            Matrix3x2f pose,
            float x0,
            float y0,
            float x1,
            float y1,
            float x2,
            float y2,
            float x3,
            float y3,
            int r,
            int g,
            int b,
            int a) {
        emitVertex(consumer, pose, x0, y0, r, g, b, a);
        emitVertex(consumer, pose, x1, y1, r, g, b, a);
        emitVertex(consumer, pose, x2, y2, r, g, b, a);
        emitVertex(consumer, pose, x3, y3, r, g, b, a);
    }

    private static void emitTri(
            VertexConsumer consumer,
            Matrix3x2f pose,
            float ax,
            float ay,
            float bx,
            float by,
            float cx,
            float cy,
            int r,
            int g,
            int b,
            int a) {
        emitVertex(consumer, pose, ax, ay, r, g, b, a);
        emitVertex(consumer, pose, bx, by, r, g, b, a);
        emitVertex(consumer, pose, cx, cy, r, g, b, a);
        emitVertex(consumer, pose, cx, cy, r, g, b, a);
    }

    private static void emitCaret(
            VertexConsumer consumer, Matrix3x2f pose, float x, float y, boolean up, int r, int g, int b, int a) {
        if (up) {
            emitTri(consumer, pose, x, y - 2.0F, x + 2.0F, y + 1.0F, x - 2.0F, y + 1.0F, r, g, b, a);
        } else {
            emitTri(consumer, pose, x, y + 2.0F, x - 2.0F, y - 1.0F, x + 2.0F, y - 1.0F, r, g, b, a);
        }
    }

    private static void emitVertex(
            VertexConsumer consumer, Matrix3x2f pose, float x, float y, int r, int g, int b, int a) {
        consumer.addVertexWith2DPose(pose, x, y).setUv(0.0F, 0.0F).setColor(r, g, b, a);
    }
}
