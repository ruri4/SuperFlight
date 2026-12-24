package one.ruri.superflight.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The drive unit split into its moving parts and posed in torso space.
 * Mesh axes: x across the shoulders, y out of the back, z towards the feet.
 */
final class WornPackMesh {
    private static final int STRIDE = 12;
    private static final int BOX_FLOATS = 36 * STRIDE;
    private static final float ENGINE_X = 0.565F;
    private static final float ENGINE_BACK = 0.275F;
    private static final float MOUNT_Z = -0.12F;
    private static final float STRUT_ROOT = 0.14F;
    private static final float STRUT_LENGTH = 0.31F;
    private static final float NOZZLE_Z = 0.36F;
    private static final float WING_HIDDEN = 0.05F;
    /** Centre of the glowing tile in the pack texture. */
    private static final float GLOW_UV = 24.0F / 128.0F;
    private static final float GLOW_KIND = 3.0F;
    private static final float MODEL_SCALE = 0.9375F;
    private static final float MODEL_HEIGHT = 1.501F;
    private static final int TILES = 8;
    private static final int BAND_COLUMN = 4;
    private static final float TILE_INSET = 0.03F;
    private static final float ROUND_LIMIT = 0.8F;
    private static final int BOX_EDGES = 12;

    private final List<Piece> pieces;

    private WornPackMesh(List<Piece> pieces) {
        this.pieces = pieces;
    }

    static WornPackMesh split(float[] mesh, float[] edges) {
        List<Piece> pieces = new ArrayList<>();
        for (int box = 0; (box + 1) * BOX_FLOATS <= mesh.length; box++) {
            pieces.add(readBox(mesh, box * BOX_FLOATS, readEdges(edges, box)));
        }

        return new WornPackMesh(pieces);
    }

    /** Keeps only the positions of one box outline. */
    private static float[] readEdges(float[] edges, int box) {
        int corners = 2 * BOX_EDGES;
        float[] outline = new float[corners * 3];
        for (int corner = 0; corner < corners; corner++) {
            System.arraycopy(edges, (box * corners + corner) * STRIDE, outline, corner * 3, 3);
        }

        return outline;
    }

    private static Piece readBox(float[] mesh, int start, float[] edges) {
        float[] box = new float[BOX_FLOATS];
        System.arraycopy(mesh, start, box, 0, BOX_FLOATS);
        insetTiles(box);
        float minX = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float minBack = Float.MAX_VALUE;
        float minZ = Float.MAX_VALUE;
        float maxZ = -Float.MAX_VALUE;
        for (int i = 0; i < box.length; i += STRIDE) {
            minX = Math.min(minX, box[i]);
            maxX = Math.max(maxX, box[i]);
            minBack = Math.min(minBack, box[i + 1]);
            minZ = Math.min(minZ, box[i + 2]);
            maxZ = Math.max(maxZ, box[i + 2]);
        }

        if (minX < 0.0F && maxX > 0.0F) {
            if (minBack >= 0.195F) {
                lightUp(box);
            }

            return new Piece(Kind.SPINE, 1, WornPackRings.ringOf(minZ, maxZ), toQuads(box), edges);
        }

        int side = minX + maxX > 0.0F ? 1 : -1;
        float inner = Math.min(Math.abs(minX), Math.abs(maxX));
        float outer = Math.max(Math.abs(minX), Math.abs(maxX));
        Kind kind = inner < 0.2F ? Kind.STRUT : outer > 1.0F ? Kind.WING : Kind.ENGINE;
        if (kind == Kind.ENGINE) {
            finishEngine(box, side);
        }

        return new Piece(kind, side, WornPackRings.ringOf(minZ, maxZ), toQuads(box), edges);
    }

    /** Every face is stored as the triangles 0 1 2 and 0 2 3, while the entity format draws quads. */
    private static float[] toQuads(float[] box) {
        int face = 6 * STRIDE;
        int quad = 4 * STRIDE;
        float[] quads = new float[box.length / face * quad];
        for (int from = 0, to = 0; from < box.length; from += face, to += quad) {
            System.arraycopy(box, from, quads, to, 3 * STRIDE);
            System.arraycopy(box, from + 5 * STRIDE, quads, to + 3 * STRIDE, STRIDE);
        }

        return quads;
    }

    /** Pulls every corner slightly inside its texture tile so neighbouring tiles cannot bleed in as thin lines. */
    private static void insetTiles(float[] box) {
        for (int triangle = 0; triangle < box.length; triangle += 3 * STRIDE) {
            for (int axis = triangle + 9; axis <= triangle + 10; axis++) {
                float centre = (box[axis] + box[axis + STRIDE] + box[axis + 2 * STRIDE]) / 3.0F;
                float tile = (float) Math.floor(centre * TILES);
                for (int at = axis; at < axis + 3 * STRIDE; at += STRIDE) {
                    box[at] = Math.clamp(box[at] * TILES, tile + TILE_INSET, tile + 1.0F - TILE_INSET) / TILES;
                }
            }
        }
    }

