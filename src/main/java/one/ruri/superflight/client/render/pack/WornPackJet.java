package one.ruri.superflight.client.render.pack;

import net.minecraft.util.Mth;
import one.ruri.superflight.client.render.afterburner.AfterburnerFx;

/** How long and bright the exhaust at the engine nozzles is: follows lift while hovering, gear and throttle in flight, and bursts on boost. */
public final class WornPackJet {
    private static final int GROUNDED = -1;
    private static final float HOVER_LENGTH = 0.42F;
    private static final float FULL_LIFT_SPEED = 1.04F;
    private static final float LIFT_PER_ACCELERATION = 1.5F;
    private static final float RISE = 0.22F;
    private static final float FALL = 0.12F;
    private static final float BURST_RISE = 0.5F;
    private static final float BURST_DECAY = 0.86F;
    private static final float PLUME_FULL = 0.99F;
    private static final int BURST_WINDUP_TICKS = 3;
    private static final int BURST_LIMIT_TICKS = 40;
    /** The engines light just before the countdown ends, once every ring is open. */
    private static final float IGNITION = 0.85F;

    private final Eased power = new Eased();
    private final Eased length = new Eased();
    private final Eased burst = new Eased();
    private final Eased covered = new Eased();
    private float burstDrive;
    private int lastGear = GROUNDED;
    private int windup = -1;
    private float lastClimb;
    private boolean ignited;

    void tick(boolean hovering, Drive drive) {
        int gear = drive.powered ? drive.gear : GROUNDED;
        this.watchBoost(gear, drive.plume);
        this.lastGear = gear;
        boolean ignites = gear == 3 && drive.overdrive >= IGNITION;
        if (ignites && !this.ignited) {
            this.burstDrive = 1.35F;
        }

        this.ignited = ignites;
        float lift = this.lift(drive.climb);
        float fall = hovering ? RISE : FALL;

        float targetPower = 0.0F;
        float targetLength = HOVER_LENGTH;
        if (gear == 0) {
            targetPower = 0.7F + 0.25F * drive.throttle;
            targetLength = 0.3F + 0.4F * drive.throttle;
        } else if (gear == 1) {
            targetPower = 0.8F + 0.2F * drive.throttle;
            targetLength = 0.42F + 0.58F * drive.throttle;
        } else if (gear == 2) {
            targetPower = 0.85F + 0.15F * drive.throttle;
            targetLength = 0.55F + 0.8F * drive.throttle;
        } else if (ignites) {
            targetPower = 1.3F;
            targetLength = 1.7F;
        } else if (hovering) {
            targetPower = lift > 0.0F ? 1.0F + 0.2F * lift : 1.0F + 0.5F * lift;
            targetLength = HOVER_LENGTH + (lift > 0.0F ? 0.55F : 0.28F) * lift;
        }

        this.power.tick(targetPower, targetPower > this.power.value ? RISE : fall);
        this.length.tick(targetLength, targetLength > this.length.value ? RISE : fall);
        this.burst.tick(this.burstDrive, BURST_RISE);
        this.covered.tick(AfterburnerFx.plumesEnabled() ? drive.plume : 0.0F, 1.0F);
        this.burstDrive *= BURST_DECAY;
    }

    /** Thrust above or below what holds the hover, from -1 to 1. Slowing a descent counts as extra thrust. */
    private float lift(float climb) {
        float acceleration = climb - this.lastClimb;
        this.lastClimb = climb;
        return Math.clamp(climb / FULL_LIFT_SPEED + LIFT_PER_ACCELERATION * acceleration, -1.0F, 1.0F);
    }

    /** The lower gears fire on the shift. Gear 2 waits for the plume to slam open, so the flash lands with the boom. */
    private void watchBoost(int gear, float plume) {
        if (gear > this.lastGear && gear < 2) {
            this.burstDrive = gear == 0 ? 0.7F : 1.0F;
        }

        if (gear != 2) {
            this.windup = -1;
            return;
        }

        if (this.lastGear < 2) {
            this.windup = 0;
        }

        if (this.windup < 0) {
            return;
        }

        this.windup++;
        if (this.windup >= BURST_WINDUP_TICKS && plume >= PLUME_FULL) {
            this.burstDrive = 1.35F;
            this.windup = -1;
        } else if (this.windup > BURST_LIMIT_TICKS) {
            this.windup = -1;
        }
    }

    Flame at(float partial, float age) {
        float kick = this.burst.at(partial);
        float flicker = 0.93F + 0.045F * Mth.sin(age * 1.9F) + 0.025F * Mth.sin(age * 3.1F);
        // The boost plume replaces this exhaust once it is out, apart from the flash when it opens.
        float shown = 1.0F - this.covered.at(partial) * (1.0F - Math.min(kick, 1.0F));
        return new Flame(
                this.length.at(partial) * (1.0F + 1.1F * kick) * flicker,
                this.power.at(partial) * (1.0F + 0.5F * kick) * shown);
    }

    /** What the engines are being asked to do. Gear 0 is cruise, climb is in blocks per tick, overdrive is the countdown from 0 to 1. */
    public record Drive(boolean powered, int gear, float throttle, float plume, float climb, float overdrive) {
        public static final float NO_OVERDRIVE = -1.0F;
        static final Drive IDLE = new Drive(false, 0, 0.0F, 0.0F, 0.0F, NO_OVERDRIVE);

        boolean inOverdrive() {
            return this.overdrive >= 0.0F;
        }
    }

    /** One frame of the exhaust. */
    record Flame(float length, float strength) {
        boolean visible() {
            return this.strength > 0.02F;
        }

        Flame dimmed(float amount) {
            return new Flame(this.length, this.strength * amount);
        }
    }

    private static final class Eased {
        private float value;
        private float before;

        private void tick(float target, float rate) {
            this.before = this.value;
            this.value += (target - this.value) * rate;
        }

        private float at(float partial) {
            return Mth.lerp(partial, this.before, this.value);
        }
    }
}
