package one.ruri.superflight.client.hud;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import one.ruri.superflight.client.render.GpuUploads;
import one.ruri.superflight.client.render.HudQuads;
import one.ruri.superflight.client.render.MachPipelines;
import org.joml.Matrix3x2f;

/** Renders radar blips and vector markers. */
final class RadarBlips {
    private static final GuiPipeline VECTOR_PIPELINE =
            MachPipelines.createHudPipeline("mach_hud_radar_vector", "core/mach_hud_radar_vector", false, false);
    private static final float OFFSCREEN_PAD = 12.0F;

    private RadarBlips() {}

    static void renderBlips(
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
                GpuUploads.packFloats(pcx, pcy, (radius + 6.0F) * poseScale, offline, opacity, 0.0F, 0.0F, 0.0F);
        float pad = OFFSCREEN_PAD;
        ScreenRectangle rawBounds = new ScreenRectangle(
                (int) Math.floor(cx - radius - pad),
                (int) Math.floor(cy - radius - pad),
                Math.max(1, (int) Math.ceil(diameter + pad * 2.0F)),
                Math.max(1, (int) Math.ceil(diameter + pad * 2.0F)));
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        HudQuads.submitHudMesh(graphics, VECTOR_PIPELINE, TextureSetup.noTexture(), rawBounds, vectorUbo, consumer -> {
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
                                    consumer, pose, bx + nx, by + ny, ex + nx, ey + ny, ex - nx, ey - ny, bx - nx,
                                    by - ny, cr, cg, cb, 150);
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
