package one.ruri.superflight.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import one.ruri.superflight.client.flight.attitude.RealisticFlight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public class FirstPersonHandHider {
    @Inject(method = "submitHandsWithItems", at = @At("HEAD"), cancellable = true)
    private void superflight$beforeHand(
            float partialTicks,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            PlayerRenderState playerState,
            FirstPersonHandsAndItemsRenderState state,
            CallbackInfo ci) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && RealisticFlight.isRealisticFlying(player)) {
            if (RealisticFlight.isHandHidden()) {
                ci.cancel();
            } else {
                state.xBob = state.viewXRot;
                state.yBob = state.viewYRot;
                player.xBob = player.getXRot();
                player.xBobO = player.xBob;
                player.yBob = player.getYRot();
                player.yBobO = player.yBob;
            }
        }
    }
}
