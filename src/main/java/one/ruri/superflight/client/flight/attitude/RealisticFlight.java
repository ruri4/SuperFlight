package one.ruri.superflight.client.flight.attitude;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import one.ruri.superflight.client.flight.elytra.ElytraPhysics;
import one.ruri.superflight.client.flight.input.ClientKeys;
import one.ruri.superflight.client.flight.input.FlightBinds;
import one.ruri.superflight.client.flight.route.Autopilot;
import one.ruri.superflight.client.flight.route.BorderDash;
import one.ruri.superflight.config.ConfigStore;
import one.ruri.superflight.config.client.EffectSettings;
import one.ruri.superflight.config.client.GeneralSettings;

public final class RealisticFlight {
    private static boolean wasActive;
    private static float frozenBodyYaw = 0.0F / 0.0F;
    public static final KeyMapping HIDE_HAND_KEY =
            new KeyMapping("key.superflight.hide_hand", Type.KEYBOARD, InputConstants.KEY_F9, ClientKeys.CATEGORY);
    private static boolean handHidden;
    static int handFlipHideTicks;
    private static boolean rollOff;

    public static void toggleControlMode(LocalPlayer player) {
        showOverlayMessage("AIM mode removed; maneuver flight only");
    }

    private static void showOverlayMessage(String msg) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            player.sendOverlayMessage(Component.literal(msg));
        }
    }

    public static boolean isRollDisabled() {
        return rollOff;
    }

    public static boolean isHandFlipHidden() {
        return handFlipHideTicks > 0;
    }

    public static boolean isHandHidden() {
        if (!isRealisticFlying(Minecraft.getInstance().player)) {
            return false;
        }

        boolean configHide = EffectSettings.HIDE_HAND_FIRST_PERSON.get();
        return configHide != handHidden;
    }

    private static boolean realisticMode() {
        return true;
    }

    public static boolean isActive(LocalPlayer player) {
        return player != null ? ElytraPhysics.wearingUnit(player) && player.isFallFlying() : false;
    }

    public static boolean isRealisticFlying(Entity entity) {
        LocalPlayer player;
        return entity instanceof LocalPlayer && isActive(player = (LocalPlayer) entity);
    }

    public static boolean captureTurn(Entity entity, double yawDelta, double pitchDelta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player;
        if (!(entity instanceof LocalPlayer) || (player = (LocalPlayer) entity) != mc.player || !isActive(player)) {
            return false;
        }

        if (BorderDash.isLocked()) {
            return true;
        }

        if (Autopilot.isActive()) {
            Autopilot.notePilotInput(Math.abs(yawDelta) + Math.abs(pitchDelta) > 0.35);
        }

        FlightBinds.routeMouse(yawDelta, pitchDelta);
        return true;
    }

    public static void onClientTickPre() {
        FlightAttitude.prevYawDeg = FlightAttitude.camYawDeg;
        FlightAttitude.prevPitchDeg = FlightAttitude.camPitchDeg;
        FlightAttitude.prevRollDeg = FlightAttitude.camRollDeg;
        FlightAttitude.PREV_ATTITUDE.set(FlightAttitude.ATTITUDE);
    }

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            reset();
        } else {
            if (GeneralSettings.FLIGHT_CONTROL_MODE.get() != GeneralSettings.FlightControlMode.REALISTIC) {
                ConfigStore.set(GeneralSettings.FLIGHT_CONTROL_MODE, GeneralSettings.FlightControlMode.REALISTIC);
                ConfigStore.save();
            }

            ElytraPhysics.suppressCreativeFlight(player);
            if (ClientKeys.pressed(HIDE_HAND_KEY)) {
                handHidden = !handHidden;
                showOverlayMessage(isHandHidden() ? "F9 Hand Hidden: ON" : "F9 Hand Hidden: OFF");
            }

            boolean active = isActive(player);
            if (handFlipHideTicks > 0) {
                handFlipHideTicks--;
            }

            if (!active) {

                RenderAttitude.renderAttitudeInit = false;

                wasActive = false;
                FlightBinds.reset();
                FlightProbes.OMEGA.set(0.0F, 0.0F, 0.0F);
                if (!Float.isNaN(frozenBodyYaw)) {
                    frozenBodyYaw = 0.0F / 0.0F;
                    player.yBodyRot = player.getYRot();
                    player.yBodyRotO = player.yBodyRot;
                }
            } else {
                if (!wasActive) {
                    FlightAttitude.beginFromPlayer(player);
                    wasActive = true;
                }

                if (Float.isNaN(frozenBodyYaw)) {
                    frozenBodyYaw = player.yBodyRot;
                }

                player.yBodyRot = frozenBodyYaw;
                player.yBodyRotO = frozenBodyYaw;
            }
        }
    }

    public static void travel(LocalPlayer player) {
        FlightProbes.travelCalls++;
        FlightProbes.probeActive = isActive(player) ? 1 : 0;
        FlightProbes.probeFlying = player.isFallFlying() ? 1 : 0;
        if (realisticMode()) {
            if (!wasActive) {
                FlightAttitude.beginFromPlayer(player);
                wasActive = true;
            }

            FlightAttitude.tickAttitude(player);
            FlightProbes.lastTravelTick = player.tickCount;
            FlightMotion.applyThrust(player);
        }
    }

    private static void reset() {
        FlightAttitude.ATTITUDE.identity();
        FlightProbes.OMEGA.set(0.0F, 0.0F, 0.0F);
        FlightBinds.reset();
        FlightAttitude.camYawDeg = 0.0F;
        FlightAttitude.camPitchDeg = 0.0F;
        FlightAttitude.camRollDeg = 0.0F;
        FlightAttitude.prevYawDeg = 0.0F;
        FlightAttitude.prevPitchDeg = 0.0F;
        FlightAttitude.prevRollDeg = 0.0F;
        FlightAttitude.renderYawDeg = 0.0F;
        FlightAttitude.renderPitchDeg = 0.0F;
        FlightAttitude.renderRollDeg = 0.0F;
        RenderAttitude.lastCameraFrameNanos = 0L;
        RenderAttitude.poleInitialised = false;
        RenderAttitude.frontPoleInitialised = false;
        wasActive = false;
        frozenBodyYaw = 0.0F / 0.0F;
    }
}
