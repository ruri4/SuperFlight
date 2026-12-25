package one.ruri.superflight.client.hud.frame;

import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.client.flight.elytra.ElytraPhysics;
import one.ruri.superflight.client.flight.state.FlightState;
import one.ruri.superflight.client.hud.spec.UiSpec;

/** Depth projection, dolly scaling, and boot/power fades for HUD elements. */
public final class HudDepth {
    public static float hudPower;
    private static long hudPowerNanos;

    private HudDepth() {}

    static float elementDepth(String name) {
        if ("stage".equals(name)) {
            return -0.55F;
        } else if ("speed".equals(name) || "mach".equals(name)) {
            return -0.1F;
        } else {
            return !"altitude".equals(name) && !"altitude_real".equals(name) ? 0.12F : 0.3F;
        }
    }

    public static float depthScale(UiSpec.Element element) {
        return Math.max(0.5F, 1.0F - 0.13F * elementDepth(element.name));
    }

    public static float hudDolly() {
        return Math.max(0.55F, Math.min(1.25F, 1.0F - 0.1F * HudFrame.hudPush)) * (0.58F + 0.42F * hudBootFade());
    }

    public static float dollyPos(float spec, float centre) {
        return centre + (spec - centre) * hudDolly();
    }

    public static float depthAlpha(UiSpec.Element element) {
        return Math.max(0.45F, 1.0F - 0.12F * Math.max(0.0F, elementDepth(element.name)) - 0.05F * HudFrame.hudPush);
    }

    public static int withDepthAlpha(int color, float scale) {
        float factor = Math.max(0.0F, Math.min(1.0F, scale)) * hudBootFade();
        int alpha = Math.round((color >>> 24 & 0xFF) * factor);
        return alpha << 24 | color & 16777215;
    }

    public static int withDepthAlphaKeep(int color, float scale) {
        float factor = Math.max(0.0F, Math.min(1.0F, scale));
        int alpha = Math.round((color >>> 24 & 0xFF) * factor);
        return alpha << 24 | color & 16777215;
    }

    public static float instrumentEntrance() {
        return FlightState.current().borderDash().active()
                ? 1.0F
                : Math.max(0.0F, Math.min(1.0F, HudFrame.stickProgress));
    }

    public static float instrumentFade() {
        return Math.min(1.0F, instrumentEntrance() * 1.25F);
    }

    public static void updateHudPower(LocalPlayer player) {
        long now = System.nanoTime();
        float delta = hudPowerNanos == 0L ? 0.016F : Math.min(0.1F, (float) (now - hudPowerNanos) / 1.0E9F);
        hudPowerNanos = now;
        boolean flying = flyingForm(player);
        float rate = flying ? 1.75F : 1.95F;
        hudPower = Math.min(1.0F, Math.max(0.0F, hudPower + (flying ? rate : -rate) * delta));
    }

    static boolean flyingForm(LocalPlayer player) {
        FlightState flight = FlightState.current();
        if (player == null) {
            return false;
        }

        boolean worn = ElytraPhysics.wearingUnit(player);
        return !worn
                ? false
                : player.isFallFlying()
                        || flight.stage() != 0
                        || flight.borderDash().active();
    }

    public static boolean idleInstrumentShown(LocalPlayer player) {
        return player != null && hudPower <= 0.002F && ElytraPhysics.wearingUnit(player);
    }

    public static float hudBootFade() {
        float t = Math.min(1.0F, Math.max(0.0F, hudPower));
        return t * t * (3.0F - 2.0F * t);
    }

    public static float hudTravel() {
        float t = 1.0F - hudBootFade();
        return 1.0F - t * t * t;
    }
}
