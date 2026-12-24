package one.ruri.superflight.mixin;

import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Camera.class)
public interface CameraInvoker {
    @Accessor("rotation")
    Quaternionf superflight$rotation();

    @Invoker("setPosition")
    void superflight$setPosition(Vec3 position);
}
