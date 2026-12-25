package one.ruri.superflight.client.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.client.flight.state.FlightState;
import one.ruri.superflight.client.render.PresenceTimer;
import one.ruri.superflight.client.render.pack.WornPack;
import org.jspecify.annotations.Nullable;

/** How far the HUD and radar are open: 0 on the ground, 1 in flight, moving in step with the worn pack. */
public final class HudPresence {
    private static PresenceTimer timer = new PresenceTimer();
    private static @Nullable LocalPlayer owner;

    private HudPresence() {}

    public static void onClientTick() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != owner) {
            owner = player;
            timer = new PresenceTimer();
        }

        if (player != null) {
            // Gliding with an empty tank or a plain elytra shows no pack, but still needs the readouts.
            boolean flying = player.isFallFlying() || FlightState.current().stage() != 0;
            timer.tick(player, flying || WornPack.localActive());
        }
    }

    public static float now() {
        return timer.at(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false));
    }
}
