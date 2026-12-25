package one.ruri.superflight.client.render.pack;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.render.effect.EffectOffsets;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * The drive unit split into its moving parts and posed in torso space.
 * Mesh axes: x across the shoulders, y out of the back, z towards the feet.
 */
final class WornPackMesh {
    static final int STRIDE = 12;
    static final float ENGINE_X = 0.565F;
    static final float ENGINE_BACK = 0.275F;
    private static final float MOUNT_Z = -0.12F;
    private static final float STRUT_ROOT = 0.14F;
    private static final float STRUT_LENGTH = 0.31F;
    private static final float NOZZLE_Z = 0.36F;
    private static final float WING_HIDDEN = 0.05F;
    private static final float MODEL_SCALE = 0.9375F;
    private static final float MODEL_HEIGHT = 1.501F;

    private final List<Piece> pieces;
    private final WornPackVertices vertices = new WornPackVertices();

    private WornPackMesh(List<Piece> pieces) {
        this.pieces = pieces;
    }

    static WornPackMesh split(float[] mesh, float[] edges) {
        return new WornPackMesh(WornPackSplit.readPieces(mesh, edges));
    }

    void writeSolid(PoseStack.Pose pose, VertexConsumer out, Look look, int light, int overlay) {
        Matrix4f torso = torsoMatrix(pose);
        Transforms right = new Transforms(torso, look, 1);
        Transforms left = new Transforms(torso, look, -1);
        this.vertices.begin(out, overlay);
        for (Piece piece : this.pieces) {
            if (piece.kind != Kind.WING || look.shape.wing >= WING_HIDDEN) {
                this.vertices.pose((piece.side > 0 ? right : left).of(piece));
                this.writePiece(piece.vertices, look, light);
            }
        }

        if (look.rings.visible()) {
            look.rings.writeCore(right.axis(1), this.vertices, look.presence);
            look.rings.writeCore(left.axis(-1), this.vertices, look.presence);
        }

        this.vertices.end();
    }

    private void writePiece(float[] box, Look look, int light) {
        int shade = Math.round(255.0F * Math.clamp(look.glow, 0.0F, 1.0F));
        int glowColor = shade << 16 | shade << 8 | shade;
        for (int at = 0; at < box.length; at += STRIDE) {
            boolean glowing = box[at + 11] > 2.5F;
            int color = WornPackWire.solidity(box[at + 2], look.presence) << 24 | (glowing ? glowColor : 0xFFFFFF);
            this.vertices.add(
                    box[at],
                    box[at + 1],
                    box[at + 2],
                    box[at + 3],
                    box[at + 4],
                    box[at + 5],
                    color,
                    box[at + 9],
                    box[at + 10],
                    glowing ? LightCoordsUtil.FULL_BRIGHT : light);
        }
    }

    void writeWire(Matrix4f torso, GlowQuads out, Look look, float age) {
        if (look.presence >= 1.0F) {
            return;
        }

        Transforms right = new Transforms(torso, look, 1);
        Transforms left = new Transforms(torso, look, -1);
        for (Piece piece : this.pieces) {
            if (piece.kind != Kind.WING || look.shape.wing >= WING_HIDDEN) {
                WornPackWire.write(piece.edges, (piece.side > 0 ? right : left).of(piece), out, look.presence, age);
            }
        }
    }

    void writeHalo(Matrix4f torso, GlowQuads out, Look look) {
        if (look.rings.visible()) {
            look.rings.writeHalo(new Transforms(torso, look, 1).axis(1), out, look.presence);
            look.rings.writeHalo(new Transforms(torso, look, -1).axis(-1), out, look.presence);
        }
    }

    /** The end of one engine, with the exhaust leaving along +z. */
    static Matrix4f nozzle(Matrix4f torso, Look look, int side) {
        return new Transforms(torso, look, side)
                .axis(side)
                .translate(0.0F, 0.0F, NOZZLE_Z + look.rings.shift(WornPackRings.NOZZLE));
    }

    /** The layout offsets are in blocks from the feet, while the torso starts at the neck in model units and points down. */
    static Matrix4f torsoMatrix(PoseStack.Pose pose) {
        Vec3 offset = EffectOffsets.raw("thruster");
        float scale = (float) EffectOffsets.scale("thruster") / MODEL_SCALE;
        float x = (float) -offset.x / MODEL_SCALE;
        float y = MODEL_HEIGHT - (float) offset.y / MODEL_SCALE;
        float z = (float) offset.z / MODEL_SCALE;
        Matrix4f meshToTorso =
                new Matrix4f(-scale, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, scale, 0.0F, 0.0F, scale, 0.0F, 0.0F, x, y, z, 1.0F);
        return new Matrix4f(pose.pose()).mul(meshToTorso);
    }

