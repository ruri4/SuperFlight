package one.ruri.superflight.client.flight.boost;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.client.flight.input.FlightBinds;
import one.ruri.superflight.engine.flight.FlightHold;

public final class Throttle {
    private static double value;

    public static void onClientTick() {
        tick();
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.options == null || player.isSpectator()) {
            value = 0.0;
            FlightBinds.discardThrottleNudge();
        } else if (!player.isFallFlying()) {
            value = 0.0;
            FlightBinds.discardThrottleNudge();
        } else if (Stage3Sequence.isBurning()) {
            value = FlightHold.throttleDuringOverdrive(value);
            FlightBinds.discardThrottleNudge();
        } else {
            value = FlightHold.throttle(value, FlightBinds.throttleUp(), FlightBinds.takeThrottleNudge());
        }
    }

    public static double value() {
        return value;
    }

    public static boolean engaged() {
        return value > 0.005;
    }

    public static boolean atZero() {
        return value <= 0.005;
    }
}
