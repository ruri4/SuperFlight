package one.ruri.superflight.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import one.ruri.superflight.client.flight.attitude.FlightFeel;
import one.ruri.superflight.client.flight.attitude.RenderAttitude;
import one.ruri.superflight.client.render.model.SelfModelPoseBlend;
import one.ruri.superflight.client.world.XaeroTrackedFeed;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererFrameMixin {
    @Inject(method = "extract", at = @At("HEAD"))
    private void superflight$framePre(DeltaTracker deltaTracker, boolean advanceGameTime, CallbackInfo ci) {
        FlightFeel.onRenderFramePre(deltaTracker);
        RenderAttitude.onRenderFramePre(deltaTracker);
        XaeroTrackedFeed.onRenderFramePre(deltaTracker);
    }

    @Inject(method = "extract", at = @At("RETURN"))
    private void superflight$framePost(CallbackInfo ci) {
        SelfModelPoseBlend.onRenderFramePost(Minecraft.getInstance().getDeltaTracker());
    }
}
