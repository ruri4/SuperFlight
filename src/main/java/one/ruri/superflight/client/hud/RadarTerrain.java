package one.ruri.superflight.client.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import one.ruri.superflight.client.render.GpuUploads;
import one.ruri.superflight.client.render.HudQuads;
import one.ruri.superflight.client.render.MachPipelines;
import org.joml.Matrix3x2f;

/** Renders the radar terrain heightfield mesh. */
final class RadarTerrain {
    private static final GuiPipeline TERRAIN_PIPELINE =
            MachPipelines.createHudPipeline("mach_hud_radar_terrain", "core/mach_hud_radar_terrain", false, false);
    private static final float MIN_HEIGHT_Y = -64.0F;
    private static final float HEIGHT_SPAN = 384.0F;
    private static final float CONTOUR_STEP_BLOCKS = 16.0F;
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

    private RadarTerrain() {}

    static void renderTerrain(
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

        byte[] terrainUbo = GpuUploads.packFloats(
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
        HudQuads.submitHudMesh(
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
}
