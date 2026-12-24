package one.ruri.superflight.client.flight;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.api.SuperflightApi;
import one.ruri.superflight.client.survival.SurvivalClientState;
import one.ruri.superflight.config.client.ChunkSkipSettings;
import one.ruri.superflight.config.client.CountdownSettings;
import one.ruri.superflight.config.client.PhysicsSettings;
import one.ruri.superflight.config.client.Stage3Settings;
import org.slf4j.Logger;

public class DabrBoost {
    private static final Logger LOG = ModLog.forClass(DabrBoost.class);
    public static final int OFF = 0;
    public static final int STAGE1 = 1;
    public static final int STAGE2 = 2;
    public static final int STAGE3 = 3;
    static volatile int stage = 0;
    private static volatile int ignitePulseTicks;
    private static final long DOUBLE_PRESS_MS = 300L;
    private static long lastBoostPressMs;
    private static long lastThrottleTick = -2305843009213693952L;
    private static int stage3TicksLeft;
    private static int cooldownTicks;
    private static boolean brakeWasDown;
    private static boolean supersonicBoostPending;
    public static final int DENY_NONE = 0;
    public static final int DENY_FUEL = 1;
    public static final int DENY_HEAT = 2;
    private static final int DENY_PULSE_TICKS = 24;
    private static int readyFlashTicks;
    private static final int COOLDOWN_TICKS = 400;
    private static final double STAGE2_FALLBACK_SPEED = 16.292499999999997;
    private static final int CANCEL_COOLDOWN_TICKS = 100;
    private static final int DEFAULT_COOLDOWN_TICKS = 1200;
    private static final double STAGE3_ARM_MACH = 4.75;

    public static boolean consumeSupersonicBoost() {
        boolean pending = supersonicBoostPending;
        supersonicBoostPending = false;
        return pending;
    }

    public static boolean hasSupersonicBoost() {
        return supersonicBoostPending;
    }

    static boolean overdriveAvailable() {
        return SurvivalGate.stageAllowed(3) && cooldownTicks <= 0 && BoostFuelGate.canAffordOverdrive();
    }

    public static boolean isActive() {
        return stage != 0;
    }

    static int getCooldownTicks() {
        return cooldownTicks;
    }

    public static int getReadyFlashTicks() {
        return readyFlashTicks;
    }

    public static boolean isOverdriveReady() {
        return cooldownTicks <= 0;
    }

    public static int getStage() {
        return stage;
    }

    static int getIgnitePulseTicks() {
        return ignitePulseTicks;
    }

    public static void onClientTick() {
        if (ignitePulseTicks > 0) {
            ignitePulseTicks--;
        }

        if (readyFlashTicks > 0) {
            readyFlashTicks--;
        }

        if (BoostFuelGate.denyPulseTicks > 0) {
            BoostFuelGate.denyPulseTicks--;
        }

        if (cooldownTicks > 0) {
            cooldownTicks--;
            if (cooldownTicks == 0) {
                readyFlashTicks = 60;
                FlightEvents.announce(FlightListener::overdriveReady);
                LOG.debug("overdrive cooldown finished");
            }
        }

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        FuelGauge.tick();
        if (player != null && player.isSpectator()) {
            if (stage != 0) {
                leave("spectator");
            }

            ElytraPhysics.clearHover();
        } else {
            if (player != null && FuelGauge.empty() && stage != 0) {
                leave("out of fuel");
            }

            boolean brakeNow = FlightBinds.throttleDown() && Throttle.atZero();
            if (brakeNow && !brakeWasDown && player != null && stage == 3) {
                cancelStage3(player);
            }

            brakeWasDown = brakeNow;
            ElytraPhysics.tickHoverState(player);
            if (BindInput.pressed(1)) {
                if (player == null || !player.isPassenger() && player.getVehicle() == null) {
                    if (!ElytraPhysics.wearingUnit(player)) {
                        LOG.debug("overdrive ignored - no Mach Drive Unit equipped");
                    } else if (player.onGround() && !player.isFallFlying()) {
                        LOG.debug("boost ignored on the ground - double jump to hover first");
                    } else if (!player.isFallFlying()) {
                        launchIntoCruise(player);
                    } else if (stage == 0) {
                        enter(1, player);
                    } else if (stage == 1) {
                        if (!SurvivalGate.supersonicAllowed()) {
                            LOG.debug("supersonic boost ignored - SUPERSONIC stage not licensed");
                        } else if (BoostFuelGate.canAffordBurst(3.0, 3.0)) {
                            enter(2, player);
                        }
                    } else if (stage == 2) {
                        double speed = player.getDeltaMovement().length();
                        double armSpeed = StageSpeeds.overdriveArmSpeed();
                        if (speed < armSpeed) {
                            LOG.debug(
                                    "overdrive needs the red band to arm (speed {} < {})",
                                    String.format("%.2f", speed),
                                    String.format("%.2f", armSpeed));
                        } else if (cooldownTicks > 0) {
                            LOG.debug("overdrive cooling down ({} ticks left)", cooldownTicks);
                        } else if (!overdriveAvailable()) {
                            LOG.debug(
                                    "overdrive not ready - fuel or heat headroom short (fuel {}, heat {} / cap {})",
                                    new Object[] {
                                        String.format("%.1f", SurvivalClientState.fuel()),
                                        String.format("%.1f", SurvivalClientState.heat()),
                                        String.format("%.0f", SurvivalClientState.cap())
                                    });
                        } else if (System.currentTimeMillis() - lastBoostPressMs <= 300L) {
                            lastBoostPressMs = 0L;
                            enter(3, player);
                        } else {
                            lastBoostPressMs = System.currentTimeMillis();
                            LOG.debug("overdrive armed - double tap the boost key to fire");
                        }
                    } else if (stage == 3) {
                        LOG.debug("overdrive is irreversible - the burn cannot be cancelled");
                    } else {
                        LOG.debug("overdrive already at max stage");
                    }
                } else {
                    LOG.debug("boost ignored while riding a seat/vehicle");
                }
            }

            if (BindInput.pressed(MachBinds.DOWNSHIFT)) {
                onDownshiftPressed(player);
            }

            DownshiftCeiling.tickDownshiftEnvelope(player);
            if (stage != 0) {
                tickActive(player);
            }

            StageSpeeds.clampAbsoluteSpeed(player);
            if (player != null && mc.level != null) {
                double ceiling = stage == 0 ? StageSpeeds.cruiseMax() : StageSpeeds.getStageCeiling(stage);
                BoostTelemetry.recordTelemetry(mc.level.getGameTime(), stage, player.getDeltaMovement(), ceiling);
            }
        }
    }

