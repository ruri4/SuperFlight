package one.ruri.superflight.client.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** The light blue flame at the engine nozzles: follows lift while hovering, gear and throttle in flight, and bursts on boost. */
final class WornPackJet {
    private static final RenderPipeline PIPELINE = MachRender.createGlowGeometryPipeline("worn_pack_jet");
    static final RenderType RENDER_TYPE = RenderType.create("superflight_worn_pack_jet",
        RenderSetup
            .builder(stage -> stage == null
                ? PIPELINE
                : RenderPipelines.additiveVisualEffect(new RenderPipelines.AdditiveVisualEffectParameters(PrimitiveTopology.QUADS, stage)))
            .createRenderSetup());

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
    private static final int SIDES = 12;
    private static final int CORE_COLOR = 0xD9F7FF;
    private static final int SHELL_COLOR = 0x4DB8FF;
    /** Rings along the flame: distance, width and opacity as fractions. */
    private static final float[][] RINGS = {{0.0F, 0.8F, 1.0F}, {0.18F, 1.0F, 0.8F}, {0.55F, 0.62F, 0.35F}, {1.0F, 0.08F, 0.0F}};

    private final Eased power = new Eased();
    private final Eased length = new Eased();
    private final Eased burst = new Eased();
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
            // The large plume adds its own light on top.
            targetPower = (0.85F + 0.15F * drive.throttle) * (1.0F - 0.35F * drive.plume);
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
        float strength = this.power.at(partial) * (1.0F + 0.5F * kick);
        return new Flame(this.length.at(partial) * (1.0F + 1.1F * kick) * flicker, 1.0F + 0.35F * kick, strength);
    }

    /** What the engines are being asked to do. Gear 0 is cruise, climb is in blocks per tick, overdrive is the countdown from 0 to 1. */
    record Drive(boolean powered, int gear, float throttle, float plume, float climb, float overdrive) {
        static final float NO_OVERDRIVE = -1.0F;
        static final Drive IDLE = new Drive(false, 0, 0.0F, 0.0F, 0.0F, NO_OVERDRIVE);

        boolean inOverdrive() {
            return this.overdrive >= 0.0F;
        }
    }

    /** One frame of the flame, written from the nozzle along +z. */
    record Flame(float length, float width, float strength) {
        boolean visible() {
            return this.strength > 0.02F;
        }

        Flame dimmed(float amount) {
            return new Flame(this.length, this.width, this.strength * amount);
        }

        void write(Matrix4f nozzle, VertexConsumer out) {
            writeCone(nozzle, out, 0.055F * this.width, this.length * 0.55F, CORE_COLOR, 0.55F * this.strength);
            writeCone(nozzle, out, 0.1F * this.width, this.length, SHELL_COLOR, 0.34F * this.strength);
        }
    }

    private static void writeCone(Matrix4f nozzle, VertexConsumer out, float radius, float length, int rgb, float strength) {
        for (int ring = 0; ring + 1 < RINGS.length; ring++) {
            float[] near = RINGS[ring];
            float[] far = RINGS[ring + 1];
            int nearColor = color(rgb, strength * near[2]);
            int farColor = color(rgb, strength * far[2]);
            for (int i = 0; i < SIDES; i++) {
                float from = Mth.TWO_PI * i / SIDES;
                float to = Mth.TWO_PI * (i + 1) / SIDES;
                writeVertex(nozzle, out, from, radius * near[1], length * near[0], nearColor);
                writeVertex(nozzle, out, to, radius * near[1], length * near[0], nearColor);
                writeVertex(nozzle, out, to, radius * far[1], length * far[0], farColor);
                writeVertex(nozzle, out, from, radius * far[1], length * far[0], farColor);
            }
        }
    }

    private static int color(int rgb, float alpha) {
        return Math.round(255.0F * Math.clamp(alpha, 0.0F, 1.0F)) << 24 | rgb;
    }

    private static void writeVertex(Matrix4f nozzle, VertexConsumer out, float angle, float radius, float z, int color) {
        out.addVertex(nozzle, radius * Mth.cos(angle), radius * Mth.sin(angle), z).setColor(color);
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
