package one.ruri.superflight.client.render.remote;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.*;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.render.TerrainSight;
import one.ruri.superflight.client.render.effect.EffectOffsets;
import one.ruri.superflight.client.render.gpu.*;
import one.ruri.superflight.config.client.CountdownSettings;
import one.ruri.superflight.fabric.client.FabricClientBridge;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.slf4j.Logger;

final class RemoteFxOverlayPass {
    private static final Logger LOG = ModLog.forClass(RemoteFxOverlayPass.class);

    private static final BindGroupLayout UBO_LAYOUT = MachPipelines.uboLayout("RemoteFxParams");
    private static final BindGroupLayout DEPTH_LAYOUT = MachPipelines.samplerLayout("uDepthTex");
    private static final RenderPipeline PIPELINE = MachPipelines.createFullscreenDepthOverlayPipeline(
            "remote_fx", "core/mach_remote_fx", UBO_LAYOUT, DEPTH_LAYOUT, MachPipelines.BLEND_ONE_ONE);
    private static boolean failed;
    private static final float[] ORIGINS = new float[24];
    private static final float[] AXES = new float[24];
    private static final float[] CENTERS = new float[24];
    private static final float[] LENS = new float[8];
    private static final float[] RADII = new float[8];
    private static final float[] INTENSITIES = new float[8];
    private static final float[] BURNS = new float[8];
    private static final float[] STAR_POS = new float[16];
    private static final float[] STAR_SIZES = new float[8];
    private static final float[] STAR_ALPHAS = new float[8];
    private static final float[] STAR_DEPTH = new float[8];
    private static final List<Vapour> VAPOURS = new ArrayList<>();

    private RemoteFxOverlayPass() {}

    static void acceptVapour(double x, double y, double z, float a, float b, float c) {
        VAPOURS.add(
                new Vapour(x, y, z, System.currentTimeMillis(), a, Math.max(0.05F, b) * 1000.0F, Math.max(0.05F, c)));

        while (VAPOURS.size() > 12) {
            VAPOURS.remove(0);
        }
    }

    static void pruneVapours(long nowMs) {
        VAPOURS.removeIf(vapour -> (float) (nowMs - vapour.bornMs) > vapour.durationMs);
    }

    static void clearVapours() {
        VAPOURS.clear();
    }

    static boolean hasVapours() {
        return !VAPOURS.isEmpty();
    }

    static boolean render(
            Minecraft mc,
            LevelRenderFrame frame,
            Camera camera,
            Vec3 camPos,
            double time,
            long nowMs,
            GpuTextureView depthCopy,
            int depthWidth,
            int depthHeight,
            List<RemotePilots.RemoteFxState> states) {
        int count = 0;
        int starCount = 0;
        StringBuilder probe = new StringBuilder();
        Vector3f starForward = new Vector3f(camera.forwardVector());
        Vector3f starUp = new Vector3f(camera.upVector());
        Vector3f starRight = new Vector3f(camera.leftVector()).negate();
        float starTanHalf =
                1.0F / Math.max(FabricClientBridge.lastProjectionMatrix().m11(), 1.0E-4F);
        float starAspect =
                (float) mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight());

        for (RemotePilots.RemoteFxState state : states) {
            if (starCount >= 8) {
                break;
            }

            float progress = state.countdownProgress;
            if (!(progress < 0.0F) && !(progress >= 1.0F)) {
                Vec3 anchor = RemotePilots.remoteChargeAnchor(
                        state.entityId, frame.partialTick().getGameTimeDeltaPartialTick(false));
                if (anchor != null && !TerrainSight.lineOfSightBlocked(mc, camPos, anchor)) {
                    double rx = anchor.x - camPos.x;
                    double ry = anchor.y - camPos.y;
                    double rz = anchor.z - camPos.z;
                    double starDistance = Math.sqrt(rx * rx + ry * ry + rz * rz);
                    if (!(starDistance > 500000.0)) {
                        float z = (float) (rx * starForward.x + ry * starForward.y + rz * starForward.z);
                        if (!(z <= 0.1F)) {
                            float nx = (float) (rx * starRight.x + ry * starRight.y + rz * starRight.z)
                                    / (z * starTanHalf * starAspect);
                            float ny = (float) (rx * starUp.x + ry * starUp.y + rz * starUp.z) / (z * starTanHalf);
                            float u = nx * 0.5F + 0.5F;
                            float v = ny * 0.5F + 0.5F;
                            if (!(u < -0.5F) && !(u > 1.5F) && !(v < -0.5F) && !(v > 1.5F)) {
                                double reference = Math.max(2.0, state.odCamDist);
                                float starGain = (float) Math.max(1.0, Math.min(10.0, starDistance / reference));
                                float screenScale =
                                        starGain * (float) reference / (float) Math.max(starDistance, 0.001);
                                float starConfigSize =
                                        CountdownSettings.FOCUS_STAR_SIZE.get().floatValue();
                                STAR_POS[starCount * 2] = u;
                                STAR_POS[starCount * 2 + 1] = v;
                                STAR_SIZES[starCount] = starConfigSize / Math.max(screenScale, 0.001F);
                                float starAnim = 0.7F + 0.3F * Math.min(1.0F, progress / 0.85F);
                                float twinkle = 0.5F
                                        + 0.5F
                                                * (float) Math.sin(((float) mc.level.getGameTime()
                                                                + frame.partialTick()
                                                                        .getGameTimeDeltaPartialTick(false))
                                                        * 0.9F);
                                starAnim *= 0.5F + 0.5F * twinkle;
                                STAR_ALPHAS[starCount] = 1.75F * starAnim * (1.0F + progress * 1.8F);
                                STAR_DEPTH[starCount] = z;
                                if (probe.length() < 140) {
                                    if (probe.length() > 0) {
                                        probe.append(" | ");
                                    }

                                    probe.append("cd=")
                                            .append(RemoteFxOdPass.fmt(progress))
                                            .append(" d=")
                                            .append(RemoteFxOdPass.fmt(starDistance))
                                            .append(" gain=")
                                            .append(RemoteFxOdPass.fmt(starGain));
                                }

                                starCount++;
                            }
                        }
                    }
                }
            }
        }

