package one.ruri.superflight.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import one.ruri.superflight.survival.player.PlayerDataStore;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerDataPersistenceMixin {
    private static final String SUPERFLIGHT_DATA = "SuperflightPersistent";

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void superflight$savePersistentData(ValueOutput output, CallbackInfo ci) {
        CompoundTag data = PlayerDataStore.get((Player) (Object) this);
        if (!data.isEmpty()) {
            output.store(SUPERFLIGHT_DATA, CompoundTag.CODEC, data.copy());
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void superflight$loadPersistentData(ValueInput input, CallbackInfo ci) {
        input.read(SUPERFLIGHT_DATA, CompoundTag.CODEC)
                .ifPresent(tag -> PlayerDataStore.set((Player) (Object) this, tag.copy()));
    }
}
