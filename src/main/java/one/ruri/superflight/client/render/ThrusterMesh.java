package one.ruri.superflight.client.render;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/** Loads, caches, and depth-sorts the thruster pack mesh. */
final class ThrusterMesh {
    private static final Logger LOG = ModLog.forClass(ThrusterMesh.class);
    private static boolean initialized;
    private static final float[] THRUSTER_BOXES = new float[] {
        -3.5F, 2.0F, -5.8F, 3.5F, 3.0F, -4.4F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, -3.5F, -3.0F, -5.8F, 3.5F, -2.0F, -4.4F,
        0.0F, 0.0F, 0.0F, 0.0F, 1.0F, -3.5F, -2.0F, -5.8F, -2.5F, 2.0F, -4.4F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 2.5F,
        -2.0F, -5.8F, 3.5F, 2.0F, -4.4F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, -4.1F, 2.5F, -4.4F, 4.1F, 3.5F, -0.6F, 0.0F,
        0.0F, 0.0F, 0.0F, 0.0F, -4.1F, -3.5F, -4.4F, 4.1F, -2.5F, -0.6F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -4.1F, -2.5F,
        -4.4F, -3.1F, 2.5F, -0.6F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 3.1F, -2.5F, -4.4F, 4.1F, 2.5F, -0.6F, 0.0F, 0.0F,
        0.0F, 0.0F, 0.0F, -4.7F, 3.0F, -0.6F, 4.7F, 4.0F, 3.6F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -4.7F, -4.0F, -0.6F, 4.7F,
        -3.0F, 3.6F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -4.7F, -3.0F, -0.6F, -3.7F, 3.0F, 3.6F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
        3.7F, -3.0F, -0.6F, 4.7F, 3.0F, 3.6F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.116F, 1.9F, 3.0F, 1.116F, 3.5F, 4.4F,
        0.0F, 0.0F, 0.0F, 3.7F, 2.0F, -1.116F, 1.9F, 3.0F, 1.116F, 3.5F, 4.4F, 45.0F, 0.0F, 0.0F, 3.7F, 2.0F, -1.116F,
        1.9F, 3.0F, 1.116F, 3.5F, 4.4F, 90.0F, 0.0F, 0.0F, 3.7F, 2.0F, -1.116F, 1.9F, 3.0F, 1.116F, 3.5F, 4.4F, 135.0F,
        0.0F, 0.0F, 3.7F, 2.0F, -1.116F, 1.9F, 3.0F, 1.116F, 3.5F, 4.4F, 180.0F, 0.0F, 0.0F, 3.7F, 2.0F, -1.116F, 1.9F,
        3.0F, 1.116F, 3.5F, 4.4F, 225.0F, 0.0F, 0.0F, 3.7F, 2.0F, -1.116F, 1.9F, 3.0F, 1.116F, 3.5F, 4.4F, 270.0F, 0.0F,
        0.0F, 3.7F, 2.0F, -1.116F, 1.9F, 3.0F, 1.116F, 3.5F, 4.4F, 315.0F, 0.0F, 0.0F, 3.7F, 2.0F, -1.715F, 3.4F, 3.6F,
        1.715F, 4.9F, 4.4F, 0.0F, 0.0F, 0.0F, 4.0F, 0.0F, -1.715F, 3.4F, 3.6F, 1.715F, 4.9F, 4.4F, 45.0F, 0.0F, 0.0F,
        4.0F, 0.0F, -1.715F, 3.4F, 3.6F, 1.715F, 4.9F, 4.4F, 90.0F, 0.0F, 0.0F, 4.0F, 0.0F, -1.715F, 3.4F, 3.6F, 1.715F,
        4.9F, 4.4F, 135.0F, 0.0F, 0.0F, 4.0F, 0.0F, -1.715F, 3.4F, 3.6F, 1.715F, 4.9F, 4.4F, 180.0F, 0.0F, 0.0F, 4.0F,
        0.0F, -1.715F, 3.4F, 3.6F, 1.715F, 4.9F, 4.4F, 225.0F, 0.0F, 0.0F, 4.0F, 0.0F, -1.715F, 3.4F, 3.6F, 1.715F,
        4.9F, 4.4F, 270.0F, 0.0F, 0.0F, 4.0F, 0.0F, -1.715F, 3.4F, 3.6F, 1.715F, 4.9F, 4.4F, 315.0F, 0.0F, 0.0F, 4.0F,
        0.0F, -1.695F, 3.6F, 4.4F, 1.695F, 4.6F, 5.3F, 0.0F, 0.0F, 0.0F, 4.85F, 0.0F, -1.695F, 3.6F, 4.4F, 1.695F, 4.6F,
        5.3F, 45.0F, 0.0F, 0.0F, 4.85F, 0.0F, -1.695F, 3.6F, 4.4F, 1.695F, 4.6F, 5.3F, 90.0F, 0.0F, 0.0F, 4.85F, 0.0F,
        -1.695F, 3.6F, 4.4F, 1.695F, 4.6F, 5.3F, 135.0F, 0.0F, 0.0F, 4.85F, 0.0F, -1.695F, 3.6F, 4.4F, 1.695F, 4.6F,
        5.3F, 180.0F, 0.0F, 0.0F, 4.85F, 0.0F, -1.695F, 3.6F, 4.4F, 1.695F, 4.6F, 5.3F, 225.0F, 0.0F, 0.0F, 4.85F, 0.0F,
        -1.695F, 3.6F, 4.4F, 1.695F, 4.6F, 5.3F, 270.0F, 0.0F, 0.0F, 4.85F, 0.0F, -1.695F, 3.6F, 4.4F, 1.695F, 4.6F,
        5.3F, 315.0F, 0.0F, 0.0F, 4.85F, 0.0F, -2.025F, 4.5F, 5.3F, 2.025F, 5.3F, 6.1F, 0.0F, 0.0F, 0.0F, 5.7F, 3.0F,
        -2.025F, 4.5F, 5.3F, 2.025F, 5.3F, 6.1F, 45.0F, 0.0F, 0.0F, 5.7F, 3.0F, -2.025F, 4.5F, 5.3F, 2.025F, 5.3F, 6.1F,
        90.0F, 0.0F, 0.0F, 5.7F, 3.0F, -2.025F, 4.5F, 5.3F, 2.025F, 5.3F, 6.1F, 135.0F, 0.0F, 0.0F, 5.7F, 3.0F, -2.025F,
        4.5F, 5.3F, 2.025F, 5.3F, 6.1F, 180.0F, 0.0F, 0.0F, 5.7F, 3.0F, -2.025F, 4.5F, 5.3F, 2.025F, 5.3F, 6.1F, 225.0F,
        0.0F, 0.0F, 5.7F, 3.0F, -2.025F, 4.5F, 5.3F, 2.025F, 5.3F, 6.1F, 270.0F, 0.0F, 0.0F, 5.7F, 3.0F, -2.025F, 4.5F,
        5.3F, 2.025F, 5.3F, 6.1F, 315.0F, 0.0F, 0.0F, 5.7F, 3.0F, -3.6F, 4.0F, -0.2F, -2.4F, 4.8F, 2.8F, 0.0F, 0.0F,
        0.0F, 0.0F, 1.0F, 2.4F, 4.0F, -0.2F, 3.6F, 4.8F, 2.8F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, -1.2F, 3.5F, -3.4F, 1.2F,
        4.0F, 2.2F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, -2.0F, 3.5F, -4.2F, 2.0F, 3.9F, -3.2F, 0.0F, 0.0F, 0.0F, 0.0F, 2.0F,
        -4.85F, -1.6F, 0.2F, -4.7F, 1.6F, 3.0F, 0.0F, 0.0F, 0.0F, 0.0F, 3.0F, 4.7F, -1.6F, 0.2F, 4.85F, 1.6F, 3.0F,
        0.0F, 0.0F, 0.0F, 0.0F, 3.0F, -4.6F, -4.6F, -0.4F, -3.8F, -4.0F, 3.4F, 0.0F, 0.0F, 0.0F, 0.0F, 2.0F, 3.8F,
        -4.6F, -0.4F, 4.6F, -4.0F, 3.4F, 0.0F, 0.0F, 0.0F, 0.0F, 2.0F
    };
    static int thrusterSolidVerts;
    static int thrusterWireVerts;
    private static float[] thrusterSolidCpu;
    static float[] thrusterSortedCpu;
    static float[] thrusterWireCpu;
    private static int thrusterTriangles;
    private static long[] thrusterSortKeys = new long[0];
    static boolean thrusterMeshTextured;
    private static boolean failed;

