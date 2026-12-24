package one.ruri.superflight.client.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.flight.FlightState;

/** Tracks player speed and vertical motion per tick for HUD display. */
public final class FlightSpeed {
    private static final double KMH_PER_BLOCK_PER_TICK = 72.0;
    private static final double MACH_PER_BLOCK_PER_TICK = 0.05830903790087463;
    private static Vec3 lastSamplePos;
    private static long lastSampleTick = -1L;
    static double measuredSpeed;
    static double measuredVertical;

    private FlightSpeed() {}

    public static double kmhPerBlockTick() {
        return 72.0;
    }

    public static double machPerBlockTick() {
        return 0.05830903790087463;
    }

    public static void sampleSpeed() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null && mc.level != null) {
            Vec3 pos = player.position();
            long now = mc.level.getGameTime();
            if (lastSamplePos != null && now == lastSampleTick + 1L) {
                double moved = pos.distanceTo(lastSamplePos);
                double teleportLimit = FlightState.current().borderDash().active()
                        ? 5000000.0
                        : Math.max(2000.0, player.getDeltaMovement().length() * 10.0);
                if (moved < teleportLimit) {
                    measuredSpeed = moved;
                    measuredVertical = pos.y - lastSamplePos.y;
                }
            }

            lastSamplePos = pos;
            lastSampleTick = now;
        } else {
            lastSamplePos = null;
            measuredSpeed = 0.0;
        }
    }

    public static double measuredKmh() {
        return measuredSpeed * 72.0;
    }

    public static double measuredVertical() {
        return measuredVertical;
    }

    public static double measuredMach() {
        return measuredSpeed * 0.05830903790087463;
    }
}
