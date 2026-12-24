package one.ruri.superflight.client.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.fabric.client.FabricClientBridge;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/** Renders the afterburner plume and nozzle flame passes. */
final class PlumeRenderer {
    private static final Logger LOG = ModLog.forClass(PlumeRenderer.class);
    private static final BindGroupLayout PLUME_UBO = MachPipelines.uboLayout("AbPlumeParams");
    private static final BindGroupLayout PLUME_DEPTH_SAMPLER = MachPipelines.samplerLayout("uDepthTex");
    private static final RenderPipeline PLUME_PIPELINE = MachPipelines.createFullscreenDepthOverlayPipeline(
            "ab_plume", "core/mach_ab_plume", PLUME_UBO, PLUME_DEPTH_SAMPLER, MachPipelines.BLEND_ONE_ONE);
    private static final float NOZZLE_RADIUS = 0.28125F;
    static @Nullable GpuTextureView passDepthView;
    private static final float PX = 0.016129032F;
    private static final float TUNE_LENGTH = 3.0938F;
    private static final float TUNE_MOUTH = 0.15750967F;
    private static final float TUNE_TIP = 0.026209679F;
    private static final float TUNE_EXPO = 1.0F;
    private static final float TUNE_TUBE_OPACITY = 10.0F;
    private static final float TUNE_TUBE_FADE = 2.25F;
    private static final float TUNE_CORE_BRIGHT = 40.0F;
    private static final float TUNE_CORE_CLEAR = 1.0F;
    private static final float TUNE_HOLLOW_START = -0.67F;
    private static final float TUNE_HOLLOW_SPAN = 1.32F;
    private static final float TUNE_EDGE_BRIGHT = 13.5F;
    private static final float TUNE_EDGE_DECAY = 0.25F;
    private static final float TUNE_OUT_BRIGHT = 0.0F;
    private static final float TUNE_OUT_WIDTH = 0.0F;
    private static final float TUNE_OUT_FALLOFF = 0.05F;
    private static final float TUNE_IN_BRIGHT = 0.35F;
    private static final float TUNE_IN_WIDTH = 0.2F;
    private static final float TUNE_IN_FALLOFF = 0.05F;
    private static final float TUNE_EDGE_TAIL = 0.95F;
    private static final float TUNE_TUBE_GLOW = 0.4F;
    private static final float TUNE_FLOW_BRIGHT = 17.5F;
    private static final float TUNE_FLOW_SPEED = 46.0F;
    private static final float TUNE_FLOW_SPREAD = 0.48F;
    private static final float TUNE_FLOW_DIA = 1.28F;
    private static final float TUNE_FLOW_OFFSET = 5.0F;
    private static final float TUNE_WAKE_OFFSET = -0.0625F;
    private static final float TUNE_RING_OFFSET = 0.0F;
    private static final float TUNE_HALO_WIDTH = 0.02F;
    private static final float TUNE_MAGENTA_WIDTH = 0.16F;
    private static final float TUNE_RING_CORE_W = 0.5F;
    private static final float TUNE_CORE_RADIUS = 1.07F;
    private static final float TUNE_DISC_SOFT = 2.2F;
    private static final float TUNE_RING_SHAKE = 0.0094F;
    private static final float TUNE_RING_SHAKE_FREQ = 60.0F;
    private static final float TUNE_RING_FLICKER = 0.19F;
    private static final float TUNE_EMERGE_SPEED = 0.0F;
    private static final float TUNE_EDGE_SPEED = 0.9F;
    private static final float TUNE_RIM_RADIUS = 1.17F;
    private static final float TUNE_RIM_THICK = 0.01F;
    private static final float TUNE_RIM_NOISE_FREQ = 10.0F;
    private static final float TUNE_RIM_SPEED = 86.5F;
    private static final float TUNE_RIM_NOISE = 2.12F;
    private static final float TUNE_EMERGE_CARVE = 0.45F;
    private static final float TUNE_MID_CLEAR = 1.0F;
    private static final float TUNE_AIR_BRIGHT = 65.0F;
    private static final float TUNE_AIR_DIA = 0.43F;
    private static final float TUNE_AIR_THICK = 0.204F;
    private static final float TUNE_AIR_LEN = 0.3563F;
    private static final float TUNE_AIR_NOISE = 1.2F;
    private static final float TUNE_AIR_NOISE_FREQ = 8.0F;
    private static final float TUNE_AIR_SPEED = 25.5F;
    private static final float TUNE_AIR_DECAY = 1.9F;
    private static final float TUNE_AIR_OFFSET = -0.2812F;
    private static final float TUNE_AIR_TAIL = 0.9F;
    private static final float TUNE_AIR_FADE_IN = 0.35F;
    private static final float TUNE_FLOW_DECAY = 2.65F;
    private static final float TUNE_TEX_CONTRAST = 1.9F;
    private static final float TUNE_STREAK_LEN = 2.05F;
    private static final float TUNE_STREAK_WIDTH = 0.85F;
    private static final float TUNE_FLOW_TAIL = 0.67F;
    private static final float TUNE_EDGE_NOISE = 8.0F;
    private static final float TUNE_EDGE_NOISE_FREQ = 0.0F;
    private static final float TUNE_OPACITY = 1.5F;
    private static final float TUNE_CELL_COUNT = 31.0F;
    private static final float TUNE_CELL_START = 0.11F;
    private static final float TUNE_CELL_SPACING = 0.08F;
    private static final float TUNE_CELL_DIA = 0.94F;
    private static final float TUNE_RING_BRIGHT = 5.25F;
    private static final float TUNE_RING_WIDTH = 0.02016129F;
    private static final float TUNE_RING_DECAY = 2.25F;
    private static final float TUNE_RING_TAIL = 1.0F;
    private static final float TUNE_RING_NOISE = 0.7F;
    private static final float TUNE_RING_NOISE_FREQ = 59.0F;
    private static final float TUNE_WAKE_BRIGHT = 3.75F;
    private static final float TUNE_WAKE_DECAY = 3.2F;
    private static final float TUNE_WAKE_LEN = 0.26F;
    private static final float TUNE_WAKE_WIDTH = 0.31F;
    private static final float TUNE_WAKE_DIA = 1.14F;
    private static final float TUNE_WAKE_TAIL = 1.0F;
    private static final float TUNE_WAKE_NOISE = 0.8F;
    private static final float TUNE_WAKE_NOISE_FREQ = 0.0F;
    private static final float TUNE_NOZZLE_DISC = 5.4F;
    private static final float TUNE_NOZZLE_SIZE = 3.9F;
    private static final float TUNE_MAGENTA = 2.35F;
    private static final float TUNE_MAGENTA_RADIUS = 0.63F;
    private static final float TUNE_SHELL_W = 0.17F;
    private static final float TUNE_RING_AX = 0.3F;
    private static final float TUNE_RING_RAD = 0.47F;
    private static final float TUNE_WAKE_AX = 10.3F;
    private static final float TUNE_EXPOSURE = 0.35F;
    static boolean remoteOverdrivePalette;

