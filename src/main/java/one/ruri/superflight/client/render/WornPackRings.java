package one.ruri.superflight.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Slides the engine rings apart from the nozzle up during the overdrive countdown and shows the core heating up between them. */
final class WornPackRings {
    static final int COUNT = 6;
    static final int NOZZLE = 5;
    /** The ring at wing height stays put and the others move away from it. */
    private static final int FIXED = 3;
    private static final float GAP = 0.09F;
    private static final float OPEN_LIMIT = 0.001F;
    private static final float COOL_STEP = 1.0F / 24.0F;
    /** Countdown progress at which each gap opens, from the cap down. */
    private static final float[] STARTS = {0.65F, 0.5F, 0.35F, 0.2F, 0.05F};
    /** Where each gap sits while closed. The collar overlaps the barrel below it, so that gap never shows the core. */
    private static final float[] SEAMS = {-0.456F, Float.NaN, -0.194F, 0.044F, 0.206F};
    private static final float CORE_TOP = -0.5F;
    private static final float CORE_BOTTOM = 0.27F;
    private static final float CORE_RADIUS = 0.085F;
    private static final float HALO_RADIUS = 0.165F;
    private static final float HALO_SPREAD = 0.08F;
    private static final float HALO_STRENGTH = 0.8F;
    private static final float HALO_COLD = 0.35F;
    private static final int SIDES = 16;
    private static final int COLD_COLOR = 0x0E456B;
    private static final int HOT_COLOR = 0x55F0FF;
    private static final float GLOW_UV = 24.0F / 128.0F;

    private final WornPackSpring[] gaps = new WornPackSpring[STARTS.length];
    private float charge;
    private float chargeBefore;

    WornPackRings() {
        for (int gap = 0; gap < this.gaps.length; gap++) {
            this.gaps[gap] = new WornPackSpring();
        }
    }

    /** Finds the ring a box belongs to, counted from the cap down. */
    static int ringOf(float minZ, float maxZ) {
        float middle = (minZ + maxZ) * 0.5F;
        if (maxZ < -0.45F) {
            return 0;
        } else if (minZ < -0.45F || minZ < -0.44F && maxZ < -0.43F) {
            return 1;
        } else if (middle < -0.19F) {
            return 2;
        } else if (middle < 0.04F) {
            return FIXED;
        }

        return middle < 0.2F ? 4 : NOZZLE;
    }

    /** Follows the countdown up and cools at its own pace, so a cancel closes from wherever the rings got to. */
    void tick(float overdrive) {
        float target = Math.max(overdrive, 0.0F);
        this.chargeBefore = this.charge;
        this.charge = target >= this.charge ? target : Math.max(target, this.charge - COOL_STEP);
        for (int gap = 0; gap < this.gaps.length; gap++) {
            this.gaps[gap].tick(this.charge > STARTS[gap], false);
        }
    }

    Opening at(float partial) {
        float[] widths = new float[this.gaps.length];
        for (int gap = 0; gap < widths.length; gap++) {
            widths[gap] = GAP * Math.max(this.gaps[gap].at(partial), 0.0F);
        }

        return new Opening(widths, Mth.lerp(partial, this.chargeBefore, this.charge));
    }

    /** One frame of the rings: gap widths from the cap down, and how hot the core is from 0 to 1. */
    record Opening(float[] widths, float heat) {
        boolean visible() {
            for (float width : this.widths) {
                if (width > OPEN_LIMIT) {
                    return true;
                }
            }

            return false;
        }

        /** How far a ring has moved along the engine. */
        float shift(int ring) {
            float shift = 0.0F;
            for (int gap = Math.min(ring, FIXED); gap < Math.max(ring, FIXED); gap++) {
                shift += this.widths[gap];
            }

            return ring < FIXED ? -shift : shift;
        }

