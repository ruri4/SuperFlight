package one.ruri.superflight.client.render.pack;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.render.afterburner.PlumeRenderer;
import one.ruri.superflight.client.render.effect.EffectOffsets;
import one.ruri.superflight.client.render.gpu.*;
import one.ruri.superflight.fabric.client.FabricClientBridge;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Draws the light of worn packs over the finished frame, where shader packs cannot restyle it. */
public final class WornPackGlow {
    private static final int MAX_FLAMES = 16;
    private static final float FLAME_RANGE = 128.0F;
    private static final float MAX_STRENGTH = 1.4F;
    /** The plume fades out well before its end. */
    private static final float LENGTH_STRETCH = 1.35F;

    private static final int UBO_FLOATS = 36;
    private static final VertexFormat FORMAT = VertexFormat.builder(0)
            .addAttribute("aPos", GpuFormat.RGB32_FLOAT)
            .addAttribute("aColor", GpuFormat.RGBA32_FLOAT)
            .build();
    private static final BindGroupLayout UBO_LAYOUT = MachPipelines.uboLayout("PackGlowParams");
    private static final BindGroupLayout DEPTH_LAYOUT = MachPipelines.samplerLayout("uDepthTex");
    private static final RenderPipeline PIPELINE = MachPipelines.create3DPipeline(
            "pack_glow",
            "core/mach_pack_glow",
            "core/mach_pack_glow",
            FORMAT,
            PrimitiveTopology.TRIANGLES,
            null,
            MachPipelines.BLEND_ONE_ONE,
            false,
            UBO_LAYOUT,
            DEPTH_LAYOUT);
    private static final List<Capture> CAPTURES = new ArrayList<>();
    private static final GlowQuads QUADS = new GlowQuads();
    private static @Nullable SubmitNodeCollector levelCollector;

    static void capture(
            SubmitNodeCollector collector, WornPackMesh parts, PoseStack.Pose pose, WornPackMesh.Look look, float age) {
        CAPTURES.add(new Capture(collector, parts, WornPackMesh.torsoMatrix(pose), look, age));
    }

    /** Names the collector whose packs are drawn this frame. */
    public static void drawOnly(SubmitNodeCollector level) {
        levelCollector = level;
    }

    public static void onRenderAfterLevel(LevelRenderFrame frame) {
        Minecraft mc = Minecraft.getInstance();
        // Shadow maps and inventory previews submit players in unrelated poses, shadow maps as late as the main pass.
        CAPTURES.removeIf(capture -> capture.collector != levelCollector);
        if (CAPTURES.isEmpty() || mc.level == null) {
            CAPTURES.clear();
            return;
        }

        GpuTextureView sceneDepth = SceneCopies.copyMainDepth();
        drawQuads(mc, sceneDepth);
        drawFlames(mc.level.getGameTime() + frame.partialTick().getGameTimeDeltaPartialTick(false), sceneDepth);
        CAPTURES.clear();
    }

    private static void drawQuads(Minecraft mc, @Nullable GpuTextureView sceneDepth) {
        QUADS.clear();
        for (Capture capture : CAPTURES) {
            capture.parts.writeWire(capture.torso, QUADS, capture.look, capture.age);
            capture.parts.writeHalo(capture.torso, QUADS, capture.look);
        }

        if (QUADS.floats() == 0) {
            return;
        }

        float[] params = new float[UBO_FLOATS];
        FabricClientBridge.lastProjectionMatrix().get(params, 0);
        FabricClientBridge.lastViewRotationMatrix().get(params, 16);
        params[32] = Math.max(1, mc.getWindow().getWidth());
        params[33] = Math.max(1, mc.getWindow().getHeight());
        params[34] = sceneDepth != null ? 1.0F : 0.0F;
        GpuBufferSlice ubo = GpuUploads.uploadUniform(GpuUploads.packFloats(params));
        GpuBufferSlice vertices = GpuUploads.uploadVertexFloats(QUADS.data(), QUADS.floats());
        GpuTextureView depth = sceneDepth != null ? sceneDepth : MachRender.dummyTextureView();
        try (RenderPass pass = MachRender.openMainColorPass("Superflight Pack Glow")) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE, pass.activeSubpass()));
            pass.setUniform("PackGlowParams", ubo);
            pass.setUniform("uDepthTex", depth, MachRender.nearestClampSampler());
            pass.setVertexBuffer(0, vertices);
            pass.draw(QUADS.floats() / GlowQuads.VERTEX_FLOATS, 1, 0, 0);
        }
    }

    private static void drawFlames(double time, @Nullable GpuTextureView sceneDepth) {
        int drawn = 0;
        for (Capture capture : CAPTURES) {
            boolean near = capture.torso.getTranslation(new Vector3f()).length() < FLAME_RANGE;
            if (near && capture.look.flame().visible() && drawn < MAX_FLAMES) {
                drawFlame(capture, -1, time, sceneDepth);
                drawFlame(capture, 1, time, sceneDepth);
                drawn += 2;
            }
        }
    }

    private static void drawFlame(Capture capture, int side, double time, @Nullable GpuTextureView sceneDepth) {
        Matrix4f nozzle = WornPackMesh.nozzle(capture.torso, capture.look, side);
        WornPackJet.Flame flame = capture.look.flame();
        Vector3f origin = nozzle.getTranslation(new Vector3f());
        Vector3f axis = nozzle.transformDirection(new Vector3f(0.0F, 0.0F, 1.0F));
        double length = flame.length() * LENGTH_STRETCH * axis.length() * EffectOffsets.length("afterburner");
        PlumeRenderer.drawNozzleFlame(
                new Vec3(origin.x, origin.y, origin.z),
                unit(axis),
                unit(nozzle.transformDirection(new Vector3f(1.0F, 0.0F, 0.0F))),
                unit(nozzle.transformDirection(new Vector3f(0.0F, 1.0F, 0.0F))),
                time,
                length,
                Math.min(flame.strength(), MAX_STRENGTH),
                sceneDepth);
    }

    private static Vec3 unit(Vector3f direction) {
        return new Vec3(direction.x, direction.y, direction.z).normalize();
    }

    private WornPackGlow() {}

    /** One pack as it was posed this frame, relative to the camera. */
    private record Capture(
            SubmitNodeCollector collector, WornPackMesh parts, Matrix4f torso, WornPackMesh.Look look, float age) {}
}