    enum Kind {
        SPINE,
        STRUT,
        ENGINE,
        WING
    }

    // Arrays only carry mesh data, and this record is never compared or used as a key.
    @SuppressWarnings("ArrayRecordComponent")
    record Piece(Kind kind, int side, int ring, float[] vertices, float[] edges) {}

    /** Where the engines sit and how far the wings are out. */
    record Shape(float x, float back, float slide, float scale, float wing, float splay) {
        static final Shape FOLDED = new Shape(0.27F, 0.19F, 0.0F, 0.85F, 0.0F, 0.0F);
        static final Shape HOVER = new Shape(0.6F, 0.34F, -0.22F, 1.0F, 0.18F, 0.14F);
        static final Shape CRUISE = new Shape(0.42F, 0.235F, 0.0F, 0.93F, 0.45F, 0.0F);
        static final Shape FLIGHT = new Shape(ENGINE_X, ENGINE_BACK, 0.0F, 1.0F, 1.0F, 0.0F);

        Shape blend(Shape to, float amount) {
            return new Shape(
                    Mth.lerp(amount, this.x, to.x),
                    Mth.lerp(amount, this.back, to.back),
                    Mth.lerp(amount, this.slide, to.slide),
                    Mth.lerp(amount, this.scale, to.scale),
                    Mth.lerp(amount, this.wing, to.wing),
                    Mth.lerp(amount, this.splay, to.splay));
        }
    }

    /** One frame of the pack. The gimbal turns the engines in mesh axes, presence runs from gone to solid. */
    record Look(
            Shape shape,
            Quaternionf gimbal,
            float glow,
            float presence,
            WornPackRings.Opening rings,
            WornPackJet.Flame flame) {}

    private static final class Transforms {
        private final Matrix4f spine;
        private final Matrix4f strut;
        private final Matrix4f engine;
        private final Matrix4f wing;
        private final Matrix4f[] rings = new Matrix4f[WornPackRings.COUNT];

        private Transforms(Matrix4f torso, Look look, int side) {
            Shape shape = look.shape;
            this.spine = torso;
            this.engine = new Matrix4f(torso)
                    .translate(side * shape.x, shape.back, MOUNT_Z)
                    .rotate(look.gimbal)
                    .rotateY(side * shape.splay)
                    .translate(0.0F, 0.0F, shape.slide - MOUNT_Z)
                    .scale(shape.scale)
                    .translate(-side * ENGINE_X, -ENGINE_BACK, 0.0F);
            for (int ring = 0; ring < this.rings.length; ring++) {
                this.rings[ring] = new Matrix4f(this.engine).translate(0.0F, 0.0F, look.rings.shift(ring));
            }

            this.wing = new Matrix4f(this.engine)
                    .translate(side * ENGINE_X, 0.0F, 0.0F)
                    .scale(Math.max(shape.wing, WING_HIDDEN), 1.0F, 1.0F)
                    .translate(-side * ENGINE_X, 0.0F, 0.0F);
            // The strut keeps its root on the spine and stretches to wherever the engine is.
            float reach = Math.max((shape.x - ENGINE_X) / STRUT_LENGTH + 1.0F, 0.02F);
            float slope = (shape.back - ENGINE_BACK) / STRUT_LENGTH;
            Matrix4f shear = new Matrix4f().m01(side * slope).m31(-slope * STRUT_ROOT);
            this.strut = new Matrix4f(torso)
                    .translate(side * STRUT_ROOT, 0.0F, 0.0F)
                    .scale(reach, 1.0F, 1.0F)
                    .translate(-side * STRUT_ROOT, 0.0F, 0.0F)
                    .mul(shear);
        }

        private Matrix4f of(Piece piece) {
            return switch (piece.kind) {
                case SPINE -> this.spine;
                case STRUT -> this.strut;
                case ENGINE -> this.rings[piece.ring];
                case WING -> this.wing;
            };
        }

        /** The engine with its origin on the barrel axis. */
        private Matrix4f axis(int side) {
            return new Matrix4f(this.engine).translate(side * ENGINE_X, ENGINE_BACK, 0.0F);
        }
    }
}