    private PlumeRenderer() {}

    static void putVec4(float[] buf, int offset, float x, float y, float z, float w) {
        buf[offset] = x;
        buf[offset + 1] = y;
        buf[offset + 2] = z;
        buf[offset + 3] = w;
    }

    private static void putColor(float[] buf, int offset, Vector3f c) {
        buf[offset] = c.x;
        buf[offset + 1] = c.y;
        buf[offset + 2] = c.z;
        buf[offset + 3] = 0.0F;
    }

    private static Vector3f hexColor(String hex) {
        try {
            int rgb = Integer.parseInt(hex.substring(1), 16);
            return new Vector3f((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F);
        } catch (RuntimeException error) {
            LOG.trace("invalid hex color, using white: {}", error.toString());
            return new Vector3f(1.0F, 1.0F, 1.0F);
        }
    }

    static void drawPlume(
            Vec3 camPos,
            Vec3 origin,
            Vec3 axis,
            Vec3 right,
            Vec3 up,
            Vector3f camForward,
            Vector3f camUp,
            Vector3f camRight,
            double time,
            Vec3 bodyA,
            Vec3 bodyB,
            Vec3 legA,
            Vec3 legB,
            double throttle) {
        double length = 3.0938000679016113 * (0.38 + 0.62 * throttle) * EffectOffsets.length("afterburner");
        drawPlume(
                camPos,
                origin,
                axis,
                right,
                up,
                camForward,
                camUp,
                camRight,
                time,
                bodyA,
                bodyB,
                legA,
                legB,
                length,
                throttle);
    }

    /** The same plume at a worn pack's nozzle, at its own length. Origin and axes are relative to the camera. */
    static void drawNozzleFlame(
            Vec3 origin,
            Vec3 axis,
            Vec3 right,
            Vec3 up,
            double time,
            double length,
            double strength,
            @Nullable GpuTextureView sceneDepth) {
        Minecraft mc = Minecraft.getInstance();
        MachRender.CameraBasis basis = MachRender.stageCameraBasis(mc);
        passDepthView = sceneDepth;
        PilotDepth.bodyDepthScreenW = Math.max(1, mc.getWindow().getWidth());
        PilotDepth.bodyDepthScreenH = Math.max(1, mc.getWindow().getHeight());
        try {
            drawPlume(
                    Vec3.ZERO,
                    origin,
                    axis,
                    right,
                    up,
                    basis.forward(),
                    basis.up(),
                    basis.right(),
                    time,
                    Vec3.ZERO,
                    Vec3.ZERO,
                    Vec3.ZERO,
                    Vec3.ZERO,
                    length,
                    strength);
        } finally {
            passDepthView = null;
        }
    }

    private static void drawPlume(
            Vec3 camPos,
            Vec3 origin,
            Vec3 axis,
            Vec3 right,
            Vec3 up,
            Vector3f camForward,
            Vector3f camUp,
            Vector3f camRight,
            double time,
            Vec3 bodyA,
            Vec3 bodyB,
            Vec3 legA,
            Vec3 legB,
            double length,
            double throttle) {
        if (EffectOffsets.visible("afterburner") || EffectEditMode.isEditing("afterburner")) {
            double nozzleRadius = 0.28125 * EffectOffsets.scale("afterburner");
            double radiusMouth = nozzleRadius;
            double radiusTip = nozzleRadius * 0.16640044748783112;
            double rnLimit = 1.0 + Math.max(0.0, 0.05);
            rnLimit = Math.max(rnLimit, 2.3499999940395355);
            rnLimit = Math.max(rnLimit, 2.200199980545044);
            rnLimit = Math.max(rnLimit, 1.2799999713897705);
            rnLimit = Math.max(rnLimit, 1.0439999990165234);
            rnLimit = Math.max(rnLimit, Math.max(1.1700000286102294, 0.6695000074605145));
            double radiusMax = Math.max(radiusMouth, radiusTip) * rnLimit + 0.3;
            float intensity = (float) (Math.pow(throttle, 1.35)
                    * (0.9 + 0.1 * Math.sin(time * 0.35))
                    * (1.0 + 0.2 * AfterburnerFx.smoothStep(0.55, 1.0, throttle)));
            Minecraft mc = Minecraft.getInstance();
            MachRender.CameraBasis basis = MachRender.cameraBasis(camForward, camUp, camRight, mc);
            float[] ubo = new float[200];
            FabricClientBridge.lastProjectionMatrix().get(ubo, 0);
            putVec4(ubo, 16, (float) camPos.x, (float) camPos.y, (float) camPos.z, basis.tanHalfFov());
            putVec4(ubo, 20, basis.right().x, basis.right().y, basis.right().z, basis.aspect());
            putVec4(
                    ubo,
                    24,
                    basis.up().x,
                    basis.up().y,
                    basis.up().z,
                    Math.max(1, mc.getWindow().getHeight()));
            putVec4(ubo, 28, basis.forward().x, basis.forward().y, basis.forward().z, 40.0F);
            putVec4(
                    ubo,
                    32,
                    PilotDepth.bodyDepthScreenW,
                    PilotDepth.bodyDepthScreenH,
                    passDepthView != null ? 1.0F : 0.0F,
                    0.0F);
            putVec4(ubo, 36, (float) bodyA.x, (float) bodyA.y, (float) bodyA.z, (float) length);
            putVec4(ubo, 40, (float) bodyB.x, (float) bodyB.y, (float) bodyB.z, (float) radiusMax);
            putVec4(ubo, 44, (float) legA.x, (float) legA.y, (float) legA.z, (float) throttle);
            putVec4(ubo, 48, (float) legB.x, (float) legB.y, (float) legB.z, intensity);
            putVec4(ubo, 52, (float) origin.x, (float) origin.y, (float) origin.z, (float) (time * 0.05));
            putVec4(ubo, 56, (float) axis.x, (float) axis.y, (float) axis.z, 0.0F);
            putVec4(ubo, 60, (float) right.x, (float) right.y, (float) right.z, 0.0F);
            putVec4(ubo, 64, (float) up.x, (float) up.y, (float) up.z, 0.0F);
            putVec4(ubo, 68, (float) radiusMouth, (float) radiusTip, 1.0F, 5.0F);
            putVec4(ubo, 72, 10.0F, 2.25F, 40.0F, 1.0F);
            putVec4(ubo, 76, -0.67F, 1.32F, 13.5F, 0.25F);
            putVec4(ubo, 80, 0.0F, 0.0F, 0.05F, 0.35F);
            putVec4(ubo, 84, 0.2F, 0.05F, 0.95F, 0.4F);
            putVec4(ubo, 88, 17.5F, 46.0F, 0.48F, 2.65F);
            putVec4(ubo, 92, 1.9F, 2.05F, 0.85F, 0.67F);
            putVec4(ubo, 96, 8.0F, 0.0F, 1.5F, -0.0625F);
            putVec4(ubo, 100, 31.0F, 0.11F, 0.08F, 0.94F);
            putVec4(ubo, 104, 5.25F, 0.02016129F, 2.25F, 1.0F);
            putVec4(ubo, 108, 0.7F, 59.0F, 3.75F, 3.2F);
            putVec4(ubo, 112, 0.26F, 0.31F, 1.14F, 1.0F);
            putVec4(ubo, 116, 0.8F, 0.0F, 5.4F, 3.9F);
            putVec4(ubo, 120, 2.35F, 0.63F, 1.28F, 0.0F);
            putVec4(ubo, 124, 0.17F, 0.3F, 0.47F, 10.3F);
            putVec4(ubo, 128, 0.35F, 1.0F, 1.0F, 1.0F);
            putVec4(ubo, 132, 1.0F, 1.0F, 0.0F, 0.0F);
            putVec4(ubo, 136, 0.02F, 0.16F, 0.5F, 1.07F);
            float shakeScale = (float) (0.3 + 0.7 * throttle);
            putVec4(ubo, 140, 2.2F, 0.0094F * shakeScale, 60.0F, 0.19F * shakeScale);
            putVec4(ubo, 144, 0.0F, 0.9F, 2.12F, 0.0F);
            putVec4(ubo, 148, 1.17F, 0.01F, 10.0F, 86.5F);
            putVec4(ubo, 152, 0.45F, 1.0F, 0.0F, 0.0F);
            putVec4(ubo, 156, 65.0F, 0.43F, 0.204F, 0.3563F);
            putVec4(ubo, 160, 1.2F, 8.0F, 25.5F, 1.9F);
            putVec4(ubo, 164, 0.9F, 1.0F, -0.2812F, 0.35F);
            if (remoteOverdrivePalette) {
                putColor(ubo, 168, hexColor("#ffd8a8"));
                putColor(ubo, 172, hexColor("#ff7a33"));
                putColor(ubo, 176, hexColor("#fff8e8"));
                putColor(ubo, 180, hexColor("#ff4d1a"));
                putColor(ubo, 184, hexColor("#fff2d0"));
                putColor(ubo, 188, hexColor("#ff9a4d"));
                putColor(ubo, 192, hexColor("#ff5522"));
                putColor(ubo, 196, hexColor("#ffb070"));
            } else {
                putColor(ubo, 168, hexColor("#ffb8b8"));
                putColor(ubo, 172, hexColor("#80aaff"));
                putColor(ubo, 176, hexColor("#ffffff"));
                putColor(ubo, 180, hexColor("#ff8b4d"));
                putColor(ubo, 184, hexColor("#ffffff"));
                putColor(ubo, 188, hexColor("#99b8ff"));
                putColor(ubo, 192, hexColor("#c76bff"));
                putColor(ubo, 196, hexColor("#ff7070"));
            }

            MachRender.drawFullscreenDepthOverlay(
                    "Superflight AB Plume",
                    PLUME_PIPELINE,
                    "AbPlumeParams",
                    GpuUploads.packFloats(ubo),
                    "uDepthTex",
                    passDepthView);
        }
    }
}
