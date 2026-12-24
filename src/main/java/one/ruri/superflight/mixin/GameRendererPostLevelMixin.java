package one.ruri.superflight.mixin;

import net.minecraft.client.renderer.GameRenderer;
import one.ruri.superflight.client.render.ContrailRenderer;
import one.ruri.superflight.fabric.client.FabricClientBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererPostLevelMixin {
    @Inject(
            method = "renderLevel",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/renderer/LevelRenderer;render(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;ZLnet/"
                                            + "minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Z)V",
                            shift = Shift.AFTER))
    private void superflight$flushDeferredAfterLevel(CallbackInfo ci) {
        FabricClientBridge.flushDeferredAfterLevel();
    }

    @Inject(method = "renderLevel", at = @At("TAIL"))
    private void superflight$captureHandDepth(CallbackInfo ci) {
        ContrailRenderer.captureHandDepthForFrame();
    }
}
