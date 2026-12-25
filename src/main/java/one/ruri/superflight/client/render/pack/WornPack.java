package one.ruri.superflight.client.render.pack;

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
import one.ruri.superflight.client.flight.attitude.RealisticFlight;
import one.ruri.superflight.client.flight.attitude.YsmModelPose;
import one.ruri.superflight.client.flight.elytra.ElytraPhysics;
import one.ruri.superflight.client.flight.state.FlightState;
import one.ruri.superflight.client.render.PresenceTimer;
import one.ruri.superflight.client.render.afterburner.*;
import one.ruri.superflight.client.render.effect.EffectEditMode;
import one.ruri.superflight.client.render.effect.EffectOffsets;
import one.ruri.superflight.client.render.model.HoverPose;
import one.ruri.superflight.client.render.remote.RemotePilots;
import one.ruri.superflight.item.MachDriveItem;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

/** The drive unit on a player's back: builds itself for take-off, engines out while hovering, spread at speed, gone after landing. */
public final class WornPack {
    private static final float HOVER_GIMBAL = 0.6F;
    private static final float IDLE_GLOW = 0.4F;
    private static final float FAST_REVEAL_STEP = 0.2F;
    private static final long DRAWN_NANOS = 250_000_000L;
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

            boolean wasBuilding = motion.presence.building();
            motion.tick(signal);
            // The boost deploy plays its own servo sound, and replaced player models never show this pack.
            if (player == mc.player
                    && motion.presence.building()
                    && !wasBuilding
                    && signal.reveal <= 0.02F
                    && !YsmModelPose.isYsmModelHandled()) {
                ThrusterSounds.playBuildSound();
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
        return motion != null && motion.presence.visible();
    }

    /** False for bodies whose renderer skips vanilla layers, which still need the free-floating pack. */
    public static boolean drew(int entityId) {
        Motion motion = MOTIONS.get(entityId);
        return motion != null && motion.drawn && System.nanoTime() - motion.drawnAt < DRAWN_NANOS;
    }

    /** Draws the pack on the torso. The pose stack is at the model root and the model already holds this frame's pose. */
    public static void submit(
            PoseStack poseStack,
            SubmitNodeCollector collector,
            HumanoidModel<?> model,
            AvatarRenderState state,
            int light) {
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
        float presence = motion.presence.at(partial);
        if (presence <= 0.0F) {
            return;
        }

        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0.0F);
        float age = state.ageInTicks;
        WornPackMesh.Look look = motion.look(partial, presence, state.bodyRot, age);
        boolean building = presence < 1.0F;
        RenderType solid = building
                ? RenderTypes.entityCutoutDissolve(ThrusterRenderer.JETPACK_TEXTURE, DISSOLVE_MASK)
                : RenderTypes.entityCutout(ThrusterRenderer.JETPACK_TEXTURE);
        poseStack.pushPose();
        model.body.translateAndRotate(poseStack);
        collector.submitCustomGeometry(
                poseStack, solid, (pose, out) -> parts.writeSolid(pose, out, look, light, overlay));
        if (building || look.flame().visible() || look.rings().visible()) {
            WornPackGlow.capture(collector, parts, poseStack.last(), look, age);
        }

