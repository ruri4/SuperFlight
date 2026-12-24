package one.ruri.superflight.mixin;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(HumanoidModel.class)
public interface HumanoidModelAccessor {
    @Accessor("rightArm")
    ModelPart superflight$rightArm();

    @Accessor("leftArm")
    ModelPart superflight$leftArm();

    @Accessor("rightLeg")
    ModelPart superflight$rightLeg();

    @Accessor("leftLeg")
    ModelPart superflight$leftLeg();
}