    /** Lights the bands and shades the eight flat sides as one round barrel. */
    private static void finishEngine(float[] box, int side) {
        for (int i = 0; i < box.length; i += STRIDE) {
            if ((int) (box[i + 9] * TILES) == BAND_COLUMN && box[i + 10] * TILES < 1.0F) {
                box[i + 11] = GLOW_KIND;
            }

            float x = box[i] - side * ENGINE_X;
            float back = box[i + 1] - ENGINE_BACK;
            float radius = Math.max((float) Math.sqrt(x * x + back * back), 1.0E-4F);
            float facing = (box[i + 3] * x + box[i + 4] * back) / radius;
            if (Math.abs(facing) > ROUND_LIMIT) {
                float outward = Math.signum(facing) / radius;
                box[i + 3] = x * outward;
                box[i + 4] = back * outward;
                box[i + 5] = 0.0F;
            }
        }
    }

    /** Turns the ribs on the spine into status lights. */
    private static void lightUp(float[] box) {
        for (int i = 0; i < box.length; i += STRIDE) {
            box[i + 9] = GLOW_UV;
            box[i + 10] = GLOW_UV;
            box[i + 11] = GLOW_KIND;
        }
    }

    void writeSolid(PoseStack.Pose pose, VertexConsumer out, Look look, int light, int overlay) {
        Matrix4f torso = torsoMatrix(pose);
        Transforms right = new Transforms(torso, look, 1);
        Transforms left = new Transforms(torso, look, -1);
        for (Piece piece : this.pieces) {
            if (piece.kind != Kind.WING || look.shape.wing >= WING_HIDDEN) {
                Matrix4f matrix = (piece.side > 0 ? right : left).of(piece);
                writePiece(piece.vertices, matrix, out, look, light, overlay);
            }
        }

        if (look.rings.visible()) {
            look.rings.writeCore(right.axis(1), out, look.presence, overlay);
            look.rings.writeCore(left.axis(-1), out, look.presence, overlay);
        }
    }

    private static void writePiece(float[] box, Matrix4f matrix, VertexConsumer out, Look look, int light, int overlay) {
        Matrix3f normalMatrix = matrix.normal(new Matrix3f());
        int shade = Math.round(255.0F * Math.clamp(look.glow, 0.0F, 1.0F));
        int glowColor = shade << 16 | shade << 8 | shade;
        for (int at = 0; at < box.length; at += STRIDE) {
            writeVertex(box, at, matrix, normalMatrix, out, glowColor, look.presence, light, overlay);
        }
    }

    private static void writeVertex(float[] box, int at, Matrix4f matrix, Matrix3f normalMatrix, VertexConsumer out, int glowColor,
        float presence, int light, int overlay) {
        Vector3f position = matrix.transformPosition(box[at], box[at + 1], box[at + 2], new Vector3f());
        Vector3f normal = normalMatrix.transform(box[at + 3], box[at + 4], box[at + 5], new Vector3f()).normalize();
        boolean glowing = box[at + 11] > 2.5F;
        out.addVertex(position.x, position.y, position.z,
            WornPackWire.solidity(box[at + 2], presence) << 24 | (glowing ? glowColor : 0xFFFFFF), box[at + 9], box[at + 10], overlay,
            glowing ? LightCoordsUtil.FULL_BRIGHT : light, normal.x, normal.y, normal.z);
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
        return new Transforms(torso, look, side).axis(side).translate(0.0F, 0.0F, NOZZLE_Z + look.rings.shift(WornPackRings.NOZZLE));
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

    private enum Kind {
        SPINE,
        STRUT,
        ENGINE,
        WING
    }

    private record Piece(Kind kind, int side, int ring, float[] vertices, float[] edges) {}

    /** Where the engines sit and how far the wings are out. */
    record Shape(float x, float back, float slide, float scale, float wing, float splay) {
        static final Shape FOLDED = new Shape(0.27F, 0.19F, 0.0F, 0.85F, 0.0F, 0.0F);
        static final Shape HOVER = new Shape(0.6F, 0.34F, -0.22F, 1.0F, 0.18F, 0.14F);
        static final Shape CRUISE = new Shape(0.42F, 0.235F, 0.0F, 0.93F, 0.45F, 0.0F);
        static final Shape FLIGHT = new Shape(ENGINE_X, ENGINE_BACK, 0.0F, 1.0F, 1.0F, 0.0F);

        Shape blend(Shape to, float amount) {
            return new Shape(Mth.lerp(amount, this.x, to.x), Mth.lerp(amount, this.back, to.back), Mth.lerp(amount, this.slide, to.slide),
                Mth.lerp(amount, this.scale, to.scale), Mth.lerp(amount, this.wing, to.wing), Mth.lerp(amount, this.splay, to.splay));
        }
    }

    /** One frame of the pack. The gimbal turns the engines in mesh axes, presence runs from gone to solid. */
    record Look(Shape shape, Quaternionf gimbal, float glow, float presence, WornPackRings.Opening rings, WornPackJet.Flame flame) {}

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