        float[] vapPos = new float[36];
        float[] vapRadius = new float[12];
        float[] vapAlpha = new float[12];
        int vapCount = 0;
        boolean vapourOn = EffectOffsets.visible("vapour");

        for (Vapour vapour : VAPOURS) {
            if (!vapourOn || vapCount >= 12) {
                break;
            }

            float age = (float) (nowMs - vapour.bornMs) / vapour.durationMs;
            if (!(age < 0.0F) && !(age > 1.0F)) {
                double vapourDistance = Math.sqrt((vapour.x - camPos.x) * (vapour.x - camPos.x)
                        + (vapour.y - camPos.y) * (vapour.y - camPos.y)
                        + (vapour.z - camPos.z) * (vapour.z - camPos.z));
                if (!(vapourDistance > 20000.0)
                        && !TerrainSight.lineOfSightBlocked(mc, camPos, new Vec3(vapour.x, vapour.y, vapour.z))) {
                    float vapourGain = (float) Math.max(1.0, Math.min(5.0, vapourDistance / 24.0));
                    float envelope = (1.0F - age) * (1.0F - age);
                    vapPos[vapCount * 3] = (float) (vapour.x - camPos.x);
                    vapPos[vapCount * 3 + 1] = (float) (vapour.y - camPos.y);
                    vapPos[vapCount * 3 + 2] = (float) (vapour.z - camPos.z);
                    vapRadius[vapCount] = vapour.size * (1.2F + 7.0F * age) * vapourGain;
                    vapAlpha[vapCount] = vapour.peak * envelope * 0.75F;
                    vapCount++;
                }
            }
        }

        if (count != 0 || vapCount != 0 || starCount != 0) {
            RemoteFxCollector.logRemoteFx("remote_fx stars=" + starCount + " vapours=" + vapCount + " " + probe);
            float[] u = new float[204];
            MachRender.CameraBasis basis = MachRender.stageCameraBasis(mc);
            Matrix4f proj = FabricClientBridge.lastProjectionMatrix();
            packVec4(u, 0, basis.right().x, basis.right().y, basis.right().z, basis.tanHalfFov());
            packVec4(u, 1, basis.up().x, basis.up().y, basis.up().z, basis.aspect());
            packVec4(u, 2, basis.forward().x, basis.forward().y, basis.forward().z, (float) (time * 0.05));
            packVec4(u, 3, count, vapCount, starCount, depthCopy != null ? 1.0F : 0.0F);
            packVec4(u, 4, depthWidth, depthHeight, proj.m22(), proj.m32());

            for (int i = 0; i < 8; i++) {
                packVec4(u, 5 + i, ORIGINS[i * 3], ORIGINS[i * 3 + 1], ORIGINS[i * 3 + 2], LENS[i]);
                packVec4(u, 13 + i, AXES[i * 3], AXES[i * 3 + 1], AXES[i * 3 + 2], RADII[i]);
                packVec4(u, 21 + i, CENTERS[i * 3], CENTERS[i * 3 + 1], CENTERS[i * 3 + 2], INTENSITIES[i]);
                float vapX = i < vapCount ? vapPos[i * 3] : 0.0F;
                float vapY = i < vapCount ? vapPos[i * 3 + 1] : 0.0F;
                float vapZ = i < vapCount ? vapPos[i * 3 + 2] : 0.0F;
                float vapR = i < vapCount ? vapRadius[i] : 0.0F;
                packVec4(u, 31 + i, vapX, vapY, vapZ, vapR);
                packVec4(u, 41 + i, STAR_POS[i * 2], STAR_POS[i * 2 + 1], STAR_SIZES[i], STAR_ALPHAS[i]);
                u[116 + i] = BURNS[i];
                u[156 + i] = i < vapCount ? vapAlpha[i] : 0.0F;
                u[196 + i] = STAR_DEPTH[i];
            }

            if (!failed) {
                try {
                    MachRender.drawFullscreenDepthOverlay(
                            "Superflight RemoteFx",
                            PIPELINE,
                            "RemoteFxParams",
                            GpuUploads.packFloats(u),
                            "uDepthTex",
                            depthCopy);
                } catch (Throwable error) {
                    // Render failures must not abort frame rendering, and failed skips later passes.
                    failed = true;
                    LOG.error("remote fx draw failed", error);
                }
            }
            return true;
        }
        return false;
    }

    private static void packVec4(float[] out, int slot, float x, float y, float z, float w) {
        int base = slot * 4;
        out[base] = x;
        out[base + 1] = y;
        out[base + 2] = z;
        out[base + 3] = w;
    }

    private static final class Vapour {
        final double x;
        final double y;
        final double z;
        final long bornMs;
        final float peak;
        final float durationMs;
        final float size;

        Vapour(double x, double y, double z, long bornMs, float peak, float durationMs, float size) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.bornMs = bornMs;
            this.peak = peak;
            this.durationMs = durationMs;
            this.size = size;
        }
    }
}
