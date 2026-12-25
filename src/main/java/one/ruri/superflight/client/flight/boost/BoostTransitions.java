package one.ruri.superflight.client.flight.boost;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.api.SuperflightApi;
import one.ruri.superflight.client.flight.FlightTuning;
import one.ruri.superflight.client.flight.elytra.ElytraFlightControl;
import one.ruri.superflight.client.flight.elytra.ElytraPhysics;
import one.ruri.superflight.client.flight.route.BorderDash;
import one.ruri.superflight.client.flight.state.FlightEvents;
import one.ruri.superflight.client.flight.state.FlightListener;
import one.ruri.superflight.client.flight.survival.FuelGauge;
import one.ruri.superflight.client.flight.survival.SurvivalGate;
import one.ruri.superflight.config.client.CountdownSettings;
import one.ruri.superflight.config.client.Stage3Settings;
import org.slf4j.Logger;

/** Stage transitions, cooldowns, and overdrive lifecycle for {@link DabrBoost}. */
public final class BoostTransitions {
    private static final Logger LOG = ModLog.forClass(BoostTransitions.class);
    static int stage3TicksLeft;
    static int cooldownTicks;

    private BoostTransitions() {}

    public static int getCooldownTicks() {
        return cooldownTicks;
    }

    static void onDownshiftPressed(LocalPlayer player) {
        if (player == null || player.isPassenger() || player.getVehicle() != null) {
            return;
        }

        if (!ElytraPhysics.wearingUnit(player) || !player.isFallFlying()) {
            return;
        }

        if (DabrBoost.stage <= 0) {
            LOG.debug("downshift ignored - already in cruise");
            return;
        }

        if (SpeedLock.isLocked()) {
            SpeedLock.reset();
        }

        double currentSpeed = player.getDeltaMovement().length();
        DabrBoost.lastBoostPressMs = 0L;
        FlightEvents.announce(FlightListener::stageLowered);
        if (DabrBoost.stage == 3) {
            BorderDash.finish("overdrive downshifted", false);
            Stage3Sequence.stop();
            DabrBoost.stage = 2;
            stage3TicksLeft = 0;
            cooldownTicks = configuredCancelCooldown();
            FlightEvents.announce(FlightListener::overdriveCancelled);
            double target = StageSpeeds.effectiveStageLimit(2);
            LOG.debug(
                    "downshifted from OVERDRIVE to MAX (speed {} -> ceiling {})",
                    String.format("%.2f", currentSpeed),
                    String.format("%.2f", target));
        } else if (DabrBoost.stage == 2) {
            DabrBoost.stage = 1;
            double target = StageSpeeds.effectiveStageLimit(1);
            DownshiftCeiling.beginDownshiftEnvelope(currentSpeed, target);
            LOG.debug(
                    "downshifted from MAX to PUSH (speed {} -> ceiling {})",
                    String.format("%.2f", currentSpeed),
                    String.format("%.2f", target));
        } else {
            DabrBoost.stage = 0;
            double target = StageSpeeds.effectiveStageLimit(0);
            DownshiftCeiling.beginDownshiftEnvelope(currentSpeed, target);
            FlightEvents.announce(FlightListener::boostEnded);
            LOG.debug(
                    "downshifted from PUSH to CRUISE (speed {} -> ceiling {})",
                    String.format("%.2f", currentSpeed),
                    String.format("%.2f", target));
        }
    }

    static void enter(int newStage, LocalPlayer player) {
        int apiCap = SuperflightApi.externalTierCap(player);
        if (apiCap < 0 || newStage <= apiCap) {
            enter(newStage, player, false);
        }
    }

    private static void enter(int newStage, LocalPlayer player, boolean silent) {
        if (!FuelGauge.canEngage()) {
            LOG.debug("boost unavailable - not enough fuel ({}%)", String.format("%.1f", FuelGauge.percent()));
        } else if (!SurvivalGate.stageAllowed(newStage)) {
            LOG.debug("stage {} blocked by survival licence", newStage);
        } else {
            int previousStage = DabrBoost.stage;
            DabrBoost.stage = newStage;
            DownshiftCeiling.clearDownshiftEnvelope();
            if (!silent && newStage == 2 && previousStage == 1) {
                DabrBoost.supersonicBoostPending = true;
            }

            stage3TicksLeft = newStage == 3 ? stage3Duration() : 0;
            double speed = player.getDeltaMovement().length();
            // OVERDRIVE kicks after its countdown, in kickStage3.
            double target =
                    silent || newStage == 3 ? speed : FlightTuning.airframe().kickSpeed(newStage, speed);
            if (target > speed) {
                push(player, target - speed);
            }

            if (newStage != 3) {
                double postSpeed = player.getDeltaMovement().length();
                double gearLimit = StageSpeeds.effectiveStageLimit(newStage);
                if (postSpeed > gearLimit + 1.0E-4) {
                    DownshiftCeiling.beginDownshiftEnvelope(postSpeed, gearLimit);
                }
            }

            if (silent) {
                FlightEvents.announce(FlightListener::stageLowered);
            } else {
                if (newStage != 3) {
                    DabrBoost.ignitePulseTicks = 15;
                }

                FlightEvents.announce(listener -> listener.stageEntered(newStage));
                if (newStage == 3) {
                    BorderDash.arm(player);
                    Stage3Sequence.begin();
                }
            }

            LOG.debug("overdrive stage {}{} (speed {} -> {}, ceiling {})", new Object[] {
                newStage,
                silent ? " (silent hand over)" : "",
                String.format("%.2f", speed),
                String.format("%.2f", target),
                String.format("%.1f", StageSpeeds.stageMax(newStage))
            });
        }
    }

