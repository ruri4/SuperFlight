package one.ruri.superflight.client.flight;

import net.minecraft.client.Minecraft;

/** Collects the live flight state into {@link FlightState}. */
public final class FlightPublisher {
    private FlightPublisher() {}

    public static void publish() {
        FlightState.publish(new FlightState(
                DabrBoost.getStage(),
                Throttle.value(),
                ElytraPhysics.isHovering(Minecraft.getInstance().player),
                DabrBoost.getIgnitePulseTicks(),
                overdrive(),
                new FlightState.Refusal(BoostFuelGate.getDenyReason(), BoostFuelGate.getDenyPulseTicks()),
                new FlightState.SpeedHold(SpeedLock.isLocked(), SpeedLock.lockedKmh(), SpeedLock.ignitePulseTicks()),
                new FlightState.Course(Autopilot.isActive(), Autopilot.targetAltitude(), Autopilot.pilotInputWarning()),
                new FlightState.Dash(
                        BorderDash.isActive(),
                        BorderDash.progress01(),
                        BorderDash.remainingBlocks(),
                        BorderDash.etaSeconds()),
                tank()));
    }

    private static FlightState.Overdrive overdrive() {
        return new FlightState.Overdrive(
                Stage3Sequence.getState(),
                Stage3Sequence.phaseTicks(),
                DabrBoost.stage3TicksLeftNow(),
                DabrBoost.getCooldownTicks(),
                DabrBoost.overdriveAvailable());
    }

    private static FlightState.Tank tank() {
        return new FlightState.Tank(
                FuelGauge.percent(),
                FuelGauge.empty(),
                FuelGauge.remainingSeconds(),
                FuelGauge.refuelSecondsToFull(),
                FuelGauge.distanceKm(),
                FuelGauge.heatPercent(),
                FuelGauge.heatWarn(),
                FuelGauge.heatCritical());
    }
}
