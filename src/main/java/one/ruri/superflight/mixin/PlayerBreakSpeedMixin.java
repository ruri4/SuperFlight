package one.ruri.superflight.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import one.ruri.superflight.client.flight.HoverMining;
import one.ruri.superflight.survival.HoverMiningServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public class PlayerBreakSpeedMixin {
    @Inject(method = "getDestroySpeed", at = @At("RETURN"), cancellable = true)
    private void superflight$breakSpeed(BlockState state, CallbackInfoReturnable<Float> cir) {
        Player player = (Player) (Object) this;
        float original = cir.getReturnValue();
        float updated = player.level().isClientSide() ? HoverMining.adjustBreakSpeed(player, original)
                                                      : HoverMiningServer.adjustBreakSpeed(player, original);
        if (updated != original) {
            cir.setReturnValue(updated);
        }
    }
}