    private static void onDownshiftPressed(LocalPlayer player) {
        if (player == null || player.isPassenger() || player.getVehicle() != null) {
            return;
        }

        if (!ElytraPhysics.wearingUnit(player) || !player.isFallFlying()) {
            return;
        }

        if (stage <= 0) {
            LOG.debug("downshift ignored - already in cruise");
            return;
        }

        if (SpeedLock.isLocked()) {
            SpeedLock.reset();
        }

        double currentSpeed = player.getDeltaMovement().length();
        lastBoostPressMs = 0L;
        FlightEvents.announce(FlightListener::stageLowered);
        if (stage == 3) {
            BorderDash.finish("overdrive downshifted", false);
            Stage3Sequence.stop();
            stage = 2;
            stage3TicksLeft = 0;
            cooldownTicks = configuredCancelCooldown();
            FlightEvents.announce(FlightListener::overdriveCancelled);
            double target = StageSpeeds.effectiveStageLimit(2);
            LOG.debug(
                    "downshifted from OVERDRIVE to MAX (speed {} -> ceiling {})",
                    String.format("%.2f", currentSpeed),
                    String.format("%.2f", target));
        } else if (stage == 2) {
            stage = 1;
            double target = StageSpeeds.effectiveStageLimit(1);
            DownshiftCeiling.beginDownshiftEnvelope(currentSpeed, target);
            LOG.debug(
                    "downshifted from MAX to PUSH (speed {} -> ceiling {})",
                    String.format("%.2f", currentSpeed),
                    String.format("%.2f", target));
        } else {
            stage = 0;
            double target = StageSpeeds.effectiveStageLimit(0);
            DownshiftCeiling.beginDownshiftEnvelope(currentSpeed, target);
            FlightEvents.announce(FlightListener::boostEnded);
            LOG.debug(
                    "downshifted from PUSH to CRUISE (speed {} -> ceiling {})",
                    String.format("%.2f", currentSpeed),
                    String.format("%.2f", target));
        }
    }

    public static boolean isThrustHeld() {
        return Throttle.engaged();
    }

