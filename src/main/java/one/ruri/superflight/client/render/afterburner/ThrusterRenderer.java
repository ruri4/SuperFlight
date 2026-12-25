package one.ruri.superflight.client.render.afterburner;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.render.effect.EffectEditMode;
import one.ruri.superflight.client.render.effect.EffectOffsets;
import one.ruri.superflight.client.render.gpu.*;
import one.ruri.superflight.fabric.client.FabricClientBridge;
import org.joml.Vector3f;

/** Renders the solid and wireframe thruster pack passes. */
public final class ThrusterRenderer {
    private static final BindGroupLayout THRUSTER_UBO = MachPipelines.uboLayout("AbThrusterParams");
    private static final BindGroupLayout THRUSTER_TEX_SAMPLER = MachPipelines.samplerLayout("uTex");
    private static final BindGroupLayout THRUSTER_DEPTH_SAMPLER = MachPipelines.samplerLayout("uDepthTex");
    private static final VertexFormat THRUSTER_FORMAT = VertexFormat.builder(0)
            .addAttribute("aPos", GpuFormat.RGB32_FLOAT)
            .addAttribute("aNormal", GpuFormat.RGB32_FLOAT)
            .addAttribute("aSmooth", GpuFormat.RGB32_FLOAT)
            .addAttribute("aUv", GpuFormat.RG32_FLOAT)
            .addAttribute("aKind", GpuFormat.R32_FLOAT)
            .build();
    private static final RenderPipeline THRUSTER_SOLID_PIPELINE = MachPipelines.create3DPipeline(
            "ab_thruster_solid",
            "core/mach_ab_thruster",
            "core/mach_ab_thruster",
            THRUSTER_FORMAT,
            PrimitiveTopology.TRIANGLES,
            null,
            MachPipelines.BLEND_TRANSLUCENT,
            false,
            THRUSTER_UBO,
            THRUSTER_TEX_SAMPLER,
            THRUSTER_DEPTH_SAMPLER);
    private static final RenderPipeline THRUSTER_WIRE_PIPELINE = MachPipelines.create3DPipeline(
            "ab_thruster_wire",
            "core/mach_ab_thruster",
            "core/mach_ab_thruster",
            THRUSTER_FORMAT,
            PrimitiveTopology.DEBUG_LINES,
            null,
            MachPipelines.BLEND_ONE_ONE,
            false,
            THRUSTER_UBO,
            THRUSTER_TEX_SAMPLER,
            THRUSTER_DEPTH_SAMPLER);
    public static double passMach;
    public static final Identifier JETPACK_TEXTURE =
            Identifier.fromNamespaceAndPath("superflight", "textures/effect/jetpack.png");
    public static Vec3 passLightDir = new Vec3(0.35, 0.8, 0.5);
    public static Vec3 passSkyDir = new Vec3(0.0, 1.0, 0.0);

    private ThrusterRenderer() {}

    static float worldLight(Minecraft mc, LocalPlayer player) {
        if (mc.level != null && player != null) {
            BlockPos pos = player.blockPosition();
            DimensionType type = mc.level.dimensionType();
            int block = mc.level.getBrightness(LightLayer.BLOCK, pos);
            int sky = mc.level.getBrightness(LightLayer.SKY, pos);
            float skyBrightness = Math.clamp(1.0F - mc.level.getSkyDarken() / 11.0F, 0.2F, 1.0F);
            float skyTerm = Lightmap.getBrightness(type, sky)
                    * (skyBrightness * 0.95F + 0.05F)
                    * (0.65F * skyBrightness + 0.35F);
            float blockTerm = Lightmap.getBrightness(type, block) * 1.35F;
            return Math.max(0.0F, Math.min(1.0F, (blockTerm + skyTerm) / 1.15F));
        } else {
            return 1.0F;
        }
    }

