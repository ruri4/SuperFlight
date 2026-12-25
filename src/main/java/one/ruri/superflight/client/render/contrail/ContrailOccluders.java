package one.ruri.superflight.client.render.contrail;

import net.minecraft.client.Minecraft;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.render.remote.*;
import org.slf4j.Logger;

/** Projects player model bounds into screen-space contrail occluders. */
final class ContrailOccluders {
    private static final Logger LOG = ModLog.forClass(ContrailOccluders.class);

    static final double[] OCC_X = new double[8];
    static final double[] OCC_Y = new double[8];
    static final double[] OCC_R = new double[8];
    static final double[] OCC_Z = new double[8];
    static int occluderCount;

    private ContrailOccluders() {}

    static void collectModelOccluders(Minecraft mc, double camX, double camY, double camZ, double pxPerBlockScale) {
        occluderCount = 0;

        try {
            if (mc.player != null && !mc.options.getCameraType().isFirstPerson()) {
                addOccluder(
                        mc.player.getX(), mc.player.getY() + 0.9, mc.player.getZ(), camX, camY, camZ, pxPerBlockScale);
            }

            for (RemotePilot driven : RemotePilots.DRIVEN.values()) {
                if (RemoteHeadSync.isFresh(driven.id) && !driven.entity.isRemoved() && driven.entity != mc.player) {
                    addOccluder(
                            driven.entity.getX(),
                            driven.entity.getY() + 0.9,
                            driven.entity.getZ(),
                            camX,
                            camY,
                            camZ,
                            pxPerBlockScale);
                }
            }
        } catch (RuntimeException error) {
            LOG.trace("contrail occluder collection failed: {}", error.toString());
            occluderCount = 0;
        }
    }

    private static void addOccluder(
            double x, double y, double z, double camX, double camY, double camZ, double pxPerBlockScale) {
        if (occluderCount < 8) {
            double relX = x - camX;
            double relY = y - camY;
            double relZ = z - camZ;
            ContrailDraw.mul4(ContrailRenderer.VIEW_FLOATS, relX, relY, relZ, 1.0, ContrailDraw.SCRATCH_A);
            double zView = -ContrailDraw.SCRATCH_A[2];
            if (!(zView < 0.5)) {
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
                    OCC_X[occluderCount] = (ndcX * 0.5 + 0.5) * ContrailRenderer.frameWidth;
                    OCC_Y[occluderCount] = (0.5 - ndcY * 0.5) * ContrailRenderer.frameHeight;
                    OCC_R[occluderCount] = Math.max(2.0, 0.9 * pxPerBlockScale / zView);
                    OCC_Z[occluderCount] = zView;
                    occluderCount++;
                }
            }
        }
    }
}