    private static void launchIntoCruise(LocalPlayer player) {
        if (player == null || !player.isPassenger() && player.getVehicle() == null) {
            if (player == null || player.onGround() || player.isSpectator()) {
                LOG.debug("launch ignored - jump and press jump again to hover first");
            } else if (player.isInWater() || player.isInLava()) {
                LOG.debug("cruise launch ignored - in fluid ({})", player.isInWater() ? "water" : "lava");
            } else if (!FuelGauge.canEngage()) {
                LOG.debug("cruise launch ignored - not enough fuel ({}%)", String.format("%.1f", FuelGauge.percent()));
            } else if (!SurvivalGate.canCruise()) {
                LOG.debug("cruise launch ignored - survival licence (needs MK-II)");
            } else {
                double launch = PhysicsSettings.CRUISE_LAUNCH_SPEED.get();
                player.setDeltaMovement(player.getLookAngle().scale(launch));
                player.startFallFlying();

                try {
                    player.connection.send(new ServerboundPlayerCommandPacket(player, Action.START_FALL_FLYING));
                } catch (RuntimeException error) {
                    LOG.debug("could not send the fall-flying start packet: {}", error.toString());
                }

                ElytraPhysics.clearHover();
                ElytraPhysics.noteCruiseLaunch();
                LOG.debug("launched into cruise at {} blocks/tick", String.format("%.2f", launch));
            }
        } else {
            LOG.debug("cruise launch ignored - riding a seat/vehicle");
        }
    }

    private static void tickActive(LocalPlayer player) {
        if (player == null) {
            leave("stopped gliding");
        } else if (!player.isFallFlying()) {
            if (!ElytraPhysics.reassertFlight(player)) {
                leave("stopped gliding");
            }
        } else if (!ElytraPhysics.wearingUnit(player)) {
            leave("Mach Drive Unit removed");
        } else if (SurvivalGate.offline()) {
            dropToLicenceStage(player);
        } else if (!SurvivalGate.stageAllowed(stage)) {
            dropToLicenceStage(player);
        } else if (stage == 0 && player.isFallFlying() && !SurvivalGate.canCruise()) {
            dropToLicenceStage(player);
        } else {
            if (stage == 3) {
                Stage3Sequence.tick(stage3TicksLeft);
                if (stage3TicksLeft <= 0) {
                    revertToStage2();
                } else {
                    stage3TicksLeft--;
                }
            }
        }
    }

    private static void enter(int newStage, LocalPlayer player) {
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
            int previousStage = stage;
            stage = newStage;
            DownshiftCeiling.clearDownshiftEnvelope();
            if (!silent && newStage == 2 && previousStage == 1) {
                supersonicBoostPending = true;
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
                    ignitePulseTicks = 15;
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
        if (player != null && stage == 3) {
            double speed = player.getDeltaMovement().length();
            double target = FlightTuning.airframe().kickSpeed(STAGE3, speed);
            if (target > speed) {
                push(player, target - speed);
            }

            ignitePulseTicks = 15;
            LOG.debug("stage 3 kick: {} -> {}", String.format("%.2f", speed), String.format("%.2f", target));
            BorderDash.begin(player, stage3TicksLeft);
        }
    }

    private static void cancelStage3(LocalPlayer player) {
        if (stage == 3) {
            LOG.debug(
                    "stage 3 cancelled by the pilot at {}/t",
                    String.format("%.2f", player.getDeltaMovement().length()));
            BorderDash.finish("overdrive cancelled", false);
            stage = 2;
            stage3TicksLeft = 0;
            Stage3Sequence.stop();
            cooldownTicks = configuredCancelCooldown();
            FlightEvents.announce(FlightListener::overdriveCancelled);
        }
    }

    private static void revertToStage2() {
        stage = 2;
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

    static int stage3TicksLeftNow() {
        return stage3TicksLeft;
    }

    public static int stage3WindowTicks() {
        return stage3Duration();
    }

    private static int stage3Duration() {
        return Stage3Settings.STAGE3_DURATION.get();
    }

    private static void dropToLicenceStage(LocalPlayer player) {
        if (SurvivalGate.offline()) {
            leave("core offline");
            ElytraPhysics.endFlight(player, "core offline");
        } else {
            int allowed = SurvivalGate.maxAllowedStage();
            if (allowed >= 1) {
                if (stage > allowed) {
                    enter(allowed, player, true);
                    LOG.debug("flight clamped to stage {} by survival licence", allowed);
                }
            } else if (SurvivalGate.canCruise()) {
                leave("survival licence");
            } else {
                leave("survival licence");
                ElytraPhysics.stopGlideBilateral(player);
                ElytraPhysics.requestHover();
                LOG.debug("licence fallback: gliding ended, back to hover");
            }
        }
    }

    private static void leave(String reason) {
        int previous = stage;
        if (previous == 3) {
            cooldownTicks = configuredCooldown();
        }

        stage = 0;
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

    public static void noteThrottleHeld() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            lastThrottleTick = mc.level.getGameTime();
        }
    }

    public static boolean coastDelayActive() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return false;
        }

        int delay = ChunkSkipSettings.DRAG_DELAY_TICKS.get();
        return mc.level.getGameTime() - lastThrottleTick <= delay;
    }

    static boolean isOverdriveBurning() {
        return stage == 3 && Stage3Sequence.getState() == 2;
    }
}