        /** The matrix has its origin on the engine axis. */
        void writeCore(Matrix4f axis, VertexConsumer out, float presence, int overlay) {
            Matrix3f normalMatrix = axis.normal(new Matrix3f());
            int rgb = blend(COLD_COLOR, HOT_COLOR, this.heat);
            float top = CORE_TOP + this.shift(0);
            float bottom = CORE_BOTTOM + this.shift(NOZZLE);
            int topColor = WornPackWire.solidity(CORE_TOP, presence) << 24 | rgb;
            int bottomColor = WornPackWire.solidity(CORE_BOTTOM, presence) << 24 | rgb;
            for (int side = 0; side < SIDES; side++) {
                float from = Mth.TWO_PI * side / SIDES;
                float to = Mth.TWO_PI * (side + 1) / SIDES;
                writeCoreVertex(axis, normalMatrix, out, from, top, topColor, overlay);
                writeCoreVertex(axis, normalMatrix, out, to, top, topColor, overlay);
                writeCoreVertex(axis, normalMatrix, out, to, bottom, bottomColor, overlay);
                writeCoreVertex(axis, normalMatrix, out, from, bottom, bottomColor, overlay);
            }
        }

        /** Light spilling out of every open gap. */
        void writeHalo(Matrix4f axis, GlowQuads out, float presence) {
            for (int gap = 0; gap < this.widths.length; gap++) {
                float strength = HALO_STRENGTH * Mth.lerp(this.heat, HALO_COLD, 1.0F) * presence * Math.min(this.widths[gap] / GAP, 1.0F);
                if (!Float.isNaN(SEAMS[gap]) && strength > 0.004F) {
                    float top = SEAMS[gap] + this.shift(gap);
                    float bottom = SEAMS[gap] + this.shift(gap + 1);
                    int lit = Math.round(255.0F * Math.min(strength, 1.0F)) << 24 | HOT_COLOR;
                    writeBand(axis, out, top - HALO_SPREAD, HOT_COLOR, top, lit);
                    writeBand(axis, out, top, lit, bottom, lit);
                    writeBand(axis, out, bottom, lit, bottom + HALO_SPREAD, HOT_COLOR);
                }
            }
        }
    }

    private static void writeBand(Matrix4f axis, GlowQuads out, float top, int topColor, float bottom, int bottomColor) {
        for (int side = 0; side < SIDES; side++) {
            float from = Mth.TWO_PI * side / SIDES;
            float to = Mth.TWO_PI * (side + 1) / SIDES;
            writeHaloVertex(axis, out, from, top, topColor);
            writeHaloVertex(axis, out, to, top, topColor);
            writeHaloVertex(axis, out, to, bottom, bottomColor);
            writeHaloVertex(axis, out, from, bottom, bottomColor);
        }
    }

    private static void writeHaloVertex(Matrix4f axis, GlowQuads out, float angle, float z, int color) {
        out.vertex(axis, HALO_RADIUS * Mth.cos(angle), HALO_RADIUS * Mth.sin(angle), z, color);
    }

    private static void writeCoreVertex(
        Matrix4f axis, Matrix3f normalMatrix, VertexConsumer out, float angle, float z, int color, int overlay) {
        float x = Mth.cos(angle);
        float back = Mth.sin(angle);
        Vector3f position = axis.transformPosition(CORE_RADIUS * x, CORE_RADIUS * back, z, new Vector3f());
        Vector3f normal = normalMatrix.transform(x, back, 0.0F, new Vector3f()).normalize();
        out.addVertex(position.x, position.y, position.z, color, GLOW_UV, GLOW_UV, overlay, LightCoordsUtil.FULL_BRIGHT, normal.x,
            normal.y, normal.z);
    }

    private static int blend(int from, int to, float amount) {
        int rgb = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            rgb |= Math.round(Mth.lerp(amount, (float) (from >> shift & 0xFF), (float) (to >> shift & 0xFF))) << shift;
        }

        return rgb;
    }
}
