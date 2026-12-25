package one.ruri.superflight.client.render.remote;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.client.flight.attitude.RealisticFlight;
import one.ruri.superflight.client.flight.attitude.RenderAttitude;
import one.ruri.superflight.client.flight.boost.BoostTransitions;
import one.ruri.superflight.client.flight.elytra.ElytraPhysics;
import one.ruri.superflight.client.flight.state.FlightState;
import one.ruri.superflight.client.render.afterburner.AfterburnerFx;
import one.ruri.superflight.client.render.meteor.OdMeteorFx;
import one.ruri.superflight.client.world.ClientNetwork;
import one.ruri.superflight.network.HeadPackets;
import org.joml.Quaternionf;

/** Sends the local player's head and flight state packets to the server. */
public final class LocalHeadSender {
    private static long lastHeadSentMs;
    static long syncLogLastMs;

    private LocalHeadSender() {}

    public static void sendHeadIfDue(Minecraft mc) {
        FlightState flight = FlightState.current();
        if (mc.getConnection() != null
                && mc.level != null
                && mc.player != null
                && mc.getConnection().getOnlinePlayers().size() > 1) {
            LocalPlayer player = mc.player;
            if (ElytraPhysics.wearingUnit(player) || player.isFallFlying()) {
                long now = System.currentTimeMillis();
                if (now - lastHeadSentMs >= 10L) {
                    if (lastHeadSentMs > 0L && now - lastHeadSentMs > 1500L) {
                        RemoteSyncLog.syncLog("tx RESUME gapMs=" + (now - lastHeadSentMs) + " y="
                                + String.format("%.0f", player.getY()));
                    }

                    lastHeadSentMs = now;
                    int flags = 0;
                    Quaternionf attitude = new Quaternionf();
                    if (RealisticFlight.isRealisticFlying(player)) {
                        attitude = RenderAttitude.getRenderAttitude();
                        flags |= 1;
                    }

                    if (player.isFallFlying()) {
                        flags |= 2;
                    }

                    if (flight.hovering()) {
                        flags |= 4;
                    }

                    int fxFlags = 0;
                    if (ElytraPhysics.wearingUnit(player)) {
                        fxFlags |= 1;
                    }

                    int stage = Math.max(0, Math.min(15, flight.stage()));
                    if (stage >= 1) {
                        fxFlags |= 2;
                    }

                    if (flight.overdrive().burning()) {
                        fxFlags |= 4;
                    }

                    if (stage == 3 && flight.overdrive().charging()) {
                        fxFlags |= 8;
                    }

                    if (AfterburnerFx.jetpackVisualsEnabled()) {
                        fxFlags |= 16;
                    }

                    float throttle = (float) flight.throttle();
                    float plume = AfterburnerFx.plumeStrength();
                    float reveal = AfterburnerFx.revealStrength();
                    float countdownProgress = flight.overdrive().charging()
                            ? 1.0F
                                    - (float) flight.overdrive().countdownTicksLeft()
                                            / FlightState.Overdrive.COUNTDOWN_TICKS
                            : -1.0F;
                    float odElapsed = stage >= 3
                            ? (BoostTransitions.stage3WindowTicks()
                                            - flight.overdrive().ticksLeft())
                                    / 20.0F
                            : -1.0F;
                    float odScale = OdMeteorFx.currentScale();
                    float odCamDist = OdMeteorFx.currentCamDistance();
                    ClientNetwork.sendToServer(new HeadPackets.C2SHead(
                            player.getUUID(),
                            player.getX(),
                            player.getY(),
                            player.getZ(),
                            player.getYRot(),
                            player.getXRot(),
                            attitude.x,
                            attitude.y,
                            attitude.z,
                            attitude.w,
                            flags,
                            fxFlags,
                            stage,
                            throttle,
                            plume,
                            reveal,
                            countdownProgress,
                            odElapsed,
                            odScale,
                            odCamDist));
                    if (System.currentTimeMillis() - syncLogLastMs > 1000L) {
                        syncLogLastMs = System.currentTimeMillis();
                        RemoteSyncLog.syncLog("tx players=" + mc.level.players().size() + " y="
                                + String.format("%.0f", player.getY())
                                + " x=" + String.format("%.0f", player.getX()) + " z="
                                + String.format("%.0f", player.getZ())
                                + " fall=" + (player.isFallFlying() ? 1 : 0) + " realistic="
                                + ((flags & 1) != 0 ? 1 : 0)
                                + " hover=" + ((flags & 4) != 0 ? 1 : 0) + " quat="
                                + String.format(
                                        Locale.ROOT,
                                        "%.2f,%.2f,%.2f,%.2f",
                                        attitude.x,
                                        attitude.y,
                                        attitude.z,
                                        attitude.w));
                    }
                }
            }
        }
    }
}
