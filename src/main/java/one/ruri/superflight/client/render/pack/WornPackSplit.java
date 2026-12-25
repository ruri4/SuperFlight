package one.ruri.superflight.client.render.pack;

import java.util.ArrayList;
import java.util.List;

final class WornPackSplit {
    private static final int BOX_FLOATS = 36 * WornPackMesh.STRIDE;
    /** Centre of the glowing tile in the pack texture. */
    private static final float GLOW_UV = 24.0F / 128.0F;

    private static final float GLOW_KIND = 3.0F;
    private static final int TILES = 8;
    private static final int BAND_COLUMN = 4;
    private static final float TILE_INSET = 0.03F;
    private static final float ROUND_LIMIT = 0.8F;
    private static final int BOX_EDGES = 12;

    private WornPackSplit() {}

    static List<WornPackMesh.Piece> readPieces(float[] mesh, float[] edges) {
        List<WornPackMesh.Piece> pieces = new ArrayList<>();
        for (int box = 0; (box + 1) * BOX_FLOATS <= mesh.length; box++) {
            pieces.add(readBox(mesh, box * BOX_FLOATS, readEdges(edges, box)));
        }

        return pieces;
    }

    /** Keeps only the positions of one box outline. */
    private static float[] readEdges(float[] edges, int box) {
        int corners = 2 * BOX_EDGES;
        float[] outline = new float[corners * 3];
        for (int corner = 0; corner < corners; corner++) {
            System.arraycopy(edges, (box * corners + corner) * WornPackMesh.STRIDE, outline, corner * 3, 3);
        }

        return outline;
    }

    private static WornPackMesh.Piece readBox(float[] mesh, int start, float[] edges) {
        float[] box = new float[BOX_FLOATS];
        System.arraycopy(mesh, start, box, 0, BOX_FLOATS);
        insetTiles(box);
        float minX = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float minBack = Float.MAX_VALUE;
        float minZ = Float.MAX_VALUE;
        float maxZ = -Float.MAX_VALUE;
        for (int i = 0; i < box.length; i += WornPackMesh.STRIDE) {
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

            return new WornPackMesh.Piece(
                    WornPackMesh.Kind.SPINE, 1, WornPackRings.ringOf(minZ, maxZ), toQuads(box), edges);
        }

        int side = minX + maxX > 0.0F ? 1 : -1;
        float inner = Math.min(Math.abs(minX), Math.abs(maxX));
        float outer = Math.max(Math.abs(minX), Math.abs(maxX));
        WornPackMesh.Kind kind = inner < 0.2F
                ? WornPackMesh.Kind.STRUT
                : outer > 1.0F ? WornPackMesh.Kind.WING : WornPackMesh.Kind.ENGINE;
        if (kind == WornPackMesh.Kind.ENGINE) {
            finishEngine(box, side);
        }

        return new WornPackMesh.Piece(kind, side, WornPackRings.ringOf(minZ, maxZ), toQuads(box), edges);
    }

    /** Every face is stored as the triangles 0 1 2 and 0 2 3, while the entity format draws quads. */
    private static float[] toQuads(float[] box) {
        int face = 6 * WornPackMesh.STRIDE;
        int quad = 4 * WornPackMesh.STRIDE;
        float[] quads = new float[box.length / face * quad];
        for (int from = 0, to = 0; from < box.length; from += face, to += quad) {
            System.arraycopy(box, from, quads, to, 3 * WornPackMesh.STRIDE);
            System.arraycopy(
                    box, from + 5 * WornPackMesh.STRIDE, quads, to + 3 * WornPackMesh.STRIDE, WornPackMesh.STRIDE);
        }

        return quads;
    }

    /** Pulls every corner slightly inside its texture tile so neighbouring tiles cannot bleed in as thin lines. */
    private static void insetTiles(float[] box) {
        for (int triangle = 0; triangle < box.length; triangle += 3 * WornPackMesh.STRIDE) {
            for (int axis = triangle + 9; axis <= triangle + 10; axis++) {
                float centre =
                        (box[axis] + box[axis + WornPackMesh.STRIDE] + box[axis + 2 * WornPackMesh.STRIDE]) / 3.0F;
                float tile = (float) Math.floor(centre * TILES);
                for (int at = axis; at < axis + 3 * WornPackMesh.STRIDE; at += WornPackMesh.STRIDE) {
                    box[at] = Math.clamp(box[at] * TILES, tile + TILE_INSET, tile + 1.0F - TILE_INSET) / TILES;
                }
            }
        }
    }

    /** Lights the bands and shades the eight flat sides as one round barrel. */
    private static void finishEngine(float[] box, int side) {
        for (int i = 0; i < box.length; i += WornPackMesh.STRIDE) {
            if ((int) (box[i + 9] * TILES) == BAND_COLUMN && box[i + 10] * TILES < 1.0F) {
                box[i + 11] = GLOW_KIND;
            }

            float x = box[i] - side * WornPackMesh.ENGINE_X;
            float back = box[i + 1] - WornPackMesh.ENGINE_BACK;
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
        for (int i = 0; i < box.length; i += WornPackMesh.STRIDE) {
            box[i + 9] = GLOW_UV;
            box[i + 10] = GLOW_UV;
            box[i + 11] = GLOW_KIND;
        }
    }
}
