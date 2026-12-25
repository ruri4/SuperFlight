package one.ruri.superflight.client.render.model;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.flight.attitude.YsmModelPose;
import one.ruri.superflight.client.flight.state.FlightState;
import one.ruri.superflight.client.render.remote.RemotePilots;
import org.joml.Quaternionf;

/** Body lean and limb pose for hovering players, driven by smoothed velocity and acceleration. */
public final class HoverPose {
    private static final float MAX_LEAN_DEGREES = 35.0F;
    private static final double LEAN_PER_SPEED = 20.7;
    private static final double LEAN_PER_ACCELERATION = 130.0;
    private static final float LEAN_SMOOTHING = 0.3F;
    private static final double FULL_VERTICAL_SPEED = 1.04;
    private static final float VERTICAL_SMOOTHING = 0.25F;
    private static final float WEIGHT_STEP = 1.0F / 7.0F;
    private static final float PIVOT_HEIGHT = 0.9F;
    private static final Map<Integer, Motion> MOTIONS = new HashMap<>();

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || YsmModelPose.isYsmModelHandled()) {
            clear();
            return;
        }

        for (AbstractClientPlayer player : mc.level.players()) {
            tickPlayer(mc, player);
        }

        MOTIONS.values().removeIf(Motion::finished);
    }

    public static void clear() {
        MOTIONS.clear();
    }

    /** Rotation that tilts an upright model, applied after the model has been turned to its body yaw. */
    public static Quaternionf lean(Entity entity, float bodyYaw) {
        Motion motion = motionOf(entity);
        if (motion == null) {
            return new Quaternionf();
        }

        float partial = partialTick();
        float age = entity.tickCount + partial;
        float forward = motion.forwardLean(partial, bodyYaw) + sine(age * 0.05F);
        float right = motion.rightLean(partial, bodyYaw) + 1.5F * sine(age * 0.037F);
        float length = (float) Math.sqrt(forward * forward + right * right);
        if (length < 1.0E-3F) {
            return new Quaternionf();
        }

        float angle = (float) Math.toRadians(length * motion.weight(partial));
        return new Quaternionf().rotationAxis(angle, -forward / length, 0.0F, -right / length);
    }

    /** Height above the feet that the lean turns around. */
    public static float pivotHeight(Entity entity) {
        Motion motion = motionOf(entity);
        return motion == null ? 0.0F : PIVOT_HEIGHT * motion.weight(partialTick());
    }

    public static void poseLimbs(Entity entity, HumanoidRenderState state, HumanoidModel<?> model) {
        Motion motion = motionOf(entity);
        if (motion == null) {
            return;
        }

        float partial = partialTick();
        float weight = motion.weight(partial);
        float forward = motion.forwardLean(partial, state.bodyRot) / MAX_LEAN_DEGREES;
        float right = motion.rightLean(partial, state.bodyRot) / MAX_LEAN_DEGREES;
        float vertical = motion.vertical(partial);
        float climb = Math.max(vertical, 0.0F);
        float sink = Math.max(-vertical, 0.0F);
        poseLegs(model, state.ageInTicks, weight, forward, right, climb, sink);
        poseArms(model, state, weight, forward, right, climb, sink);
    }

    private static void poseLegs(
            HumanoidModel<?> model, float age, float weight, float forward, float right, float climb, float sink) {
        float loose = 1.0F - climb;
        float trail = 0.45F * forward;
        float sway = 0.05F * sine(age * 0.07F) * loose;
        float spread = (0.07F + 0.1F * sink) * loose;
        float drift = -0.25F * right;
        rotate(model.rightLeg, weight, trail - 0.1F * loose - 0.55F * sink + sway, spread + drift);
        rotate(model.leftLeg, weight, trail + 0.16F * loose - 0.35F * sink - sway, -spread + drift);
    }

    private static void poseArms(
            HumanoidModel<?> model,
            HumanoidRenderState state,
            float weight,
            float forward,
            float right,
            float climb,
            float sink) {
        float pitch = 0.1F + 0.4F * forward;
        float spread = 0.22F + 0.03F * sine(state.ageInTicks * 0.053F) + 0.35F * sink - 0.17F * climb;
        float drift = -0.15F * right;
        if (armFree(state, HumanoidArm.RIGHT)) {
            rotate(model.rightArm, weight, pitch, spread + drift);
        }

        if (armFree(state, HumanoidArm.LEFT)) {
            rotate(model.leftArm, weight, pitch, -spread + drift);
        }
    }

    /** Aiming, blocking and item use set absolute arm angles, which an added offset would misalign. */
    private static boolean armFree(HumanoidRenderState state, HumanoidArm arm) {
        HumanoidModel.ArmPose pose = state.getArmPose(arm);
        boolean relaxed = pose == HumanoidModel.ArmPose.EMPTY || pose == HumanoidModel.ArmPose.ITEM;
        boolean using = state.isUsingItem && state.useItemHand.asArm(state.mainArm) == arm;
        return relaxed && !using && !state.getArmPose(arm.getOpposite()).affectsOffhandPose();
    }

    private static void rotate(ModelPart part, float weight, float xRot, float zRot) {
        part.xRot += weight * xRot;
        part.zRot += weight * zRot;
    }

    private static void tickPlayer(Minecraft mc, AbstractClientPlayer player) {
        boolean local = player == mc.player;
        boolean hovering = (local ? FlightState.current().hovering() : RemotePilots.isRemoteHovering(player))
                && !player.isVisuallySwimming();
        Motion motion = motionOf(player);
        if (motion == null && !hovering) {
            return;
        }

        Vec3 velocity = local ? player.getDeltaMovement() : RemotePilots.remoteVelocity(player);
        if (motion == null) {
            motion = new Motion(player, velocity);
            MOTIONS.put(player.getId(), motion);
        }

        motion.tick(hovering, velocity);
    }

    private static Motion motionOf(Entity entity) {
        Motion motion = MOTIONS.get(entity.getId());
        return motion != null && motion.entity == entity ? motion : null;
    }

    private static float partialTick() {
        return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
    }

    private static float sine(float radians) {
        return (float) Math.sin(radians);
    }

    private HoverPose() {}

    private static final class Motion {
        private final Entity entity;
        private Vec3 velocity;
        private Vec3 lean = Vec3.ZERO;
        private Vec3 leanBefore = Vec3.ZERO;
        private float vertical;
        private float verticalBefore;
        private float weight;
        private float weightBefore;

        private Motion(Entity entity, Vec3 velocity) {
            this.entity = entity;
            this.velocity = velocity;
        }

        private void tick(boolean hovering, Vec3 next) {
            this.leanBefore = this.lean;
            this.verticalBefore = this.vertical;
            this.weightBefore = this.weight;
            Vec3 acceleration = next.subtract(this.velocity);
            this.velocity = next;
            Vec3 target = next.scale(LEAN_PER_SPEED)
                    .add(acceleration.scale(LEAN_PER_ACCELERATION))
                    .multiply(1.0, 0.0, 1.0);
            double length = target.length();
            if (length > MAX_LEAN_DEGREES) {
                target = target.scale(MAX_LEAN_DEGREES / length);
            }

            this.lean = this.lean.lerp(target, LEAN_SMOOTHING);
            float verticalTarget = (float) Math.clamp(next.y / FULL_VERTICAL_SPEED, -1.0, 1.0);
            this.vertical = Mth.lerp(VERTICAL_SMOOTHING, this.vertical, verticalTarget);
            this.weight = Mth.approach(this.weight, hovering ? 1.0F : 0.0F, WEIGHT_STEP);
        }

        private boolean finished() {
            return this.entity.isRemoved() || this.weight <= 0.0F && this.weightBefore <= 0.0F;
        }

        private float weight(float partial) {
            return Mth.lerp(partial, this.weightBefore, this.weight);
        }

        private float vertical(float partial) {
            return Mth.lerp(partial, this.verticalBefore, this.vertical);
        }

        private float forwardLean(float partial, float bodyYaw) {
            Vec3 current = this.leanBefore.lerp(this.lean, partial);
            double yaw = Math.toRadians(bodyYaw);
            return (float) (current.z * Math.cos(yaw) - current.x * Math.sin(yaw));
        }

        private float rightLean(float partial, float bodyYaw) {
            Vec3 current = this.leanBefore.lerp(this.lean, partial);
            double yaw = Math.toRadians(bodyYaw);
            return (float) (-current.x * Math.cos(yaw) - current.z * Math.sin(yaw));
        }
    }
}
