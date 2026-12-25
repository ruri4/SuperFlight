package one.ruri.superflight.client.flight.boost;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.flight.elytra.ElytraFlightControl;
import one.ruri.superflight.client.flight.elytra.ElytraPhysics;
import one.ruri.superflight.client.flight.input.*;
import one.ruri.superflight.client.flight.state.FlightEvents;
import one.ruri.superflight.client.flight.state.FlightListener;
import one.ruri.superflight.client.flight.survival.FuelGauge;
import one.ruri.superflight.client.flight.survival.SurvivalGate;
import one.ruri.superflight.client.survival.SurvivalClientState;
import one.ruri.superflight.config.client.ChunkSkipSettings;
import one.ruri.superflight.config.client.PhysicsSettings;
import org.slf4j.Logger;

public class DabrBoost {
    private static final Logger LOG = ModLog.forClass(DabrBoost.class);
    public static final int OFF = 0;
    public static final int STAGE1 = 1;
    public static final int STAGE2 = 2;
    public static final int STAGE3 = 3;
    static volatile int stage = 0;
    static volatile int ignitePulseTicks;

    static long lastBoostPressMs;
    private static long lastThrottleTick = -2305843009213693952L;
    private static boolean brakeWasDown;
    static boolean supersonicBoostPending;
    public static final int DENY_NONE = 0;
    public static final int DENY_FUEL = 1;
    public static final int DENY_HEAT = 2;

    private static int readyFlashTicks;

    public static boolean consumeSupersonicBoost() {
        boolean pending = supersonicBoostPending;
        supersonicBoostPending = false;
        return pending;
    }

    public static boolean hasSupersonicBoost() {
        return supersonicBoostPending;
    }

    public static boolean overdriveAvailable() {
        return SurvivalGate.stageAllowed(3)
                && BoostTransitions.cooldownTicks <= 0
                && BoostFuelGate.canAffordOverdrive();
    }

    public static boolean isActive() {
        return stage != 0;
    }

    public static int getReadyFlashTicks() {
        return readyFlashTicks;
    }

    public static boolean isOverdriveReady() {
        return BoostTransitions.cooldownTicks <= 0;
    }

    public static int getStage() {
        return stage;
    }

    public static int getIgnitePulseTicks() {
        return ignitePulseTicks;
    }

    // Only the client thread writes the pulse counters.
    @SuppressWarnings("NonAtomicVolatileUpdate")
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

        if (BoostTransitions.cooldownTicks > 0) {
            BoostTransitions.cooldownTicks--;
            if (BoostTransitions.cooldownTicks == 0) {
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
                BoostTransitions.leave("spectator");
            }

            ElytraFlightControl.clearHover();
        } else {
            if (player != null && FuelGauge.empty() && stage != 0) {
                BoostTransitions.leave("out of fuel");
            }

            boolean brakeNow = FlightBinds.throttleDown() && Throttle.atZero();
            if (brakeNow && !brakeWasDown && player != null && stage == 3) {
                BoostTransitions.cancelStage3(player);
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
                        BoostTransitions.enter(1, player);
                    } else if (stage == 1) {
                        if (!SurvivalGate.supersonicAllowed()) {
                            LOG.debug("supersonic boost ignored - SUPERSONIC stage not licensed");
                        } else if (BoostFuelGate.canAffordBurst(3.0, 3.0)) {
                            BoostTransitions.enter(2, player);
                        }
                    } else if (stage == 2) {
                        double speed = player.getDeltaMovement().length();
                        double armSpeed = StageSpeeds.overdriveArmSpeed();
                        if (speed < armSpeed) {
                            LOG.debug(
                                    "overdrive needs the red band to arm (speed {} < {})",
                                    String.format("%.2f", speed),
                                    String.format("%.2f", armSpeed));
                        } else if (BoostTransitions.cooldownTicks > 0) {
                            LOG.debug("overdrive cooling down ({} ticks left)", BoostTransitions.cooldownTicks);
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
                            BoostTransitions.enter(3, player);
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
                BoostTransitions.onDownshiftPressed(player);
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

                ElytraFlightControl.clearHover();
                ElytraFlightControl.noteCruiseLaunch();
                LOG.debug("launched into cruise at {} blocks/tick", String.format("%.2f", launch));
            }
        } else {
            LOG.debug("cruise launch ignored - riding a seat/vehicle");
        }
    }

    private static void tickActive(LocalPlayer player) {
        if (player == null) {
            BoostTransitions.leave("stopped gliding");
        } else if (!player.isFallFlying()) {
            if (!ElytraFlightControl.reassertFlight(player)) {
                BoostTransitions.leave("stopped gliding");
            }
        } else if (!ElytraPhysics.wearingUnit(player)) {
            BoostTransitions.leave("Mach Drive Unit removed");
        } else if (SurvivalGate.offline()) {
            BoostTransitions.dropToLicenceStage(player);
        } else if (!SurvivalGate.stageAllowed(stage)) {
            BoostTransitions.dropToLicenceStage(player);
        } else if (stage == 0 && player.isFallFlying() && !SurvivalGate.canCruise()) {
            BoostTransitions.dropToLicenceStage(player);
        } else {
            if (stage == 3) {
                Stage3Sequence.tick(BoostTransitions.stage3TicksLeft);
                if (BoostTransitions.stage3TicksLeft <= 0) {
                    BoostTransitions.revertToStage2();
                } else {
                    BoostTransitions.stage3TicksLeft--;
                }
            }
        }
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

    public static boolean isOverdriveBurning() {
        return stage == 3 && Stage3Sequence.getState() == 2;
    }
}
