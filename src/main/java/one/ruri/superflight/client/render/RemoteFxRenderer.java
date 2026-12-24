package one.ruri.superflight.client.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.audio.RemoteAudioCue;
import one.ruri.superflight.client.ui.ControlPanelScreen;
import one.ruri.superflight.fabric.client.FabricClientBridge;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.slf4j.Logger;

public final class RemoteFxRenderer {
    private static final Logger LOG = one.ruri.superflight.ModLog.forClass(RemoteFxRenderer.class);
    private static final double MAX_EFFECT_DISTANCE = 500000.0;
    private static final double NEAR_EFFECT_DISTANCE = 320.0;
    private static final double REAL_DISTANCE = 320.0;
    private static final int MAX_REMOTES = 8;
    private static final int MAX_VAPOURS = 12;
    private static final BindGroupLayout UBO_LAYOUT = MachRender.uboLayout("RemoteFxParams");
    private static final BindGroupLayout DEPTH_LAYOUT = MachRender.samplerLayout("uDepthTex");
    private static final RenderPipeline PIPELINE = MachRender.createFullscreenDepthOverlayPipeline(
            "remote_fx", "core/mach_remote_fx", UBO_LAYOUT, DEPTH_LAYOUT, MachRender.BLEND_ONE_ONE);
    private static boolean failed;
    private static final List<ContrailRenderer.RemoteFxState> STATES = new ArrayList<>();
    private static long lastFrameNanos;
    private static volatile long lastEffectMs;
    private static final Map<Integer, RemoteFxRenderer.OdSmooth> OD_SMOOTH = new HashMap<>();
    private static final Map<Integer, Boolean> OD_EXIT_SOUNDED = new HashMap<>();
    private static final List<ContrailRenderer.RemoteFxState> NEAR = new ArrayList<>();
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
    private static final List<RemoteFxRenderer.Vapour> VAPOURS = new ArrayList<>();

    public static boolean remoteEffectsRecent() {
        return System.currentTimeMillis() - lastEffectMs < 150L;
    }

    public static void acceptFxEvent(
            int senderId,
            int type,
            double x,
            double y,
            double z,
            float ax,
            float ay,
            float az,
            float a,
            float b,
            float c) {
        if (type == 1) {
            VAPOURS.add(new RemoteFxRenderer.Vapour(
                    x, y, z, System.currentTimeMillis(), a, Math.max(0.05F, b) * 1000.0F, Math.max(0.05F, c)));

            while (VAPOURS.size() > 12) {
                VAPOURS.remove(0);
            }
        }
    }

