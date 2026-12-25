package one.ruri.superflight.client.flight.elytra;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.flight.FlightTuning;
import one.ruri.superflight.client.flight.boost.DabrBoost;
import one.ruri.superflight.client.flight.route.Autopilot;
import one.ruri.superflight.client.flight.survival.FuelGauge;
import one.ruri.superflight.client.flight.survival.SurvivalGate;
import one.ruri.superflight.client.world.bridge.ServerBridge;
import one.ruri.superflight.config.client.PhysicsSettings;
import one.ruri.superflight.engine.flight.HoverFlight;
import org.slf4j.Logger;

/** Flight state transitions, glide re-assertion, and hover travel control. */
public final class ElytraFlightControl {
    private static final Logger LOG = ModLog.forClass(ElytraFlightControl.class);
    static int lastJumpPressTick = -1;
    static int cruiseLaunchGrace;
    static int cruiseLaunchReasserts;
    static int strayGlideTicks;
    static int glideReasserts;

    public static boolean hoverAvailable() {
        return !SurvivalGate.offline() && !FuelGauge.empty();
    }

    public static void requestHover() {
        if (hoverAvailable()) {
            ElytraPhysics.hoverActive = true;
        }
    }

    public static void noteCruiseLaunch() {
        cruiseLaunchGrace = 12;
        cruiseLaunchReasserts = 2;
        strayGlideTicks = 0;
    }

    public static void stopGlideBilateral(LocalPlayer player) {
        player.stopFallFlying();
        ServerBridge bridge = ServerBridge.current(Minecraft.getInstance());
        if (bridge != null) {
            bridge.clearServerGlide(player);
        }
    }

    public static boolean flyingForEffects(LocalPlayer player) {
        if (player == null || player.isSpectator() || player.onGround() || player.isInWater() || player.isInLava()) {
            return false;
        } else {
            return ElytraPhysics.wearingUnit(player) && !ElytraPhysics.hoverActive && !SurvivalGate.offline()
                    ? player.isFallFlying() || player.getDeltaMovement().length() >= 1.5
                    : false;
        }
    }

    public static boolean reassertFlight(LocalPlayer player) {
        if (player == null
                || !ElytraPhysics.wearingUnit(player)
                || player.isSpectator()
                || player.onGround()
                || player.isInWater()
                || player.isInLava()
                || SurvivalGate.offline()
                || ElytraPhysics.hoverActive
                || player.getDeltaMovement().length() < 1.5) {
            glideReasserts = 0;
            return false;
        }

        if (glideReasserts >= 200) {
            glideReasserts = 0;
            return false;
        }

        boolean first = glideReasserts++ == 0;
        player.startFallFlying();

        try {
            player.connection.send(new ServerboundPlayerCommandPacket(player, Action.START_FALL_FLYING));
        } catch (RuntimeException error) {
            LOG.debug("could not send the fall-flying start packet: {}", error.toString());
        }

        if (first) {
            LOG.debug("glide re-asserted after a stale flag sync (stage {})", DabrBoost.getStage());
        }

        return true;
    }

    public static void clearHover() {
        ElytraPhysics.hoverActive = false;
        lastJumpPressTick = -1;
    }

    public static void endFlight(LocalPlayer player, String reason) {
        if (player != null) {
            boolean wasFlying = player.isFallFlying();
            ElytraPhysics.hoverActive = false;
            lastJumpPressTick = -1;
            Autopilot.disengage("flight end");
            if (wasFlying) {
                stopGlideBilateral(player);
            }
        }
    }

    static void travelHover(LocalPlayer player) {
        Minecraft mc = Minecraft.getInstance();
        double speed = HoverFlight.speed(
                PhysicsSettings.HOVER_SPEED.get(),
                PhysicsSettings.HOVER_SPRINT_MULT.get(),
                mc.options.keySprint.isDown(),
                player.isInWater(),
                player.isInLava());
        HoverFlight.Keys keys = new HoverFlight.Keys(
                axis(mc.options.keyUp, mc.options.keyDown),
                axis(mc.options.keyLeft, mc.options.keyRight),
                axis(mc.options.keyJump, mc.options.keyShift));
        Vec3 velocity = FlightTuning.vec3(
                HoverFlight.advance(FlightTuning.vector(player.getDeltaMovement()), keys, player.getYRot(), speed));
        player.setDeltaMovement(velocity);

        try {
            Minecraft hoverMc = Minecraft.getInstance();
            MinecraftServer hoverServer = hoverMc.getSingleplayerServer();
            if (hoverServer != null) {
                ServerPlayer serverPlayer = hoverServer.getPlayerList().getPlayer(player.getUUID());
                if (serverPlayer != null && serverPlayer.isFallFlying()) {
                    serverPlayer.stopFallFlying();
                }
            }
        } catch (RuntimeException error) {
            LOG.debug("could not clear the server-side fall-flying flag while hovering: {}", error.toString());
        }

        ElytraPhysics.probeNoPhysicsBefore = player.noPhysics;
        player.noPhysics = false;
        ElytraPhysics.probeNoPhysicsAtMove = false;
        ElytraPhysics.probeIntendedMove = velocity.length();
        player.move(MoverType.SELF, velocity);
        ElytraPhysics.probeActualMove = player.getDeltaMovement().length();
    }

    private static double axis(KeyMapping positive, KeyMapping negative) {
        return (positive.isDown() ? 1.0 : 0.0) - (negative.isDown() ? 1.0 : 0.0);
    }

    private ElytraFlightControl() {}
}
