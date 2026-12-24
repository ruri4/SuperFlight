package one.ruri.superflight.client.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.UniformType;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Shared RenderPearl pipeline builders, bind group layouts, and blend states.
 */
public final class MachPipelines {
    public static final String HUD_PARAMS_UNIFORM = "HudParams";
    public static final BindGroupLayout HUD_PARAMS_LAYOUT = BindGroupLayout.builder()
            .withUniform(HUD_PARAMS_UNIFORM, UniformType.UNIFORM_BUFFER)
            .build();
    public static final ColorTargetState BLEND_TRANSLUCENT = new ColorTargetState(BlendFunction.TRANSLUCENT);
    public static final ColorTargetState BLEND_ADDITIVE = new ColorTargetState(BlendFunction.LIGHTNING);
    public static final ColorTargetState BLEND_ONE_ONE = new ColorTargetState(BlendFunction.ADDITIVE);
    public static final ColorTargetState BLEND_OPAQUE = ColorTargetState.DEFAULT;

    private MachPipelines() {}

    public static BindGroupLayout uboLayout(String name) {
        return BindGroupLayout.builder()
                .withUniform(name, UniformType.UNIFORM_BUFFER)
                .build();
    }

    public static BindGroupLayout samplerLayout(String name) {
        return BindGroupLayout.builder()
                .withUniform(name, UniformType.COMBINED_IMAGE_SAMPLER)
                .build();
    }

    public static GuiPipeline createHudPipeline(String name, String shaderPath, boolean textured, boolean additive) {
        Identifier shaderId = Identifier.fromNamespaceAndPath("superflight", shaderPath);
        return GuiPipeline.of(() -> {
            RenderPipeline.Builder b = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath("superflight", "pipeline/" + name))
                    .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                    .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                    .withBindGroupLayout(HUD_PARAMS_LAYOUT)
                    .withVertexShader(shaderId)
                    .withFragmentShader(shaderId)
                    .withColorTargetState(additive ? BLEND_ADDITIVE : BLEND_TRANSLUCENT)
                    .withPrimitiveTopology(PrimitiveTopology.QUADS)
                    .withCull(false);
            if (textured) {
                b.withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR);
            } else {
                b.withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR);
            }
            return b.build();
        });
    }

    public static RenderPipeline createFullscreenPostPipeline(
            String name, String fragShaderPath, BindGroupLayout uboLayout, @Nullable ColorTargetState colorTarget) {
        return RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath("superflight", "pipeline/" + name))
                .withVertexShader(Identifier.withDefaultNamespace("core/screentriangle"))
                .withFragmentShader(Identifier.fromNamespaceAndPath("superflight", fragShaderPath))
                .withBindGroupLayout(BindGroupLayouts.IN_SAMPLER)
                .withBindGroupLayout(uboLayout)
                .withColorTargetState(colorTarget != null ? colorTarget : BLEND_OPAQUE)
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                .withCull(false)
                .build();
    }

    public static RenderPipeline createFullscreenOverlayPipeline(
            String name, String fragShaderPath, BindGroupLayout uboLayout, ColorTargetState colorTarget) {
        return RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath("superflight", "pipeline/" + name))
                .withVertexShader(Identifier.withDefaultNamespace("core/screentriangle"))
                .withFragmentShader(Identifier.fromNamespaceAndPath("superflight", fragShaderPath))
                .withBindGroupLayout(uboLayout)
                .withColorTargetState(colorTarget)
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                .withCull(false)
                .build();
    }

    public static RenderPipeline createFullscreenDepthOverlayPipeline(
            String name,
            String fragShaderPath,
            BindGroupLayout uboLayout,
            BindGroupLayout depthSamplerLayout,
            ColorTargetState colorTarget) {
        return RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath("superflight", "pipeline/" + name))
                .withVertexShader(Identifier.withDefaultNamespace("core/screentriangle"))
                .withFragmentShader(Identifier.fromNamespaceAndPath("superflight", fragShaderPath))
                .withBindGroupLayout(uboLayout)
                .withBindGroupLayout(depthSamplerLayout)
                .withColorTargetState(colorTarget)
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                .withCull(false)
                .build();
    }

    public static RenderPipeline create3DPipeline(
            String name,
            String vertPath,
            String fragPath,
            VertexFormat format,
            PrimitiveTopology topology,
            @Nullable DepthStencilState depthState,
            ColorTargetState colorTarget,
            boolean cull,
            BindGroupLayout... layouts) {
        RenderPipeline.Builder b = RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath("superflight", "pipeline/" + name))
                .withVertexShader(Identifier.fromNamespaceAndPath("superflight", vertPath))
                .withFragmentShader(Identifier.fromNamespaceAndPath("superflight", fragPath))
                .withVertexBinding(0, format)
                .withColorTargetState(colorTarget)
                .withPrimitiveTopology(topology)
                .withCull(cull);
        if (depthState != null) {
            b.withDepthStencilState(depthState);
        }
        for (BindGroupLayout layout : layouts) {
            b.withBindGroupLayout(layout);
        }
        return b.build();
    }
}
