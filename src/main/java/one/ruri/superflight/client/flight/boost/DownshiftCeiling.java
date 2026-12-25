package one.ruri.superflight.client.flight.boost;

import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.client.flight.FlightTuning;
import one.ruri.superflight.config.client.PhysicsSettings;
import one.ruri.superflight.engine.flight.Airframe;
import one.ruri.superflight.engine.flight.DownshiftEnvelope;

/** Tracks the transient speed ceiling while stepping down from a higher boost stage. */
public final class DownshiftCeiling {
    private static double downshiftCeiling = DownshiftEnvelope.NONE;

    private DownshiftCeiling() {}

    static void beginDownshiftEnvelope(double fromSpeed, double targetCeiling) {
        downshiftCeiling = DownshiftEnvelope.start(fromSpeed, targetCeiling);
    }

    public static void clearDownshiftEnvelope() {
        downshiftCeiling = DownshiftEnvelope.NONE;
    }

    public static double downshiftEnvelope() {
        return downshiftCeiling;
    }

    public static double activeEnvelopeCeiling(int currentStage) {
        return Math.max(downshiftCeiling, FlightTuning.airframe().ceiling(currentStage));
    }

    static void tickDownshiftEnvelope(LocalPlayer player) {
        if (player == null || !player.isFallFlying() || DabrBoost.stage == 3) {
            downshiftCeiling = DownshiftEnvelope.NONE;
            return;
        }
        double speed = player.getDeltaMovement().length();
        // Above the normal top speed only drag slows the flight.
        if (CoastDrag.isActive(speed)) {
            downshiftCeiling = DownshiftEnvelope.NONE;
            return;
        }
        double deceleration = Airframe.perTick(PhysicsSettings.DOWNSHIFT_DECEL_KMH_PER_SEC.get());
        downshiftCeiling = DownshiftEnvelope.next(
                downshiftCeiling, speed, StageSpeeds.effectiveStageLimit(DabrBoost.stage), deceleration);
    }
}
