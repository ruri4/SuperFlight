package one.ruri.superflight.client.render.pack;

import net.minecraft.util.Mth;

/** A swing that lands with a small overshoot. */
final class WornPackSpring {
    private float value;
    private float before;
    private float speed;

    void tick(boolean out, boolean fast) {
        float pull = fast ? 0.6F : 0.25F;
        float damping = fast ? 0.45F : 0.58F;
        this.before = this.value;
        this.speed = (this.speed + pull * ((out ? 1.0F : 0.0F) - this.value)) * damping;
        this.value += this.speed;
    }

    float at(float partial) {
        return Mth.lerp(partial, this.before, this.value);
    }
}