    static void kickStage3() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null && DabrBoost.stage == 3) {
            double speed = player.getDeltaMovement().length();
            double target = FlightTuning.airframe().kickSpeed(DabrBoost.STAGE3, speed);
            if (target > speed) {
                push(player, target - speed);
            }

            DabrBoost.ignitePulseTicks = 15;
            LOG.debug("stage 3 kick: {} -> {}", String.format("%.2f", speed), String.format("%.2f", target));
            BorderDash.begin(player, stage3TicksLeft);
        }
    }

    static void cancelStage3(LocalPlayer player) {
        if (DabrBoost.stage == 3) {
            LOG.debug(
                    "stage 3 cancelled by the pilot at {}/t",
                    String.format("%.2f", player.getDeltaMovement().length()));
            BorderDash.finish("overdrive cancelled", false);
            DabrBoost.stage = 2;
            stage3TicksLeft = 0;
            Stage3Sequence.stop();
            cooldownTicks = configuredCancelCooldown();
            FlightEvents.announce(FlightListener::overdriveCancelled);
        }
    }

    static void revertToStage2() {
        DabrBoost.stage = 2;
        cooldownTicks = configuredCooldown();
        stage3TicksLeft = 0;
        Stage3Sequence.burnOut();
        LocalPlayer burnedOut = Minecraft.getInstance().player;
        BorderDash.finish("overdrive burned out", false);
        LOG.debug(
                "stage 3 burned out at speed {} - back to stage 2, ceiling {}",
                burnedOut == null
                        ? "?"
                        : String.format("%.2f", burnedOut.getDeltaMovement().length()),
                String.format("%.2f", StageSpeeds.stageMax(2)));
    }

    private static int configuredCooldown() {
        return Math.max(0, CountdownSettings.STAGE3_COOLDOWN.get());
    }

    private static int configuredCancelCooldown() {
        return CountdownSettings.STAGE3_CANCEL_COOLDOWN.get();
    }

    public static int stage3TicksLeftNow() {
        return stage3TicksLeft;
    }

    public static int stage3WindowTicks() {
        return stage3Duration();
    }

    private static int stage3Duration() {
        return Stage3Settings.STAGE3_DURATION.get();
    }

    static void dropToLicenceStage(LocalPlayer player) {
        if (SurvivalGate.offline()) {
            leave("core offline");
            ElytraFlightControl.endFlight(player, "core offline");
        } else {
            int allowed = SurvivalGate.maxAllowedStage();
            if (allowed >= 1) {
                if (DabrBoost.stage > allowed) {
                    enter(allowed, player, true);
                    LOG.debug("flight clamped to stage {} by survival licence", allowed);
                }
            } else if (SurvivalGate.canCruise()) {
                leave("survival licence");
            } else {
                leave("survival licence");
                ElytraFlightControl.stopGlideBilateral(player);
                ElytraFlightControl.requestHover();
                LOG.debug("licence fallback: gliding ended, back to hover");
            }
        }
    }

    static void leave(String reason) {
        int previous = DabrBoost.stage;
        if (previous == 3) {
            cooldownTicks = configuredCooldown();
        }

        DabrBoost.stage = 0;
        stage3TicksLeft = 0;
        DownshiftCeiling.clearDownshiftEnvelope();
        Stage3Sequence.stop();
        BorderDash.finish("overdrive off", false);
        LOG.debug("overdrive OFF from stage {} ({})", previous, reason);
        FlightEvents.announce(FlightListener::boostEnded);
    }

    private static void push(LocalPlayer player, double add) {
        Vec3 velocity = player.getDeltaMovement();
        double speed = velocity.length();
        Vec3 direction = speed > 0.05 ? player.getDeltaMovement().scale(1.0 / speed) : player.getLookAngle();
        player.setDeltaMovement(velocity.add(direction.scale(add)));
    }
}
