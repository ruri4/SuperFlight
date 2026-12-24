package one.ruri.superflight.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;

/** Expands contrail point histories into billboard puff buffers. */
final class ContrailPuffs {
    private static final double HEAD_FADE_BLOCKS = 30.0;
    private static final double TAIL_FADE_START = 0.5;
    private static final double CORE_BASE = 2.0;
    private static final double FLUFF_BASE = 2.8;
    private static final double GROWTH = 0.16;
    private static final double GROW_POW = 0.62;
    private static final float CORE_ALPHA = 0.55F;
    private static final float FLUFF_ALPHA = 0.2F;
    private static final int PUFFS_NEAR = 4;
    private static final int MAX_PUFFS = 6000;
    static int occlusionHold;
    static int occlusionTick;
    static final float[] PUFF_X = new float[6000];
    static final float[] PUFF_Y = new float[6000];
    static final float[] PUFF_Z = new float[6000];
    static final float[] PUFF_HALF = new float[6000];
    static final float[] PUFF_ROT = new float[6000];
    static final float[] PUFF_ALPHA = new float[6000];
    static final long[] PUFF_SORT = new long[6000];
    static int puffCount;

    private ContrailPuffs() {}

    static void emitTrailPuffs(
            Minecraft mc,
            Level level,
            double camX,
            double camY,
            double camZ,
            double nowTicks,
            double lifetime,
            double startGap,
            double widthScale,
            double[] sx,
            double[] sy,
            double[] sz,
            double[] sBirth,
            double[] sCum,
            int[] sSeed,
            int ringSize,
            int oldest,
            int trailCount,
            double headCum) {
        for (int k = 0; k < trailCount && puffCount < 6000; k++) {
            int idx = (oldest + k) % ringSize;
            double behind = headCum - sCum[idx];
            if (!(behind < startGap)) {
                double ageSec = Math.max(0.0, (nowTicks - sBirth[idx]) / 20.0);
                double ageNorm = ageSec / lifetime;
                if (!(ageNorm >= 1.0)) {
                    double headFade = smoothstep(0.0, 30.0, behind - startGap);
                    double tailFade = 1.0 - smoothstep(0.5, 1.0, ageNorm);
                    double envelope = headFade * tailFade;
                    if (!(envelope < 0.004)) {
                        double px = sx[idx];
                        double py = sy[idx];
                        double pz = sz[idx];
                        double dcx = px - camX;
                        double dcy = py - camY;
                        double dcz = pz - camZ;
                        double camDistSq = dcx * dcx + dcy * dcy + dcz * dcz;
                        int step;
                        int keep;
                        if (camDistSq < 1440000.0) {
                            step = 1;
                            keep = 4;
                        } else if (camDistSq < 1.225E7) {
                            step = 2;
                            keep = 2;
                        } else if (camDistSq < 8.1E7) {
                            step = 4;
                            keep = 1;
                        } else if (camDistSq < 4.0E8) {
                            step = 8;
                            keep = 1;
                        } else {
                            step = 24;
                            keep = 1;
                        }

                        if (step <= 1 || (int) Math.round(behind / 2.0) % step == 0) {
                            if (ContrailRenderer.frameOccludeTerrain) {
                                int occlusionMask = camDistSq < 2250000.0 ? 1 : (camDistSq < 1.6E7 ? 3 : 7);
                                if ((occlusionTick & occlusionMask) == 0
                                        && TerrainSight.terrainOccluded(level, camX, camY, camZ, px, py - 2.5, pz)) {
                                    occlusionHold = Math.max(step, occlusionMask + 1);
                                }

                                occlusionTick++;
                                if (occlusionHold > 0) {
                                    occlusionHold--;
                                    continue;
                                }
                            }

                            int prev = k > 0 ? (idx - 1 + ringSize) % ringSize : idx;
                            int next = k < trailCount - 1 ? (idx + 1) % ringSize : idx;
                            if (prev == idx) {
                                prev = next;
                            }

                            if (next == idx) {
                                next = prev;
                            }

                            double tx = sx[next] - sx[prev];
                            double ty = sy[next] - sy[prev];
                            double tz = sz[next] - sz[prev];
                            double tlen = Math.sqrt(tx * tx + ty * ty + tz * tz);
                            if (!(tlen < 1.0E-5)) {
                                tx /= tlen;
                                ty /= tlen;
                                tz /= tlen;
                                double sideX = -tz;
                                double sideY = 0.0;
                                double sideZ = tx;
                                double slen = Math.sqrt(sideX * sideX + sideZ * sideZ);
                                if (slen < 1.0E-4) {
                                    sideX = 0.0;
                                    sideY = tz;
                                    sideZ = -ty;
                                    slen = Math.sqrt(sideY * sideY + sideZ * sideZ);
                                    if (slen < 1.0E-5) {
                                        continue;
                                    }
                                }

                                sideX /= slen;
                                sideY /= slen;
                                sideZ /= slen;
                                double vx = sideY * tz - sideZ * ty;
                                double vy = sideZ * tx - sideX * tz;
                                double vz = sideX * ty - sideY * tx;
                                double vlen = Math.sqrt(vx * vx + vy * vy + vz * vz);
                                if (!(vlen < 1.0E-5)) {
                                    vx /= vlen;
                                    vy /= vlen;
                                    vz /= vlen;
                                    double spread = 0.22 + 0.5 * Math.pow(Math.min(ageSec, 45.0) / 45.0, 0.6);
                                    int seed = sSeed[idx];
                                    double coreHalf = sizeAt(2.0, ageSec) * (0.85 + 0.3 * hash(seed, 1)) * widthScale;
                                    double coreAlpha = 0.550000011920929 * envelope * (0.85 + 0.15 * hash(seed, 2));
                                    addPuff(
                                            px,
                                            py,
                                            pz,
                                            (float) coreHalf,
                                            hash(seed, 3) * 3.141592653589793 * 2.0,
                                            (float) coreAlpha,
                                            camX,
                                            camY,
                                            camZ);

                                    for (int j = 1; j < keep; j++) {
                                        double ang = hash(seed, 10 + j) * 3.141592653589793 * 2.0;
                                        double off =
                                                coreHalf * (0.2 + 0.55 * spread) * (0.6 + 0.8 * hash(seed, 20 + j));
                                        double cx = px + (sideX * Math.cos(ang) + vx * Math.sin(ang)) * off;
                                        double cy = py + (sideY * Math.cos(ang) + vy * Math.sin(ang)) * off;
                                        double cz = pz + (sideZ * Math.cos(ang) + vz * Math.sin(ang)) * off;
                                        float half = (float)
                                                (sizeAt(2.8, ageSec) * (0.7 + 0.55 * hash(seed, 30 + j)) * widthScale);
                                        float alpha = (float)
                                                (0.20000000298023224 * envelope * (0.55 + 0.7 * hash(seed, 40 + j)));
                                        addPuff(
                                                cx,
                                                cy,
                                                cz,
                                                half,
                                                hash(seed, 50 + j) * 3.141592653589793 * 2.0,
                                                alpha,
                                                camX,
                                                camY,
                                                camZ);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static void addPuff(
            double x,
            double y,
            double z,
            float half,
            double rotation,
            float alpha,
            double camX,
            double camY,
            double camZ) {
        if (puffCount < 6000 && !(alpha <= 0.004F) && !(half <= 1.0E-4F)) {
            PUFF_X[puffCount] = (float) x;
            PUFF_Y[puffCount] = (float) y;
            PUFF_Z[puffCount] = (float) z;
            PUFF_HALF[puffCount] = half;
            PUFF_ROT[puffCount] = (float) rotation;
            PUFF_ALPHA[puffCount] = alpha;
            puffCount++;
        }
    }

    private static double sizeAt(double base, double ageSec) {
        return base * Math.pow(1.0 + 0.16 * ageSec, 0.62);
    }

    static double smoothstep(double edge0, double edge1, double x) {
        double t = Math.clamp((x - edge0) / (edge1 - edge0), 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    private static float hash(int seed, int salt) {
        int h = seed * -1640531535 + salt * -2048144777;
        h ^= h >>> 15;
        h *= 739982445;
        h ^= h >>> 12;
        h *= 695872825;
        h ^= h >>> 15;
        return (h & 16777215) / 1.6777216E7F;
    }
}
