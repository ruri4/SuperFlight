package one.ruri.superflight.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import one.ruri.superflight.client.flight.DabrBoost;
import one.ruri.superflight.client.flight.ElytraPhysics;
import one.ruri.superflight.client.flight.FuelGauge;
import one.ruri.superflight.client.flight.RealisticFlight;
import one.ruri.superflight.client.flight.SpeedLock;
import one.ruri.superflight.client.flight.Stage3Sequence;
import one.ruri.superflight.client.flight.Throttle;
import one.ruri.superflight.item.MachDriveItem;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

/** The drive unit on a player's back: builds itself for take-off, engines out while hovering, spread at speed, gone after landing. */
public final class WornPack {
    private static final float HOVER_GIMBAL = 0.6F;
    private static final float IDLE_GLOW = 0.4F;
    private static final float FAST_REVEAL_STEP = 0.2F;
    private static final long DRAWN_NANOS = 250_000_000L;
    private static final int HIDE_DELAY_TICKS = 40;
    private static final float BUILD_STEP = 0.1F;
    private static final Identifier DISSOLVE_MASK =
        Identifier.fromNamespaceAndPath("superflight", "textures/effect/jetpack_dissolve.png");
    private static final Map<Integer, Motion> MOTIONS = new HashMap<>();
    private static @Nullable WornPackMesh mesh;

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            clear();
            return;
        }

        for (AbstractClientPlayer player : mc.level.players()) {
            Signal signal = player == mc.player ? localSignal(player) : remoteSignal(player);
            if (!signal.shown) {
                MOTIONS.remove(player.getId());
                continue;
            }

            Motion motion = motionOf(player);
            if (motion == null) {
                motion = new Motion(player);
                MOTIONS.put(player.getId(), motion);
            }

            boolean wasBuilding = motion.building;
            motion.tick(signal);
            // The boost deploy plays its own servo sound, and replaced player models never show this pack.
            if (player == mc.player && motion.building && !wasBuilding && signal.reveal <= 0.02F && !RealisticFlight.isYsmModelHandled()) {
                AfterburnerFx.playBuildSound();
            }
        }

        MOTIONS.values().removeIf(motion -> motion.entity.isRemoved());
    }

    public static void clear() {
        MOTIONS.clear();
    }

    /** True while any part of the pack is on the player's back, including while it builds or fades. */
    public static boolean visible(Entity entity) {
        Motion motion = motionOf(entity);
        return motion != null && (motion.presence > 0.0F || motion.presenceBefore > 0.0F);
    }

    /** False for bodies whose renderer skips vanilla layers, which still need the free-floating pack. */
    public static boolean drew(int entityId) {
        Motion motion = MOTIONS.get(entityId);
        return motion != null && motion.drawn && System.nanoTime() - motion.drawnAt < DRAWN_NANOS;
    }

    /** Draws the pack on the torso. The pose stack is at the model root and the model already holds this frame's pose. */
    public static void submit(
        PoseStack poseStack, SubmitNodeCollector collector, HumanoidModel<?> model, AvatarRenderState state, int light) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(state.id) instanceof AbstractClientPlayer player)) {
            return;
        }

        Motion motion = motionOf(player);
        WornPackMesh parts = loadMesh();
        if (motion == null || parts == null) {
            return;
        }

        motion.drawn = true;
        motion.drawnAt = System.nanoTime();
        if (!EffectOffsets.visible("thruster") && !EffectEditMode.isEditing("thruster")) {
            return;
        }

        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float presence = motion.presenceAt(partial);
        if (presence <= 0.0F) {
            return;
        }

        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0.0F);
        float age = state.ageInTicks;
        WornPackMesh.Look look = motion.look(partial, presence, state.bodyRot, age);
        boolean building = presence < 1.0F;
        RenderType solid = building
            ? RenderTypes.entityCutoutDissolve(AfterburnerFx.JETPACK_TEXTURE, DISSOLVE_MASK)
            : RenderTypes.entityCutout(AfterburnerFx.JETPACK_TEXTURE);
        poseStack.pushPose();
        model.body.translateAndRotate(poseStack);
        collector.submitCustomGeometry(poseStack, solid, (pose, out) -> parts.writeSolid(pose, out, look, light, overlay));
        if (building) {
            collector.submitCustomGeometry(
                poseStack, WornPackJet.RENDER_TYPE, (pose, out) -> parts.writeWire(pose, out, look, age));
        }

        if (look.flame().visible()) {
            collector.submitCustomGeometry(poseStack, WornPackJet.RENDER_TYPE, (pose, out) -> parts.writeFlames(pose, out, look));
        }

        poseStack.popPose();
    }

    private static @Nullable WornPackMesh loadMesh() {
        if (mesh == null) {
            float[] vertices = AfterburnerFx.packMesh();
            float[] edges = AfterburnerFx.packEdges();
            mesh = vertices == null || edges == null ? null : WornPackMesh.split(vertices, edges);
        }

        return mesh;
    }

    private static Signal localSignal(AbstractClientPlayer player) {
        float reveal = AfterburnerFx.revealStrength();
        boolean overdrive = Stage3Sequence.getState() != 0;
        boolean hovering = ElytraPhysics.isHovering(Minecraft.getInstance().player);
        // Flight can be allowed without the item, so an active pack shows either way.
        WornPackJet.Drive drive = localDrive();
        boolean active = hovering || overdrive || drive.powered() || reveal > 0.02F;
        boolean shown = AfterburnerFx.jetpackVisualsEnabled() && (active || MachDriveItem.isWorn(player));
        return new Signal(shown, active, hovering, overdrive, reveal, drive);
    }

    private static WornPackJet.Drive localDrive() {
        LocalPlayer player = Minecraft.getInstance().player;
        boolean flying = player.isFallFlying() || RealisticFlight.isRealisticFlying(player);
        boolean powered = flying && ElytraPhysics.wearingUnit(player) && !FuelGauge.empty();
        float throttle = SpeedLock.isLocked() ? 1.0F : (float) Throttle.value();
        float climb = (float) player.getDeltaMovement().y;
        return new WornPackJet.Drive(powered, DabrBoost.getStage(), throttle, AfterburnerFx.plumeStrength(), climb);
    }

    private static Signal remoteSignal(AbstractClientPlayer player) {
        ContrailRenderer.RemotePack remote = ContrailRenderer.remotePack(player);
        if (remote == null) {
            return new Signal(MachDriveItem.isWorn(player), false, false, false, 0.0F, WornPackJet.Drive.IDLE);
        }

        boolean hovering = ContrailRenderer.isRemoteHovering(player);
        boolean active = hovering || remote.overdrive() || remote.drive().powered() || remote.reveal() > 0.02F;
        boolean shown = remote.enabled() && (active || MachDriveItem.isWorn(player));
        return new Signal(shown, active, hovering, remote.overdrive(), remote.reveal(), remote.drive());
    }

    private static @Nullable Motion motionOf(Entity entity) {
        Motion motion = MOTIONS.get(entity.getId());
        return motion != null && motion.entity == entity ? motion : null;
    }

    private WornPack() {}

    private record Signal(boolean shown, boolean active, boolean hovering, boolean overdrive, float reveal, WornPackJet.Drive drive) {}

    private static final class Motion {
        private final Entity entity;
        private final Spring hover = new Spring();
        private final Spring cruise = new Spring();
        private final Spring deploy = new Spring();
        private final WornPackJet jet = new WornPackJet();
        private float lastReveal;
        private float presence;
        private float presenceBefore;
        private int groundedTicks = HIDE_DELAY_TICKS;
        private boolean building;
        private boolean spread;
        private boolean fast;
        private boolean drawn;
        private long drawnAt;

        private Motion(Entity entity) {
            this.entity = entity;
        }

        private void tick(Signal signal) {
            this.tickPresence(signal.active);
            float step = signal.reveal - this.lastReveal;
            this.lastReveal = signal.reveal;
            // The reveal ramp only tells which way to swing, the springs do the moving.
            if (signal.overdrive || signal.reveal >= 0.999F || step > 1.0E-4F) {
                this.spread = true;
            } else if (signal.reveal <= 0.02F || step < -1.0E-4F) {
                this.spread = false;
            }

            this.fast = this.spread && (this.fast || step > FAST_REVEAL_STEP);
            this.hover.tick(signal.hovering, false);
            this.cruise.tick(signal.drive.powered(), false);
            this.deploy.tick(this.spread, this.fast);
            this.jet.tick(signal.hovering, signal.drive);
        }

        /** Airborne without power keeps whatever is there, so a normal jump shows nothing and a cut engine does not vanish mid-air. */
        private void tickPresence(boolean active) {
            if (active) {
                this.groundedTicks = 0;
            } else if (this.entity.onGround() || this.entity.isInWater() || this.entity.isPassenger()) {
                this.groundedTicks = Math.min(this.groundedTicks + 1, HIDE_DELAY_TICKS);
            }

            this.building = this.groundedTicks < HIDE_DELAY_TICKS;
            float step = this.building ? BUILD_STEP : -BUILD_STEP;
            this.presenceBefore = this.presence;
            this.presence = Math.clamp(this.presence + step, 0.0F, 1.0F);
        }

        private float presenceAt(float partial) {
            return Mth.lerp(partial, this.presenceBefore, this.presence);
        }

        private WornPackMesh.Look look(float partial, float presence, float bodyYaw, float age) {
            float out = this.hover.at(partial);
            float half = this.cruise.at(partial);
            float wide = this.deploy.at(partial);
            WornPackMesh.Shape shape = WornPackMesh.Shape.FOLDED.blend(WornPackMesh.Shape.HOVER, out)
                                           .blend(WornPackMesh.Shape.CRUISE, half)
                                           .blend(WornPackMesh.Shape.FLIGHT, wide);
            float powered = Math.clamp(Math.max(half, wide), 0.0F, 1.0F);
            float hovering = Math.clamp(out, 0.0F, 1.0F) * (1.0F - powered);
            float awake = Math.clamp(Math.max(out, powered), 0.0F, 1.0F);
            WornPackJet.Flame flame = this.jet.at(partial, age).dimmed(WornPackWire.smooth(0.4F, 0.9F, presence));
            return new WornPackMesh.Look(
                shape, this.gimbal(bodyYaw, hovering), Mth.lerp(awake, IDLE_GLOW, 1.0F), presence, flame);
        }

        /** Turns the engines back against the body lean so the exhaust stays close to straight down. */
        private Quaternionf gimbal(float bodyYaw, float hovering) {
            Quaternionf lean = HoverPose.lean(this.entity, bodyYaw);
            Quaternionf counter = new Quaternionf(-lean.x, -lean.z, lean.y, lean.w);
            return new Quaternionf().slerp(counter, HOVER_GIMBAL * hovering);
        }
    }

    /** A swing that lands with a small overshoot. */
    private static final class Spring {
        private float value;
        private float before;
        private float speed;

        private void tick(boolean out, boolean fast) {
            float pull = fast ? 0.6F : 0.25F;
            float damping = fast ? 0.45F : 0.58F;
            this.before = this.value;
            this.speed = (this.speed + pull * ((out ? 1.0F : 0.0F) - this.value)) * damping;
            this.value += this.speed;
        }

        private float at(float partial) {
            return Mth.lerp(partial, this.before, this.value);
        }
    }
}
