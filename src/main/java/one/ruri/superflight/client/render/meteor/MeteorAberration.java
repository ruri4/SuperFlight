package one.ruri.superflight.client.render.meteor;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import one.ruri.superflight.client.render.effect.EffectClock;
import one.ruri.superflight.client.render.gpu.*;

/** Owns the fullscreen aberration post pipeline and draws the aberration pass. */
final class MeteorAberration {
    private static final String ABERRATION_UBO = "AberrationParams";
    private static final BindGroupLayout ABERRATION_LAYOUT = BindGroupLayout.builder()
            .withUniform(ABERRATION_UBO, UniformType.UNIFORM_BUFFER)
            .build();
    private static final RenderPipeline ABERRATION_PIPELINE = MachPipelines.createFullscreenPostPipeline(
            "aberration", "post/mach_aberration", ABERRATION_LAYOUT, MachPipelines.BLEND_OPAQUE);

    private MeteorAberration() {}

    static void drawAberration(Minecraft mc) {
        float amount = MeteorShape.aberration();
        if (amount <= 0.0F || RawMeteorRenderer.fxRamp <= 0.02F) {
            return;
        }

        GpuTextureView copy = SceneCopies.copyMainColor();
        if (copy == null) {
            return;
        }

        float[] u = new float[8];
        u[0] = amount * RawMeteorRenderer.fxRamp;
        u[1] = MeteorShape.grain() * RawMeteorRenderer.fxRamp;
        u[2] = (float) (EffectClock.nanos() & 65535L) / 65535.0F;
        u[4] = (float) copy.getWidth(0);
        u[5] = (float) copy.getHeight(0);
        MachRender.drawFullscreenPost(
                "Superflight Aberration", ABERRATION_PIPELINE, ABERRATION_UBO, GpuUploads.packFloats(u), copy);
    }
}
