package one.ruri.superflight.client.flight.attitude;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.flight.FlightTuning;
import one.ruri.superflight.client.flight.boost.*;
import one.ruri.superflight.client.flight.elytra.ElytraFlightControl;
import one.ruri.superflight.client.flight.route.Autopilot;
import one.ruri.superflight.client.flight.survival.FuelGauge;
import one.ruri.superflight.client.world.skip.ChunkSkip;
import one.ruri.superflight.client.world.skip.LandingFlare;
import one.ruri.superflight.engine.flight.StickFlight;
import one.ruri.superflight.engine.flight.Vector;
import org.joml.Vector3f;

/** Advances flight thrust and player movement with teleport guard tracking. */
final class FlightMotion {
    static double lastGuardX = 0.0 / 0.0;
    private static double lastGuardY;
    private static double lastGuardZ;

    private FlightMotion() {}

    static void applyThrust(LocalPlayer player) {
        Vector3f forward = FlightAttitude.ATTITUDE
                .transform(new Vector3f(0.0F, 0.0F, 1.0F))
                .normalize();
        Vec3 motion = player.getDeltaMovement();
        StickFlight.Step step = StickFlight.advance(
                FlightTuning.vector(motion),
                new Vector(forward.x, forward.y, forward.z),
                FlightTuning.airframe(),
                engine(),
                new StickFlight.Controls(
                        CoastDrag.isBraking(), DabrBoost.coastDelayActive(), DownshiftCeiling.downshiftEnvelope()),
                FlightTuning.handling(),
                FlightTuning.surroundings(player));
        FlightProbes.probeVIn = motion.length();
        FlightProbes.probeThrust = step.thrust();
        if (step.stopped()) {
            ElytraFlightControl.stopGlideBilateral(player);
            ElytraFlightControl.requestHover();
            player.setDeltaMovement(Vec3.ZERO);
            return;
        }

        if (step.powered()) {
            DabrBoost.noteThrottleHeld();
        }

        move(player, FlightTuning.vec3(step.velocity()));
    }

    private static StickFlight.Engine engine() {
        int stage = DabrBoost.getStage();
        return new StickFlight.Engine(
                stage,
                Throttle.value(),
                !FuelGauge.empty() && Throttle.engaged(),
                stage == 3 && Stage3Sequence.getState() == 1,
                DabrBoost.isOverdriveBurning(),
                StageSpeeds.overdriveAccelPerTick(),
                StageSpeeds.stage3Cap());
    }

    private static void move(LocalPlayer player, Vec3 steered) {
        Vec3 velocity = steered;
        boolean skipCollision;
        if (!(skipCollision = ChunkSkip.shouldSkipCollision(player))) {
            velocity = LandingFlare.soften(player, velocity);
        }

        velocity = Autopilot.apply(player, velocity);
        player.noPhysics = skipCollision;
        FlightProbes.probeVOut = velocity.length();
        player.setDeltaMovement(velocity);
        player.move(MoverType.SELF, velocity);
        double gx = player.getX();
        double gy = player.getY();
        double gz = player.getZ();
        double step;
        if (!Double.isNaN(lastGuardX)
                && (step = Math.sqrt((gx - lastGuardX) * (gx - lastGuardX)
                                + (gy - lastGuardY) * (gy - lastGuardY)
                                + (gz - lastGuardZ) * (gz - lastGuardZ)))
                        > Math.max(6.0, velocity.length() * 3.0 + 2.0)) {
            player.xo = gx;
            player.yo = gy;
            player.zo = gz;
        }

        lastGuardX = gx;
        lastGuardY = gy;
        lastGuardZ = gz;
        if (player.onGround()) {
            ElytraFlightControl.stopGlideBilateral(player);
        }
    }
}
