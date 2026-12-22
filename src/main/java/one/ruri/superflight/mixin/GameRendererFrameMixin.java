package one.ruri.superflight.mixin;

import one.ruri.superflight.client.flight.FlightFeel;
import one.ruri.superflight.client.flight.RealisticFlight;
import one.ruri.superflight.client.render.SelfModelFallback;
import one.ruri.superflight.client.world.XaeroTrackedFeed;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererFrameMixin {
    @Inject(method = "extract", at = @At("HEAD"))
    private void superflight$framePre(DeltaTracker deltaTracker, boolean advanceGameTime, CallbackInfo ci) {
        FlightFeel.onRenderFramePre(deltaTracker);
        RealisticFlight.onRenderFramePre(deltaTracker);
        XaeroTrackedFeed.onRenderFramePre(deltaTracker);
    }

    @Inject(method = "extract", at = @At("RETURN"))
    private void superflight$framePost(CallbackInfo ci) {
        SelfModelFallback.onRenderFramePost(Minecraft.getInstance().getDeltaTracker());
    }
}
