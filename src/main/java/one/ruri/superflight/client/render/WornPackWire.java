package one.ruri.superflight.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The glowing outline that sweeps up the pack while it builds itself or falls apart. */
final class WornPackWire {
    static final int EDGE_FLOATS = 6;
    private static final int WIRE_COLOR = 0x73C8FF;
    private static final float WIDTH_PER_DISTANCE = 0.0009F;
    private static final float MIN_HALF_WIDTH = 0.0015F;
    private static final float MAX_HALF_WIDTH = 0.012F;
    /** Pulls the lines towards the camera so they do not flicker against the faces they outline. */
    private static final float DEPTH_PULL = 0.998F;
    private static final float SWEEP_START = 0.4F;
    private static final float SWEEP_LENGTH = 0.96F;

    static void write(float[] edges, Matrix4f matrix, VertexConsumer out, float presence, float age) {
        for (int at = 0; at < edges.length; at += EDGE_FLOATS) {
            int fromColor = color(edges[at + 2], presence, age);
            int toColor = color(edges[at + 5], presence, age);
            if (fromColor >>> 24 != 0 || toColor >>> 24 != 0) {
                Vector3f from = matrix.transformPosition(edges[at], edges[at + 1], edges[at + 2], new Vector3f()).mul(DEPTH_PULL);
                Vector3f to = matrix.transformPosition(edges[at + 3], edges[at + 4], edges[at + 5], new Vector3f()).mul(DEPTH_PULL);
                writeLine(from, to, out, fromColor, toColor);
            }
        }
    }

    /** Positions are relative to the camera, so a position is also the view direction the line has to face. */
    private static void writeLine(Vector3f from, Vector3f to, VertexConsumer out, int fromColor, int toColor) {
        Vector3f across = new Vector3f(to).sub(from).cross(from);
        if (across.lengthSquared() < 1.0E-12F) {
            return;
        }

        across.normalize(Math.clamp(from.length() * WIDTH_PER_DISTANCE, MIN_HALF_WIDTH, MAX_HALF_WIDTH));
        out.addVertex(from.x - across.x, from.y - across.y, from.z - across.z).setColor(fromColor);
        out.addVertex(from.x + across.x, from.y + across.y, from.z + across.z).setColor(fromColor);
        out.addVertex(to.x + across.x, to.y + across.y, to.z + across.z).setColor(toColor);
        out.addVertex(to.x - across.x, to.y - across.y, to.z - across.z).setColor(toColor);
    }

    private static int color(float z, float presence, float age) {
        float front = Math.clamp(0.55F - 0.32F * z, 0.0F, 1.0F);
        float lit = smooth(front - 0.28F, front + 0.06F, presence * 1.5F);
        float fade = 1.0F - smooth(0.55F, 1.0F, presence);
        float pulse = 0.75F + 0.25F * Mth.sin(age * 0.45F + z * 4.0F);
        float alpha = Math.clamp(lit * fade * pulse * (1.0F + presence), 0.0F, 1.0F);
        return Math.round(255.0F * alpha) << 24 | WIRE_COLOR;
    }

    static float smooth(float from, float to, float value) {
        float amount = Math.clamp((value - from) / (to - from), 0.0F, 1.0F);
        return amount * amount * (3.0F - 2.0F * amount);
    }

    /** The dissolve shader keeps the pixels whose mask is below this alpha. The body fills in from the nozzles up. */
    static int solidity(float z, float presence) {
        if (presence >= 1.0F) {
            return 255;
        }

        float sweep = Math.clamp((SWEEP_START - z) / SWEEP_LENGTH, 0.0F, 1.0F);
        return Math.round(255.0F * Math.clamp(presence * 1.6F - 0.2F - 0.4F * sweep, 0.0F, 1.0F));
    }

    private WornPackWire() {}
}
