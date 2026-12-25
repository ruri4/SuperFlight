package one.ruri.superflight.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import one.ruri.superflight.client.flight.attitude.RealisticFlight;
import one.ruri.superflight.client.flight.attitude.YsmModelPose;
import one.ruri.superflight.client.render.model.HoverPose;
import one.ruri.superflight.client.render.model.SelfModelPoseBlend;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class PlayerModelPoseMixin {
    private static final float FLIGHT_HEAD_PITCH = -0.7853982F;
    private static final float DEG_TO_RAD = 0.017453292F;

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void superflight$rigidFlightPose(HumanoidRenderState state, CallbackInfo ci) {
        LivingEntity entity = null;
        if (state instanceof AvatarRenderState avatarState) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && mc.level.getEntity(avatarState.id) instanceof LivingEntity le) {
                entity = le;
            }
        }
        if (entity == null) {
            return;
        }

        float limbSwing = state.walkAnimationPos;
        float limbSwingAmount = state.walkAnimationSpeed;
        float headPitch = state.xRot;
        if (YsmModelPose.isYsmModelHandled() && RealisticFlight.isRealisticFlying(entity)) {
            HumanoidModelAccessor accessor = (HumanoidModelAccessor) this;
            flatten(accessor.superflight$rightArm());
            flatten(accessor.superflight$leftArm());
            flatten(accessor.superflight$rightLeg());
            flatten(accessor.superflight$leftLeg());
        } else if (!YsmModelPose.isYsmModelHandled() && entity == Minecraft.getInstance().player) {
            float progress = Math.clamp(SelfModelPoseBlend.poseBlendProgress(), 0.0F, 1.0F);
            if (!(progress <= 0.002F)) {
                HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
                HumanoidModelAccessor accessor = (HumanoidModelAccessor) this;
                ModelPart rightArm = accessor.superflight$rightArm();
                ModelPart leftArm = accessor.superflight$leftArm();
                ModelPart rightLeg = accessor.superflight$rightLeg();
                ModelPart leftLeg = accessor.superflight$leftLeg();
                float normalHeadPitch = headPitch * 0.017453292F;
                model.getHead().xRot = Mth.lerp(progress, normalHeadPitch, -0.7853982F);
                float swing = limbSwingAmount * (1.0F - progress);
                rightArm.xRot = Mth.cos(limbSwing * 0.6662F + 3.1415927F) * 2.0F * swing * 0.5F;
                leftArm.xRot = Mth.cos(limbSwing * 0.6662F) * 2.0F * swing * 0.5F;
                rightLeg.xRot = Mth.cos(limbSwing * 0.6662F) * 1.4F * swing;
                leftLeg.xRot = Mth.cos(limbSwing * 0.6662F + 3.1415927F) * 1.4F * swing;
            }
        }

        HoverPose.poseLimbs(entity, state, (HumanoidModel<?>) (Object) this);
    }

    private static void flatten(ModelPart part) {
        part.xRot = 0.0F;
        part.yRot = 0.0F;
        part.zRot = 0.0F;
    }
}
