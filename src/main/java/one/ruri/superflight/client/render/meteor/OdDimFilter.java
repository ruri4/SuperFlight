package one.ruri.superflight.client.render.meteor;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.render.gpu.*;
import org.slf4j.Logger;

public final class OdDimFilter {
    private static final Logger LOG = ModLog.forClass(OdDimFilter.class);
    private static final BindGroupLayout UBO_LAYOUT = MachPipelines.uboLayout("OdDimParams");
    private static final RenderPipeline PIPELINE = MachPipelines.createFullscreenPostPipeline(
            "od_dim", "post/mach_od_dim", UBO_LAYOUT, MachPipelines.BLEND_OPAQUE);
    private static boolean failed;

    public static float brightnessScale(Minecraft mc) {
        if (mc != null && mc.level != null && mc.player != null) {
            Level level = mc.level;
            Vec3 eye = mc.player.getEyePosition();
            BlockPos pos = BlockPos.containing(eye.x, eye.y, eye.z);
            int raw = level.getMaxLocalRawBrightness(pos);
            float light = Math.max(0.0F, Math.min(1.0F, raw / 15.0F));
            float k = Math.max(0.0F, Math.min(1.0F, (light - 0.15F) / 0.7F));
            k = k * k * (3.0F - 2.0F * k);
            return 0.3F + 0.7F * k;
        } else {
            return 1.0F;
        }
    }

    public static void render(Minecraft mc, float amount) {
        if (amount <= 0.004F || mc == null || mc.level == null) {
            return;
        }
        GpuTextureView sceneCopy = SceneCopies.copyMainColor();
        if (sceneCopy == null) {
            return;
        }
        int width = sceneCopy.getWidth(0);
        int height = sceneCopy.getHeight(0);
        if (width <= 0 || height <= 0) {
            return;
        }
        byte[] ubo = GpuUploads.packFloats(
                Math.max(0.0F, Math.min(1.0F, amount)), (float) width / Math.max(1, height), 0.0F, 0.0F);
        try {
            MachRender.drawFullscreenPost("Superflight OdDim", PIPELINE, "OdDimParams", ubo, sceneCopy);
        } catch (Throwable error) {
            // Render failures must not abort frame rendering, and failed skips later passes.
            if (!failed) {
                failed = true;
                LOG.warn("dim overlay render failed", error);
            }
        }
    }

    private OdDimFilter() {}
}
