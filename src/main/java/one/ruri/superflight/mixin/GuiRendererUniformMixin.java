package one.ruri.superflight.mixin;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import java.util.*;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import one.ruri.superflight.client.render.gpu.*;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
public abstract class GuiRendererUniformMixin {
    @Shadow
    @Final
    private List<?> draws;

    @Shadow
    private StagedVertexBuffer.@Nullable Draw previousDraw;

    @Unique
    private final Map<Object, GpuBufferSlice> superflight$drawUniforms = new IdentityHashMap<>();

    @Unique
    private boolean superflight$prevHadUniform;

    @Inject(method = "addElementsToMeshes", at = @At("HEAD"))
    private void superflight$resetUniformState(CallbackInfo ci) {
        this.superflight$prevHadUniform = false;
    }

    @Inject(method = "addElementToMesh", at = @At("HEAD"))
    private void superflight$splitDrawForUniform(GuiElementRenderState elementState, CallbackInfo ci) {
        boolean hasUniform = elementState instanceof HudQuads.UniformGuiElementRenderState;
        if (hasUniform || this.superflight$prevHadUniform) {
            this.previousDraw = null;
        }
        this.superflight$prevHadUniform = hasUniform;
    }

    @Inject(method = "addElementToMesh", at = @At("TAIL"))
    private void superflight$recordDrawUniform(GuiElementRenderState elementState, CallbackInfo ci) {
        if (elementState instanceof HudQuads.UniformGuiElementRenderState uniformElement && !this.draws.isEmpty()) {
            byte[] bytes = uniformElement.superflight$uniformBytes();
            if (bytes != null && bytes.length > 0) {
                GpuBufferSlice slice = GpuUploads.uploadUniform(bytes);
                this.superflight$drawUniforms.put(this.draws.getLast(), slice);
            }
        }
    }

    @Inject(
            method = "executeDraw",
            at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/RenderPass;drawIndexed(IIIII)V"))
    private void superflight$bindHudParamsUniform(@Coerce Object draw, RenderPass renderPass, CallbackInfo ci) {
        GpuBufferSlice slice = this.superflight$drawUniforms.get(draw);
        if (slice != null) {
            renderPass.setUniform(MachPipelines.HUD_PARAMS_UNIFORM, slice);
        }
    }

    @Inject(method = "endFrame", at = @At("TAIL"))
    private void superflight$clearDrawUniforms(CallbackInfo ci) {
        this.superflight$drawUniforms.clear();
        this.superflight$prevHadUniform = false;
    }
}