    public static void drawThruster(
            Vec3 camPos,
            Vec3 origin,
            Vec3 axis,
            Vec3 right,
            Vec3 up,
            Vector3f camForward,
            Vector3f camUp,
            Vector3f camRight,
            double time,
            float worldLight,
            Vec3 bodyA,
            Vec3 bodyB,
            Vec3 legA,
            Vec3 legB) {
        if (EffectOffsets.visible("thruster") || EffectEditMode.isEditing("thruster")) {
            Minecraft mc = Minecraft.getInstance();
            MachRender.CameraBasis basis = MachRender.cameraBasis(camForward, camUp, camRight, mc);
            float[] ubo = new float[80];
            FabricClientBridge.lastProjectionMatrix().get(ubo, 0);
            PlumeRenderer.putVec4(
                    ubo, 16, (float) camPos.x, (float) camPos.y, (float) camPos.z, (float) AfterburnerFx.thrusterScale);
            PlumeRenderer.putVec4(ubo, 20, basis.right().x, basis.right().y, basis.right().z, (float) passMach);
            PlumeRenderer.putVec4(ubo, 24, basis.up().x, basis.up().y, basis.up().z, (float) AfterburnerFx.reveal);
            PlumeRenderer.putVec4(
                    ubo, 28, basis.forward().x, basis.forward().y, basis.forward().z, (float) (time * 0.05));
            PlumeRenderer.putVec4(ubo, 32, (float) origin.x, (float) origin.y, (float) origin.z, worldLight);
            PlumeRenderer.putVec4(
                    ubo,
                    36,
                    (float) right.x,
                    (float) right.y,
                    (float) right.z,
                    ThrusterMesh.thrusterMeshTextured ? 1.0F : 0.0F);
            PlumeRenderer.putVec4(
                    ubo,
                    40,
                    (float) up.x,
                    (float) up.y,
                    (float) up.z,
                    PlumeRenderer.passDepthView != null ? 1.0F : 0.0F);
            PlumeRenderer.putVec4(ubo, 44, (float) axis.x, (float) axis.y, (float) axis.z, 0.0F);
            PlumeRenderer.putVec4(
                    ubo, 48, (float) passLightDir.x, (float) passLightDir.y, (float) passLightDir.z, 0.0F);
            PlumeRenderer.putVec4(ubo, 52, (float) passSkyDir.x, (float) passSkyDir.y, (float) passSkyDir.z, 0.0F);
            PlumeRenderer.putVec4(ubo, 56, 1.0F, 1.0F, 1.0F, 0.0F);
            PlumeRenderer.putVec4(ubo, 60, PilotDepth.bodyDepthScreenW, PilotDepth.bodyDepthScreenH, 0.0F, 0.0F);
            PlumeRenderer.putVec4(ubo, 64, (float) bodyA.x, (float) bodyA.y, (float) bodyA.z, 0.0F);
            PlumeRenderer.putVec4(ubo, 68, (float) bodyB.x, (float) bodyB.y, (float) bodyB.z, 0.0F);
            PlumeRenderer.putVec4(ubo, 72, (float) legA.x, (float) legA.y, (float) legA.z, 0.0F);
            PlumeRenderer.putVec4(ubo, 76, (float) legB.x, (float) legB.y, (float) legB.z, 0.0F);

            ThrusterMesh.sortThrusterTriangles(
                    camPos, camForward, origin, axis, right, up, AfterburnerFx.thrusterScale);
            TextureHandle jetpackTex = mc.getTextureManager().getTexture(JETPACK_TEXTURE);
            GpuTextureView depthView =
                    PlumeRenderer.passDepthView != null ? PlumeRenderer.passDepthView : MachRender.dummyTextureView();

            if (AfterburnerFx.reveal < 0.999
                    && ThrusterMesh.thrusterWireVerts > 0
                    && ThrusterMesh.thrusterWireCpu != null) {
                ubo[47] = 1.0F;
                GpuBufferSlice wireUbo = GpuUploads.uploadUniform(GpuUploads.packFloats(ubo));
                GpuBufferSlice wireVbo = GpuUploads.uploadVertexFloats(
                        ThrusterMesh.thrusterWireCpu, ThrusterMesh.thrusterWireVerts * 12);
                try (RenderPass pass = MachRender.openMainColorPass("Superflight AB Thruster Wire")) {
                    pass.setPipeline(RenderSystem.getCompiledPipeline(THRUSTER_WIRE_PIPELINE, pass.activeSubpass()));
                    pass.setUniform("AbThrusterParams", wireUbo);
                    pass.setUniform("uTex", jetpackTex.textureView(), MachRender.nearestClampSampler());
                    pass.setUniform("uDepthTex", depthView, MachRender.nearestClampSampler());
                    pass.setVertexBuffer(0, wireVbo);
                    pass.draw(ThrusterMesh.thrusterWireVerts, 1, 0, 0);
                }
            }

            if (ThrusterMesh.thrusterSolidVerts > 0 && ThrusterMesh.thrusterSortedCpu != null) {
                ubo[47] = 0.0F;
                GpuBufferSlice solidUbo = GpuUploads.uploadUniform(GpuUploads.packFloats(ubo));
                GpuBufferSlice solidVbo = GpuUploads.uploadVertexFloats(
                        ThrusterMesh.thrusterSortedCpu, ThrusterMesh.thrusterSolidVerts * 12);
                try (RenderPass pass = MachRender.openMainColorPass("Superflight AB Thruster Solid")) {
                    pass.setPipeline(RenderSystem.getCompiledPipeline(THRUSTER_SOLID_PIPELINE, pass.activeSubpass()));
                    pass.setUniform("AbThrusterParams", solidUbo);
                    pass.setUniform("uTex", jetpackTex.textureView(), MachRender.nearestClampSampler());
                    pass.setUniform("uDepthTex", depthView, MachRender.nearestClampSampler());
                    pass.setVertexBuffer(0, solidVbo);
                    pass.draw(ThrusterMesh.thrusterSolidVerts, 1, 0, 0);
                }
            }
        }
    }
}
