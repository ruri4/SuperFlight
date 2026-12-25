package one.ruri.superflight.client.render.contrail;

import java.util.Arrays;
import org.joml.Vector3f;

final class ContrailQuads {
    private ContrailQuads() {}

    static void emitBillboards(double camX, double camY, double camZ, Vector3f look, double pxPerBlockScale) {
        for (int i = 0; i < ContrailPuffs.puffCount; i++) {
            double dx = ContrailPuffs.PUFF_X[i] - camX;
            double dy = ContrailPuffs.PUFF_Y[i] - camY;
            double dz = ContrailPuffs.PUFF_Z[i] - camZ;
            float dist2 = (float) Math.min(3.4028234663852886E38, dx * dx + dy * dy + dz * dz);
            ContrailPuffs.PUFF_SORT[i] = (long) Float.floatToIntBits(dist2) << 32 | i & 4294967295L;
        }

        Arrays.sort(ContrailPuffs.PUFF_SORT, 0, ContrailPuffs.puffCount);
        int write = 0;

        for (int s = ContrailPuffs.puffCount - 1; s >= 0 && write + 42 <= ContrailDraw.RAW.length; s--) {
            int i = (int) (ContrailPuffs.PUFF_SORT[s] & 4294967295L);
            double relX = ContrailPuffs.PUFF_X[i] - camX;
            double relY = ContrailPuffs.PUFF_Y[i] - camY;
            double relZ = ContrailPuffs.PUFF_Z[i] - camZ;
            double zView = relX * look.x + relY * look.y + relZ * look.z;
            if (!(zView < 0.75)) {
                ContrailDraw.mul4(ContrailRenderer.VIEW_FLOATS, relX, relY, relZ, 1.0, ContrailDraw.SCRATCH_A);
                ContrailDraw.mul4(
                        ContrailRenderer.PROJECTION_FLOATS,
                        ContrailDraw.SCRATCH_A[0],
                        ContrailDraw.SCRATCH_A[1],
                        ContrailDraw.SCRATCH_A[2],
                        ContrailDraw.SCRATCH_A[3],
                        ContrailDraw.SCRATCH_B);
                if (!(ContrailDraw.SCRATCH_B[3] <= 0.1)) {
                    double ndcX = ContrailDraw.SCRATCH_B[0] / ContrailDraw.SCRATCH_B[3];
                    double ndcY = ContrailDraw.SCRATCH_B[1] / ContrailDraw.SCRATCH_B[3];
                    double screenX = (ndcX * 0.5 + 0.5) * ContrailRenderer.frameWidth;
                    double screenY = (0.5 - ndcY * 0.5) * ContrailRenderer.frameHeight;
                    if (!(ndcX < -1.35) && !(ndcX > 1.35) && !(ndcY < -1.35) && !(ndcY > 1.35)) {
                        double half = ContrailPuffs.PUFF_HALF[i];
                        double minHalf = 1.15 * zView / pxPerBlockScale;
                        if (half < minHalf) {
                            half = minHalf;
                        }

                        boolean behindModel = false;
                        double puffDist = Math.sqrt(relX * relX + relY * relY + relZ * relZ);

                        for (int o = 0; o < ContrailOccluders.occluderCount; o++) {
                            if (!(puffDist <= ContrailOccluders.OCC_Z[o] + 0.5)) {
                                double halfW = Math.min(600.0, ContrailOccluders.OCC_R[o] * 0.6);
                                double halfH = ContrailOccluders.OCC_R[o];
                                double puffPx = half * pxPerBlockScale / Math.max(1.0, puffDist);
                                if (Math.abs(screenX - ContrailOccluders.OCC_X[o]) + puffPx < halfW
                                        && Math.abs(screenY - ContrailOccluders.OCC_Y[o]) + puffPx < halfH) {
                                    behindModel = true;
                                    break;
                                }
                            }
                        }

                        if (!behindModel) {
                            int a = (int) (Math.min(1.0, ContrailPuffs.PUFF_ALPHA[i]) * 255.0);
                            if (a > 1) {
                                double cos = Math.cos(ContrailPuffs.PUFF_ROT[i]);
                                double sin = Math.sin(ContrailPuffs.PUFF_ROT[i]);
                                double ax = ContrailRenderer.frameRightX * cos + ContrailRenderer.frameUpX * sin;
                                double ay = ContrailRenderer.frameRightY * cos + ContrailRenderer.frameUpY * sin;
                                double az = ContrailRenderer.frameRightZ * cos + ContrailRenderer.frameUpZ * sin;
                                double bx = -ContrailRenderer.frameRightX * sin + ContrailRenderer.frameUpX * cos;
                                double by = -ContrailRenderer.frameRightY * sin + ContrailRenderer.frameUpY * cos;
                                double bz = -ContrailRenderer.frameRightZ * sin + ContrailRenderer.frameUpZ * cos;
                                double axs = ax * half;
                                double ays = ay * half;
                                double azs = az * half;
                                double bxs = bx * half;
                                double bys = by * half;
                                double bzs = bz * half;
                                double c0x = relX - axs - bxs;
                                double c0y = relY - ays - bys;
                                double c0z = relZ - azs - bzs;
                                double c1x = relX + axs - bxs;
                                double c1y = relY + ays - bys;
                                double c1z = relZ + azs - bzs;
                                double c2x = relX + axs + bxs;
                                double c2y = relY + ays + bys;
                                double c2z = relZ + azs + bzs;
                                double c3x = relX - axs + bxs;
                                double c3y = relY - ays + bys;
                                double c3z = relZ - azs + bzs;
                                float af = a / 255.0F;
                                write = ContrailDraw.pushRawVertex(write, c0x, c0y, c0z, 0.0F, 1.0F, af);
                                write = ContrailDraw.pushRawVertex(write, c1x, c1y, c1z, 1.0F, 1.0F, af);
                                write = ContrailDraw.pushRawVertex(write, c2x, c2y, c2z, 1.0F, 0.0F, af);
                                write = ContrailDraw.pushRawVertex(write, c0x, c0y, c0z, 0.0F, 1.0F, af);
                                write = ContrailDraw.pushRawVertex(write, c2x, c2y, c2z, 1.0F, 0.0F, af);
                                write = ContrailDraw.pushRawVertex(write, c3x, c3y, c3z, 0.0F, 0.0F, af);
                            }
                        }
                    }
                }
            }
        }

        ContrailDraw.rawVertexCount = write / 7;
    }
}