    public static void onRenderAfterLevel(LevelRenderFrame frame) {
        if (!ControlPanelScreen.isOpen()) {
            {
                Minecraft mc = Minecraft.getInstance();
                if (mc.level != null && mc.player != null && mc.options != null) {
                    long nowMs = System.currentTimeMillis();
                    VAPOURS.removeIf(vapour -> (float) (nowMs - vapour.bornMs) > vapour.durationMs);
                    long frameNanos = System.nanoTime();
                    float frameDt = lastFrameNanos == 0L
                            ? 0.016F
                            : Math.min(0.12F, Math.max(0.001F, (float) (frameNanos - lastFrameNanos) / 1.0E9F));
                    lastFrameNanos = frameNanos;
                    ContrailRenderer.collectRemoteFx(STATES, frameDt);
                    if (!STATES.isEmpty() || !VAPOURS.isEmpty()) {
                        GpuTextureView depthCopy = MachRender.copyMainDepth();
                        int depthWidth = depthCopy != null
                                ? depthCopy.getWidth(0)
                                : Math.max(1, mc.getWindow().getWidth());
                        int depthHeight = depthCopy != null
                                ? depthCopy.getHeight(0)
                                : Math.max(1, mc.getWindow().getHeight());
                        AfterburnerFx.setRemoteSceneDepth(0, depthWidth, depthHeight);
                        AfterburnerFx.setRemoteSceneDepthView(depthCopy);
                        Camera camera = mc.gameRenderer.mainCamera();
                        Vec3 camPos = camera.position();
                        double time = (float) mc.level.getGameTime()
                                + frame.partialTick().getGameTimeDeltaPartialTick(false);
                        NEAR.clear();

                        for (ContrailRenderer.RemoteFxState state : STATES) {
                            if (NEAR.size() >= 8) {
                                break;
                            }

                            double dx = state.x - camPos.x;
                            double dy = state.y - camPos.y;
                            double dz = state.z - camPos.z;
                            if (dx * dx + dy * dy + dz * dz <= 102400.0) {
                                NEAR.add(state);
                            }
                        }

                        if (!NEAR.isEmpty() && AfterburnerFx.beginRemotePass()) {
                            Vector3f worldForward = new Vector3f(camera.forwardVector());
                            Vector3f worldUp = new Vector3f(camera.upVector());
                            Vector3f worldRight = new Vector3f(camera.leftVector()).negate();

                            try {
                                for (ContrailRenderer.RemoteFxState state : NEAR) {
                                    if ((state.fxFlags & 1) != 0 && state.hasAttitude) {
                                        boolean meteor = (state.fxFlags & 4) != 0 && OdMeteorFx.shown();
                                        float plume = Math.max(0.0F, Math.min(1.0F, state.plume));
                                        float reveal = WornPack.drew(state.entityId)
                                                ? 0.0F
                                                : Math.max(0.0F, Math.min(1.0F, state.reveal));
                                        if (!meteor
                                                && (!(plume < 0.01F) || !(reveal < 0.01F))
                                                && !ContrailRenderer.lineOfSightBlocked(
                                                        mc, camPos, new Vec3(state.x, state.y, state.z))) {
                                            AfterburnerFx.drawRemoteFx(
                                                    mc,
                                                    camPos,
                                                    state.x,
                                                    state.y,
                                                    state.z,
                                                    new Quaternionf(state.attitude),
                                                    plume,
                                                    reveal,
                                                    1.5F,
                                                    false,
                                                    worldForward,
                                                    worldUp,
                                                    worldRight,
                                                    time);
                                        }
                                    }
                                }
                            } finally {
                                AfterburnerFx.endRemotePass();
                            }
                        }

                        Set<Integer> activeOd = new HashSet<>();

                        for (ContrailRenderer.RemoteFxState state : STATES) {
                            if (!(state.odRamp <= 0.004F)) {
                                RemoteFxRenderer.OdSmooth smooth = OD_SMOOTH.get(state.entityId);
                                if (!(state.odElapsed < 0.0F) || smooth != null) {
                                    Vector3f forward;
                                    Vector3f up;
                                    if (state.hasAttitude) {
                                        Quaternionf attitude = new Quaternionf(state.attitude);
                                        forward = attitude.transform(new Vector3f(0.0F, 0.0F, 1.0F))
                                                .normalize();
                                        up = attitude.transform(new Vector3f(0.0F, 1.0F, 0.0F))
                                                .normalize();
                                    } else {
                                        float yawRad = (float) Math.toRadians(state.yaw);
                                        forward = new Vector3f(
                                                (float) (-Math.sin(yawRad)), 0.0F, (float) Math.cos(yawRad));
                                        up = new Vector3f(0.0F, 1.0F, 0.0F);
                                    }

                                    Vec3 axis = new Vec3(forward.x, forward.y, forward.z);
                                    if (state.odPath != null && state.odPath.size() >= 2) {
                                        Vec3 a = state.odPath.get(state.odPath.size() - 2);
                                        Vec3 b = state.odPath.get(state.odPath.size() - 1);
                                        Vec3 delta = b.subtract(a);
                                        if (delta.lengthSqr() > 1.0E-6) {
                                            axis = delta.normalize();
                                        }
                                    }

                                    Vec3 head = new Vec3(
                                            state.x + axis.x * 1.2 + up.x * 0.35,
                                            state.y + axis.y * 1.2 + up.y * 0.35,
                                            state.z + axis.z * 1.2 + up.z * 0.35);
                                    double odDistance = Math.sqrt((state.x - camPos.x) * (state.x - camPos.x)
                                            + (state.y - camPos.y) * (state.y - camPos.y)
                                            + (state.z - camPos.z) * (state.z - camPos.z));
                                    if (!(odDistance > 500000.0)) {
                                        float scale =
                                                state.odScale > 1.0E-4F ? state.odScale : OdMeteorFx.currentScale();
                                        double odReference = Math.max(2.0, state.odCamDist);
                                        float odGain = (float) Math.max(1.0, Math.min(10.0, odDistance / odReference));
                                        if (smooth == null) {
                                            smooth = new RemoteFxRenderer.OdSmooth();
                                            OD_SMOOTH.put(state.entityId, smooth);
                                        }

                                        if (!smooth.init) {
                                            smooth.head = head;
                                            smooth.axis.set(axis.x, axis.y, axis.z);
                                            smooth.localElapsed = Math.max(0.0F, state.odElapsed);
                                            smooth.init = true;
                                        } else {
                                            float alpha = 1.0F - (float) Math.exp(-Math.max(0.001F, frameDt) * 18.0F);
                                            smooth.head = new Vec3(
                                                    smooth.head.x + (head.x - smooth.head.x) * alpha,
                                                    smooth.head.y + (head.y - smooth.head.y) * alpha,
                                                    smooth.head.z + (head.z - smooth.head.z) * alpha);
                                            smooth.axis.lerp(
                                                    new Vector3f((float) axis.x, (float) axis.y, (float) axis.z),
                                                    alpha);
                                            if (smooth.axis.lengthSquared() < 1.0E-6F) {
                                                smooth.axis.set((float) axis.x, (float) axis.y, (float) axis.z);
                                            } else {
                                                smooth.axis.normalize();
                                            }

                                            smooth.localElapsed = smooth.localElapsed + Math.max(0.0F, frameDt);
                                            if (state.odElapsed >= 0.0F) {
                                                float diff = state.odElapsed - smooth.localElapsed;
                                                if (Math.abs(diff) > 0.3F) {
                                                    smooth.localElapsed = state.odElapsed;
                                                } else {
                                                    smooth.localElapsed =
                                                            smooth.localElapsed + diff * Math.min(1.0F, frameDt * 8.0F);
                                                }
                                            }
                                        }

                                        float elapsed = Math.max(0.0F, smooth.localElapsed);
                                        float meteorTime = Math.max(0.0F, elapsed - 3.0F);
                                        Vec3 smoothAxis = new Vec3(smooth.axis.x, smooth.axis.y, smooth.axis.z);
                                        activeOd.add(state.entityId);
                                        if (elapsed >= OdMeteorFx.flashSeconds()) {
                                            if (OD_EXIT_SOUNDED.put(state.entityId, Boolean.TRUE) == null) {
                                                RemoteAudioCue.playOdExit(smooth.head.x, smooth.head.y, smooth.head.z);
                                                ContrailRenderer.logRemoteFx("remote_od_exit d=" + fmt(odDistance)
                                                        + " gain=" + fmt(odGain) + " elapsed=" + fmt(elapsed));
                                            }
                                        } else {
                                            OD_EXIT_SOUNDED.remove(state.entityId);
                                        }

                                        if (OdMeteorFx.shown()
                                                && !ContrailRenderer.lineOfSightBlocked(mc, camPos, smooth.head)) {
                                            ContrailRenderer.logRemoteFx(
                                                    "remote_od_meteor d=" + fmt(odDistance) + " gain=" + fmt(odGain)
                                                            + " ramp=" + fmt(state.odRamp) + " elapsed=" + fmt(elapsed)
                                                            + " trail="
                                                            + (state.odPath == null ? 0 : state.odPath.size()) + " occ="
                                                            + (depthCopy != null ? "on" : "off") + " size=" + depthWidth
                                                            + "x" + depthHeight);
                                            OdMeteorFx.setRemoteSceneDepthView(depthCopy);
                                            float flashAge = elapsed - OdMeteorFx.flashSeconds();
                                            float flashGrowth = 1.0F;
                                            if (flashAge >= 0.0F && flashAge < 1.2F) {
                                                flashGrowth =
                                                        (float) Math.max(1.0, Math.min(60.0, odDistance / 2000.0));
                                            }

                                            float renderGain = odGain * flashGrowth;
                                            float rayScale = (float)
                                                    Math.max(1.0, Math.min(40000.0, odDistance / 6000.0 * flashGrowth));
                                            OdMeteorFx.renderRemote(
                                                    mc,
                                                    smooth.head,
                                                    smoothAxis,
                                                    meteorTime,
                                                    state.odRamp,
                                                    elapsed,
                                                    scale,
                                                    renderGain,
                                                    0.0F,
                                                    state.hasAttitude ? new Quaternionf(state.attitude) : null,
                                                    rayScale);
                                        }
                                    }
                                }
                            }
                        }

                        if (!OD_SMOOTH.isEmpty()) {
                            OD_SMOOTH.keySet().removeIf(id -> !activeOd.contains(id));
                        }

                        if (!OD_EXIT_SOUNDED.isEmpty()) {
                            OD_EXIT_SOUNDED.keySet().removeIf(id -> !activeOd.contains(id));
                        }

                        int count = 0;
                        int starCount = 0;
                        StringBuilder probe = new StringBuilder();
                        Vector3f starForward = new Vector3f(camera.forwardVector());
                        Vector3f starUp = new Vector3f(camera.upVector());
                        Vector3f starRight = new Vector3f(camera.leftVector()).negate();
                        float starTanHalf = 1.0F
                                / Math.max(
                                        FabricClientBridge.lastProjectionMatrix()
                                                .m11(),
                                        1.0E-4F);
                        float starAspect = (float) mc.getWindow().getWidth()
                                / Math.max(1, mc.getWindow().getHeight());

                        for (ContrailRenderer.RemoteFxState state : STATES) {
                            if (starCount >= 8) {
                                break;
                            }

                            float progress = state.countdownProgress;
                            if (!(progress < 0.0F) && !(progress >= 1.0F)) {
                                Vec3 anchor = ContrailRenderer.remoteChargeAnchor(
                                        state.entityId, frame.partialTick().getGameTimeDeltaPartialTick(false));
                                if (anchor != null && !ContrailRenderer.lineOfSightBlocked(mc, camPos, anchor)) {
                                    double rx = anchor.x - camPos.x;
                                    double ry = anchor.y - camPos.y;
                                    double rz = anchor.z - camPos.z;
                                    double starDistance = Math.sqrt(rx * rx + ry * ry + rz * rz);
                                    if (!(starDistance > 500000.0)) {
                                        float z =
                                                (float) (rx * starForward.x + ry * starForward.y + rz * starForward.z);
                                        if (!(z <= 0.1F)) {
                                            float nx = (float) (rx * starRight.x + ry * starRight.y + rz * starRight.z)
                                                    / (z * starTanHalf * starAspect);
                                            float ny = (float) (rx * starUp.x + ry * starUp.y + rz * starUp.z)
                                                    / (z * starTanHalf);
                                            float u = nx * 0.5F + 0.5F;
                                            float v = ny * 0.5F + 0.5F;
                                            if (!(u < -0.5F) && !(u > 1.5F) && !(v < -0.5F) && !(v > 1.5F)) {
                                                double reference = Math.max(2.0, state.odCamDist);
                                                float starGain =
                                                        (float) Math.max(1.0, Math.min(10.0, starDistance / reference));
                                                float screenScale = starGain
                                                        * (float) reference
                                                        / (float) Math.max(starDistance, 0.001);
                                                float starConfigSize = FxConfig.SPEC.isLoaded()
                                                        ? FxConfig.FOCUS_STAR_SIZE
                                                                .get()
                                                                .floatValue()
                                                        : 1.15F;
                                                STAR_POS[starCount * 2] = u;
                                                STAR_POS[starCount * 2 + 1] = v;
                                                STAR_SIZES[starCount] = starConfigSize / Math.max(screenScale, 0.001F);
                                                float starAnim = 0.7F + 0.3F * Math.min(1.0F, progress / 0.85F);
                                                float twinkle = 0.5F
                                                        + 0.5F
                                                                * (float) Math.sin(((float) mc.level.getGameTime()
                                                                                + frame.partialTick()
                                                                                        .getGameTimeDeltaPartialTick(
                                                                                                false))
                                                                        * 0.9F);
                                                starAnim *= 0.5F + 0.5F * twinkle;
                                                STAR_ALPHAS[starCount] = 1.75F * starAnim * (1.0F + progress * 1.8F);
                                                STAR_DEPTH[starCount] = z;
                                                if (probe.length() < 140) {
                                                    if (probe.length() > 0) {
                                                        probe.append(" | ");
                                                    }

                                                    probe.append("cd=")
                                                            .append(fmt(progress))
                                                            .append(" d=")
                                                            .append(fmt(starDistance))
                                                            .append(" gain=")
                                                            .append(fmt(starGain));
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

                        for (RemoteFxRenderer.Vapour vapour : VAPOURS) {
                            if (!vapourOn || vapCount >= 12) {
                                break;
                            }

                            float age = (float) (nowMs - vapour.bornMs) / vapour.durationMs;
                            if (!(age < 0.0F) && !(age > 1.0F)) {
                                double vapourDistance = Math.sqrt((vapour.x - camPos.x) * (vapour.x - camPos.x)
                                        + (vapour.y - camPos.y) * (vapour.y - camPos.y)
                                        + (vapour.z - camPos.z) * (vapour.z - camPos.z));
                                if (!(vapourDistance > 20000.0)
                                        && !ContrailRenderer.lineOfSightBlocked(
                                                mc, camPos, new Vec3(vapour.x, vapour.y, vapour.z))) {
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
                            lastEffectMs = nowMs;
                            ContrailRenderer.logRemoteFx(
                                    "remote_fx stars=" + starCount + " vapours=" + vapCount + " " + probe);
                            float[] u = new float[204];
                            MachRender.CameraBasis basis = MachRender.stageCameraBasis(mc);
                            Matrix4f proj = FabricClientBridge.lastProjectionMatrix();
                            packVec4(u, 0, basis.right().x, basis.right().y, basis.right().z, basis.tanHalfFov());
                            packVec4(u, 1, basis.up().x, basis.up().y, basis.up().z, basis.aspect());
                            packVec4(u, 2, basis.forward().x, basis.forward().y, basis.forward().z, (float)
                                    (time * 0.05));
                            packVec4(u, 3, count, vapCount, starCount, depthCopy != null ? 1.0F : 0.0F);
                            packVec4(u, 4, depthWidth, depthHeight, proj.m22(), proj.m32());

                            for (int i = 0; i < 8; i++) {
                                packVec4(u, 5 + i, ORIGINS[i * 3], ORIGINS[i * 3 + 1], ORIGINS[i * 3 + 2], LENS[i]);
                                packVec4(u, 13 + i, AXES[i * 3], AXES[i * 3 + 1], AXES[i * 3 + 2], RADII[i]);
                                packVec4(
                                        u,
                                        21 + i,
                                        CENTERS[i * 3],
                                        CENTERS[i * 3 + 1],
                                        CENTERS[i * 3 + 2],
                                        INTENSITIES[i]);
                                float vapX = i < vapCount ? vapPos[i * 3] : 0.0F;
                                float vapY = i < vapCount ? vapPos[i * 3 + 1] : 0.0F;
                                float vapZ = i < vapCount ? vapPos[i * 3 + 2] : 0.0F;
                                float vapR = i < vapCount ? vapRadius[i] : 0.0F;
                                packVec4(u, 31 + i, vapX, vapY, vapZ, vapR);
                                packVec4(
                                        u, 41 + i, STAR_POS[i * 2], STAR_POS[i * 2 + 1], STAR_SIZES[i], STAR_ALPHAS[i]);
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
                                            MachRender.packFloats(u),
                                            "uDepthTex",
                                            depthCopy);
                                } catch (Throwable error) {
                                    // Render failures must not abort frame rendering, and failed skips later passes.
                                    failed = true;
                                    LOG.error("remote fx draw failed", error);
                                }
                            }
                        }
                    }
                } else {
                    VAPOURS.clear();
                }
            }
        }
    }

    private static String fmt(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static void packVec4(float[] out, int slot, float x, float y, float z, float w) {
        int base = slot * 4;
        out[base] = x;
        out[base + 1] = y;
        out[base + 2] = z;
        out[base + 3] = w;
    }

    private static final class OdSmooth {
        Vec3 head;
        final Vector3f axis = new Vector3f(0.0F, 0.0F, 1.0F);
        float localElapsed;
        boolean init;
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