    private ThrusterMesh() {}

    static boolean ensureInitialized() {
        if (initialized) {
            return true;
        }

        if (failed) {
            return false;
        }

        try {
            buildThrusterMesh();
            initialized = true;
            return true;
        } catch (Throwable error) {
            // Mesh setup can fail in arbitrary ways and must disable the pass.
            failed = true;
            LOG.error("afterburner passes failed", error);
            return false;
        }
    }

    /** Vertex data of the textured pack, twelve floats per vertex, or null when the mesh file could not be read. */
    static float @Nullable [] packMesh() {
        return ensureInitialized() && thrusterMeshTextured ? thrusterSolidCpu : null;
    }

    /** Box outlines of the same pack, two vertices per edge, or null when the mesh file could not be read. */
    static float @Nullable [] packEdges() {
        return ensureInitialized() && thrusterMeshTextured ? thrusterWireCpu : null;
    }

    private static void buildThrusterMesh() {
        float[] solid = null;
        float[] wire = null;

        try (InputStream in = AfterburnerFx.class.getResourceAsStream("/assets/superflight/effect/jetpack_mesh.txt")) {
            if (in != null) {
                ArrayList<Float> sv = new ArrayList<>(16384);
                ArrayList<Float> wv = new ArrayList<>(16384);
                BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));

                String line;
                while ((line = reader.readLine()) != null) {
                    String text = line.trim();
                    if (!text.isEmpty() && text.charAt(0) != '#') {
                        String[] parts = text.split("\\s+");
                        if (text.charAt(0) == 'v' && parts.length >= 13) {
                            for (int i = 1; i <= 12; i++) {
                                sv.add(Float.parseFloat(parts[i]));
                            }
                        } else if (text.charAt(0) == 'e' && parts.length >= 7) {
                            for (int i = 1; i <= 6; i++) {
                                wv.add(Float.parseFloat(parts[i]));
                            }
                        }
                    }
                }

                if (sv.size() >= 36 && sv.size() % 36 == 0 && wv.size() >= 6) {
                    solid = new float[sv.size()];

                    for (int i = 0; i < solid.length; i++) {
                        solid[i] = sv.get(i);
                    }

                    wire = new float[wv.size()];

                    for (int i = 0; i < wire.length; i++) {
                        wire[i] = wv.get(i);
                    }
                }
            }
        } catch (IOException | RuntimeException error) {
            LOG.debug("jetpack mesh load failed, using default boxes: {}", error.toString());
            solid = null;
            wire = null;
        }

        thrusterMeshTextured = solid != null;
        if (solid == null) {
            int boxes = THRUSTER_BOXES.length / 11;
            solid = new float[boxes * 36 * 12];
            wire = new float[boxes * 24 * 3];
            int sp = 0;
            int wp = 0;
            float[] px = new float[8];
            float[] py = new float[8];
            float[] pz = new float[8];
            int[][] faces =
                    new int[][] {{1, 5, 7, 3}, {0, 2, 6, 4}, {2, 3, 7, 6}, {0, 4, 5, 1}, {4, 6, 7, 5}, {0, 1, 3, 2}};
            float[][] normals = new float[][] {
                {1.0F, 0.0F, 0.0F},
                {-1.0F, 0.0F, 0.0F},
                {0.0F, 1.0F, 0.0F},
                {0.0F, -1.0F, 0.0F},
                {0.0F, 0.0F, 1.0F},
                {0.0F, 0.0F, -1.0F}
            };
            int[][] edges = new int[][] {
                {0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}
            };

            for (int b = 0; b < boxes; b++) {
                int o = b * 11;
                float x0 = THRUSTER_BOXES[o];
                float y0 = THRUSTER_BOXES[o + 1];
                float z0 = THRUSTER_BOXES[o + 2];
                float x1 = THRUSTER_BOXES[o + 3];
                float y1 = THRUSTER_BOXES[o + 4];
                float z1 = THRUSTER_BOXES[o + 5];
                double rot = Math.toRadians(THRUSTER_BOXES[o + 6]);
                float ox = THRUSTER_BOXES[o + 7];
                float oy = THRUSTER_BOXES[o + 8];
                float kind = THRUSTER_BOXES[o + 10];
                float ca = (float) Math.cos(rot);
                float sa = (float) Math.sin(rot);

                for (int i = 0; i < 8; i++) {
                    float x = (i & 1) != 0 ? x1 : x0;
                    float y = (i & 2) != 0 ? y1 : y0;
                    float z = (i & 4) != 0 ? z1 : z0;
                    float rx = x - ox;
                    float ry = y - oy;
                    px[i] = (ox + rx * ca - ry * sa) * 0.0625F;
                    py[i] = (oy + rx * sa + ry * ca) * 0.0625F;
                    pz[i] = z * 0.0625F;
                }

                for (int f = 0; f < 6; f++) {
                    float nx = normals[f][0];
                    float ny = normals[f][1];
                    float nz = normals[f][2];
                    float rnx = nx * ca - ny * sa;
                    float rny = nx * sa + ny * ca;
                    int[] q = faces[f];
                    int[] tri = new int[] {q[0], q[1], q[2], q[0], q[2], q[3]};

                    for (int t = 0; t < 6; t++) {
                        int ci = tri[t];
                        solid[sp++] = px[ci];
                        solid[sp++] = py[ci];
                        solid[sp++] = pz[ci];
                        solid[sp++] = rnx;
                        solid[sp++] = rny;
                        solid[sp++] = nz;
                        solid[sp++] = rnx;
                        solid[sp++] = rny;
                        solid[sp++] = nz;
                        solid[sp++] = 0.0F;
                        solid[sp++] = 0.0F;
                        solid[sp++] = kind;
                    }
                }

                for (int e = 0; e < 12; e++) {
                    for (int t = 0; t < 2; t++) {
                        int ci = edges[e][t];
                        wire[wp++] = px[ci];
                        wire[wp++] = py[ci];
                        wire[wp++] = pz[ci];
                    }
                }
            }

            thrusterSolidVerts = sp / 12;
            thrusterWireVerts = wp / 3;
        } else {
            thrusterSolidVerts = solid.length / 12;
            thrusterWireVerts = wire.length / 3;
        }

        thrusterSolidCpu = solid;
        thrusterSortedCpu = new float[solid.length];
        thrusterTriangles = thrusterSolidVerts / 3;
        thrusterWireCpu = new float[thrusterWireVerts * 12];
        for (int i = 0; i < thrusterWireVerts; i++) {
            int src = i * 3;
            int dst = i * 12;
            thrusterWireCpu[dst] = wire[src];
            thrusterWireCpu[dst + 1] = wire[src + 1];
            thrusterWireCpu[dst + 2] = wire[src + 2];
            thrusterWireCpu[dst + 4] = 1.0F;
            thrusterWireCpu[dst + 7] = 1.0F;
        }
    }

    static void sortThrusterTriangles(
            Vec3 camPos, Vector3f camForward, Vec3 origin, Vec3 axis, Vec3 right, Vec3 up, double scale) {
        int triangles = thrusterTriangles;
        if (triangles > 0 && thrusterSolidCpu != null) {
            if (thrusterSortKeys.length != triangles) {
                thrusterSortKeys = new long[triangles];
            }

            if (thrusterSortedCpu == null || thrusterSortedCpu.length < thrusterSolidCpu.length) {
                thrusterSortedCpu = new float[thrusterSolidCpu.length];
            }

            for (int tri = 0; tri < triangles; tri++) {
                int base = tri * 36;
                double cx = (thrusterSolidCpu[base] + thrusterSolidCpu[base + 12] + thrusterSolidCpu[base + 24]) / 3.0;
                double cy =
                        (thrusterSolidCpu[base + 1] + thrusterSolidCpu[base + 13] + thrusterSolidCpu[base + 25]) / 3.0;
                double cz =
                        (thrusterSolidCpu[base + 2] + thrusterSolidCpu[base + 14] + thrusterSolidCpu[base + 26]) / 3.0;
                double wx = origin.x + scale * (right.x * cx + up.x * cy + axis.x * cz);
                double wy = origin.y + scale * (right.y * cx + up.y * cy + axis.y * cz);
                double wz = origin.z + scale * (right.z * cx + up.z * cy + axis.z * cz);
                double depth = (wx - camPos.x) * camForward.x
                        + (wy - camPos.y) * camForward.y
                        + (wz - camPos.z) * camForward.z;
                int bits = Float.floatToIntBits((float) (-depth));
                int sortable = bits ^ (bits >> 31 | -2147483648);
                thrusterSortKeys[tri] = (long) sortable << 12 | tri;
            }

            Arrays.sort(thrusterSortKeys);
            int write = 0;
            for (int i = 0; i < triangles; i++) {
                int tri = (int) (thrusterSortKeys[i] & 4095L);
                System.arraycopy(thrusterSolidCpu, tri * 36, thrusterSortedCpu, write, 36);
                write += 36;
            }
        }
    }
}