        poseStack.popPose();
    }

    private static @Nullable WornPackMesh loadMesh() {
        if (mesh == null) {
            float[] vertices = ThrusterMesh.packMesh();
            float[] edges = ThrusterMesh.packEdges();
            mesh = vertices == null || edges == null ? null : WornPackMesh.split(vertices, edges);
        }

        return mesh;
    }

    /** True while the local player hovers, flies under power or has the engines out. Needs a player in the world. */
    public static boolean localActive() {
        return localSignal(Minecraft.getInstance().player).active;
    }

    private static Signal localSignal(AbstractClientPlayer player) {
        float reveal = AfterburnerFx.revealStrength();
        boolean hovering = FlightState.current().hovering();
        // Flight can be allowed without the item, so an active pack shows either way.
        WornPackJet.Drive drive = localDrive();
        boolean active = hovering || drive.inOverdrive() || drive.powered() || reveal > 0.02F;
        boolean shown = AfterburnerFx.jetpackVisualsEnabled() && (active || MachDriveItem.isWorn(player));
        return new Signal(shown, active, hovering, reveal, drive);
    }

    private static WornPackJet.Drive localDrive() {
        FlightState flight = FlightState.current();
        LocalPlayer player = Minecraft.getInstance().player;
        boolean flying = player.isFallFlying() || RealisticFlight.isRealisticFlying(player);
        boolean powered =
                flying && ElytraPhysics.wearingUnit(player) && !flight.tank().empty();
        float throttle = flight.speedHold().locked() ? 1.0F : (float) flight.throttle();
        float climb = (float) player.getDeltaMovement().y;
        return new WornPackJet.Drive(
                powered, flight.stage(), throttle, AfterburnerFx.plumeStrength(), climb, localOverdrive());
    }

    private static float localOverdrive() {
        FlightState flight = FlightState.current();
        return switch (flight.overdrive().phase()) {
            case FlightState.Overdrive.CHARGING ->
                1.0F - (float) flight.overdrive().countdownTicksLeft() / FlightState.Overdrive.COUNTDOWN_TICKS;
            case FlightState.Overdrive.BURNING -> 1.0F;
            default -> WornPackJet.Drive.NO_OVERDRIVE;
        };
    }

    private static Signal remoteSignal(AbstractClientPlayer player) {
        RemotePilots.RemotePack remote = RemotePilots.remotePack(player);
        if (remote == null) {
            return new Signal(MachDriveItem.isWorn(player), false, false, 0.0F, WornPackJet.Drive.IDLE);
        }

        boolean hovering = RemotePilots.isRemoteHovering(player);
        boolean active =
                hovering || remote.drive().inOverdrive() || remote.drive().powered() || remote.reveal() > 0.02F;
        boolean shown = remote.enabled() && (active || MachDriveItem.isWorn(player));
        return new Signal(shown, active, hovering, remote.reveal(), remote.drive());
    }

    private static @Nullable Motion motionOf(Entity entity) {
        Motion motion = MOTIONS.get(entity.getId());
        return motion != null && motion.entity == entity ? motion : null;
    }

    private WornPack() {}

    private record Signal(boolean shown, boolean active, boolean hovering, float reveal, WornPackJet.Drive drive) {}

    private static final class Motion {
        private final Entity entity;
        private final WornPackSpring hover = new WornPackSpring();
        private final WornPackSpring cruise = new WornPackSpring();
        private final WornPackSpring deploy = new WornPackSpring();
        private final WornPackJet jet = new WornPackJet();
        private final WornPackRings rings = new WornPackRings();
        private final PresenceTimer presence = new PresenceTimer();
        private float lastReveal;
        private boolean spread;
        private boolean fast;
        private boolean drawn;
        private long drawnAt;

        private Motion(Entity entity) {
            this.entity = entity;
        }

        private void tick(Signal signal) {
            this.presence.tick(this.entity, signal.active);
            float step = signal.reveal - this.lastReveal;
            this.lastReveal = signal.reveal;
            // The reveal ramp only tells which way to swing, the springs do the moving.
            if (signal.drive.inOverdrive() || signal.reveal >= 0.999F || step > 1.0E-4F) {
                this.spread = true;
            } else if (signal.reveal <= 0.02F || step < -1.0E-4F) {
                this.spread = false;
            }

            this.fast = this.spread && (this.fast || step > FAST_REVEAL_STEP);
            this.hover.tick(signal.hovering, false);
            this.cruise.tick(signal.drive.powered(), false);
            this.deploy.tick(this.spread, this.fast);
            this.jet.tick(signal.hovering, signal.drive);
            this.rings.tick(signal.drive.overdrive());
        }

        private WornPackMesh.Look look(float partial, float presence, float bodyYaw, float age) {
            float out = this.hover.at(partial);
            float half = this.cruise.at(partial);
            float wide = this.deploy.at(partial);
            WornPackMesh.Shape shape = WornPackMesh.Shape.FOLDED
                    .blend(WornPackMesh.Shape.HOVER, out)
                    .blend(WornPackMesh.Shape.CRUISE, half)
                    .blend(WornPackMesh.Shape.FLIGHT, wide);
            float powered = Math.clamp(Math.max(half, wide), 0.0F, 1.0F);
            float hovering = Math.clamp(out, 0.0F, 1.0F) * (1.0F - powered);
            float awake = Math.clamp(Math.max(out, powered), 0.0F, 1.0F);
            WornPackJet.Flame flame = this.jet.at(partial, age).dimmed(WornPackWire.smooth(0.4F, 0.9F, presence));
            return new WornPackMesh.Look(
                    shape,
                    this.gimbal(bodyYaw, hovering),
                    Mth.lerp(awake, IDLE_GLOW, 1.0F),
                    presence,
                    this.rings.at(partial),
                    flame);
        }

        /** Turns the engines back against the body lean so the exhaust stays close to straight down. */
        private Quaternionf gimbal(float bodyYaw, float hovering) {
            Quaternionf lean = HoverPose.lean(this.entity, bodyYaw);
            Quaternionf counter = new Quaternionf(-lean.x, -lean.z, lean.y, lean.w);
            return new Quaternionf().slerp(counter, HOVER_GIMBAL * hovering);
        }
    }
}
