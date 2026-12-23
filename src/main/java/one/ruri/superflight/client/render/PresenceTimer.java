package one.ruri.superflight.client.render;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/** Shared build and fade timing of the worn pack and the HUD: half a second each way, with a delay after landing. */
public final class PresenceTimer {
    private static final int HIDE_DELAY_TICKS = 40;
    private static final float BUILD_STEP = 0.1F;
    private float presence;
    private float presenceBefore;
    private int groundedTicks = HIDE_DELAY_TICKS;
    private boolean building;

    /** Airborne without power keeps whatever is there, so a normal jump shows nothing and a cut engine does not vanish mid-air. */
    public void tick(Entity entity, boolean active) {
        if (active) {
            this.groundedTicks = 0;
        } else if (entity.onGround() || entity.isInWater() || entity.isPassenger()) {
            this.groundedTicks = Math.min(this.groundedTicks + 1, HIDE_DELAY_TICKS);
        }

        this.building = this.groundedTicks < HIDE_DELAY_TICKS;
        float step = this.building ? BUILD_STEP : -BUILD_STEP;
        this.presenceBefore = this.presence;
        this.presence = Math.clamp(this.presence + step, 0.0F, 1.0F);
    }

    public float at(float partial) {
        return Mth.lerp(partial, this.presenceBefore, this.presence);
    }

    public boolean building() {
        return this.building;
    }

    /** Also true during the last tick of the fade. */
    public boolean visible() {
        return this.presence > 0.0F || this.presenceBefore > 0.0F;
    }
}
