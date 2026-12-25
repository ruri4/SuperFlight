package one.ruri.superflight.client.render.effect;

import net.minecraft.client.Minecraft;

/** Real-time clock for visual effects that stops while the game is paused. */
public final class EffectClock {
    private static long lastSample = System.nanoTime();
    private static long elapsed = 1L;

    private EffectClock() {}

    /** Must run every rendered frame, so time spent paused is never counted on resume. */
    public static void advance() {
        long now = System.nanoTime();
        if (!Minecraft.getInstance().isPaused()) {
            elapsed += now - lastSample;
        }

        lastSample = now;
    }

    public static long nanos() {
        advance();
        return elapsed;
    }
}
